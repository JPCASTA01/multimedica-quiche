package com.medident.medident.controllers;

import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.GmHabitacionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
public class GastosMedicosHistorialController {

    private final GmMovimientoCuentaRepository movimientoRepo;
    private final GmHabitacionService gmHabitacionService;
    private final EmergenciaHabitacionService emHabitacionService;

    private static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

    public GastosMedicosHistorialController(
            GmMovimientoCuentaRepository movimientoRepo,
            GmHabitacionService gmHabitacionService,
            EmergenciaHabitacionService emHabitacionService
    ) {
        this.movimientoRepo = movimientoRepo;
        this.gmHabitacionService = gmHabitacionService;
        this.emHabitacionService = emHabitacionService;
    }

    @GetMapping("/gastos-medicos/historial")
    public String historial(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/lista";
    }

    @GetMapping("/gastos-medicos/historial/pdf")
    public String historialPdf(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/historial-pdf";
    }

    private void bindModel(Model model, HistorialVM vm) {
        model.addAttribute("vista", vm.vista);
        model.addAttribute("periodo", vm.periodo);
        model.addAttribute("desde", vm.desde);
        model.addAttribute("hasta", vm.hasta);

        model.addAttribute("habitacionId", vm.habitacionId);
        model.addAttribute("habitacionLabel", vm.habitacionLabel);
        model.addAttribute("habitacionesDisponibles", vm.habitacionesDisponibles);

        model.addAttribute("filas", vm.filas);

        model.addAttribute("totalFarmacia", vm.totalFarmacia);
        model.addAttribute("totalHospInsumos", vm.totalHospInsumos);
        model.addAttribute("totalHonorarios", vm.totalHonorarios);
        model.addAttribute("totalGeneral", vm.totalGeneral);
    }

    private HistorialVM buildViewModel(String vista, String periodo, String desdeStr, String hastaStr, Long habitacionId) {
        String vistaNorm = normalizeVista(vista);
        String periodoNorm = normalizePeriodo(periodo);

        LocalDate hoy = LocalDate.now();
        LocalDate desde;
        LocalDate hasta;

        if ("rango".equalsIgnoreCase(periodoNorm)) {
            desde = parseDateOrDefault(desdeStr, hoy);
            hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde; desde = hasta; hasta = tmp;
            }
        } else {
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        LocalDateTime desdeDT = desde.atStartOfDay();
        LocalDateTime hastaDT = hasta.plusDays(1).atStartOfDay().minusNanos(1);

        // Movimientos del rango (para armar dropdown histórico también)
        List<GmMovimientoCuenta> movsRango = movimientoRepo.listarPorRango(desdeDT, hastaDT, null);

        // Dropdown: EM vivas + GM vivas + históricos del rango (dedupe por nombre)
        List<HabitacionOpt> opts = buildHabitacionOptionsUnion(movsRango);

        // Vista habitaciones sin selección -> solo selector
        if ("habitaciones".equals(vistaNorm) && habitacionId == null) {
            HistorialVM vm = new HistorialVM();
            vm.vista = vistaNorm;
            vm.periodo = periodoNorm;
            vm.desde = desde;
            vm.hasta = hasta;
            vm.habitacionId = null;
            vm.habitacionLabel = null;
            vm.habitacionesDisponibles = opts;

            vm.totalFarmacia = BigDecimal.ZERO;
            vm.totalHospInsumos = BigDecimal.ZERO;
            vm.totalHonorarios = BigDecimal.ZERO;
            vm.totalGeneral = BigDecimal.ZERO;
            vm.filas = Collections.emptyList();
            return vm;
        }

        Long filtroHabitacion = "habitaciones".equals(vistaNorm) ? habitacionId : null;

        List<GmMovimientoCuenta> movs = movimientoRepo.listarPorRango(desdeDT, hastaDT, filtroHabitacion);

        // Totales globales (arriba)
        BigDecimal totalFarmacia = BigDecimal.ZERO;
        BigDecimal totalHospInsumos = BigDecimal.ZERO;
        BigDecimal totalHonorarios = BigDecimal.ZERO;
        BigDecimal totalGeneral = BigDecimal.ZERO;

        // =========================
        // FILAS
        //  - Vista habitaciones: una fila por (habitacionId + paciente + diagnostico + edad)
        //  - Vista general: SIEMPRE listar todas las habitaciones creadas (opts) y mostrar 0.00 si no hay nada
        // =========================
        List<Fila> filas;

        if ("general".equals(vistaNorm)) {
            // (1) Pre-crear filas para TODAS las habitaciones conocidas (opts)
            //     Clave = nombre normalizado para no duplicar “Emergencia (Hab 1)” por IDs distintos
            LinkedHashMap<String, Fila> byName = new LinkedHashMap<>();
            for (HabitacionOpt o : safeList(opts)) {
                if (o == null || o.id == null) continue;
                String nombre = safe(o.nombre);
                if (nombre.isBlank()) nombre = "Habitación " + o.id;

                String key = normalizeNameKey(nombre);
                Fila existing = byName.get(key);
                if (existing == null) {
                    Fila f = new Fila();
                    f.habitacionId = o.id;
                    f.habitacionNombre = nombre;
                    // En general NO mostramos PDF por fila (tu tabla general no tiene acciones)
                    byName.put(key, f);
                } else {
                    // Si hay choque, preferimos Emergencia con OFFSET
                    boolean exIsEm = isEmergenciaId(existing.habitacionId) || startsWithEmergencia(existing.habitacionNombre);
                    boolean newIsEm = isEmergenciaId(o.id) || startsWithEmergencia(nombre);
                    if (newIsEm && !exIsEm) {
                        existing.habitacionId = o.id;
                        existing.habitacionNombre = nombre;
                    }
                }
            }

            // (2) Sumar movimientos al bucket por nombre normalizado
            for (GmMovimientoCuenta m : safeList(movs)) {
                if (m == null || m.getMonto() == null || m.getTipo() == null) continue;

                BigDecimal monto = m.getMonto();
                TipoMovimientoCuenta tipoMov = m.getTipo();

                // Totales globales
                totalGeneral = totalGeneral.add(monto);
                if (tipoMov == TipoMovimientoCuenta.FARMACIA) totalFarmacia = totalFarmacia.add(monto);
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) totalHonorarios = totalHonorarios.add(monto);
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    totalHospInsumos = totalHospInsumos.add(monto);
                }

                String nombre = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), m.getHabitacionId());
                if (nombre == null || nombre.isBlank()) {
                    if (m.getHabitacionId() != null) nombre = "Habitación " + m.getHabitacionId();
                    else nombre = "—";
                }
                String key = normalizeNameKey(nombre);

                Fila f = byName.get(key);
                if (f == null) {
                    // Por si aparece una habitación histórica no contenida en opts
                    f = new Fila();
                    f.habitacionId = m.getHabitacionId();
                    f.habitacionNombre = nombre;
                    byName.put(key, f);
                }

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) f.totalFarmacia = f.totalFarmacia.add(monto);
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) f.totalHonorarios = f.totalHonorarios.add(monto);
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    f.totalHospInsumos = f.totalHospInsumos.add(monto);
                }
                f.totalGeneral = f.totalGeneral.add(monto);
            }

            // (3) Ordenar: Emergencia primero, luego por nombre
            List<Fila> em = new ArrayList<>();
            List<Fila> rest = new ArrayList<>();
            for (Fila f : byName.values()) {
                if (f == null) continue;
                if (isEmergenciaId(f.habitacionId) || startsWithEmergencia(f.habitacionNombre)) em.add(f);
                else rest.add(f);
            }
            em.sort(Comparator.comparing(x -> x.habitacionNombre == null ? "" : x.habitacionNombre, String.CASE_INSENSITIVE_ORDER));
            rest.sort(Comparator.comparing(x -> x.habitacionNombre == null ? "" : x.habitacionNombre, String.CASE_INSENSITIVE_ORDER));

            filas = new ArrayList<>();
            filas.addAll(em);
            filas.addAll(rest);

        } else {
            // Vista habitaciones (igual que antes)
            Map<String, Fila> rows = new LinkedHashMap<>();

            for (GmMovimientoCuenta m : safeList(movs)) {
                if (m == null || m.getMonto() == null || m.getTipo() == null || m.getHabitacionId() == null) continue;

                BigDecimal monto = m.getMonto();
                TipoMovimientoCuenta tipoMov = m.getTipo();

                totalGeneral = totalGeneral.add(monto);
                if (tipoMov == TipoMovimientoCuenta.FARMACIA) totalFarmacia = totalFarmacia.add(monto);
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) totalHonorarios = totalHonorarios.add(monto);
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    totalHospInsumos = totalHospInsumos.add(monto);
                }

                String key = m.getHabitacionId()
                        + "|" + safe(m.getPacienteNombre())
                        + "|" + safe(m.getDiagnostico())
                        + "|" + (m.getPacienteEdad() == null ? "" : m.getPacienteEdad());

                Fila r = rows.get(key);
                if (r == null) {
                    r = new Fila();
                    r.habitacionId = m.getHabitacionId();
                    r.habitacionNombre = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), m.getHabitacionId());
                    r.pdfUrl = buildFilaPdfUrl(periodoNorm, desde, hasta, m.getHabitacionId());

                    r.pacienteNombre = safe(m.getPacienteNombre());
                    r.pacienteEdad = m.getPacienteEdad();
                    r.diagnostico = safe(m.getDiagnostico());

                    rows.put(key, r);
                }

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) r.totalFarmacia = r.totalFarmacia.add(monto);
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) r.totalHonorarios = r.totalHonorarios.add(monto);
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    r.totalHospInsumos = r.totalHospInsumos.add(monto);
                }
                r.totalGeneral = r.totalGeneral.add(monto);
            }

            filas = new ArrayList<>(rows.values());
            filas.sort(Comparator.comparing((Fila f) -> (f.habitacionNombre == null ? "" : f.habitacionNombre), String.CASE_INSENSITIVE_ORDER));
        }

        HistorialVM vm = new HistorialVM();
        vm.vista = vistaNorm;
        vm.periodo = periodoNorm;
        vm.desde = desde;
        vm.hasta = hasta;

        vm.habitacionId = filtroHabitacion;
        vm.habitacionLabel = buildHabitacionLabel(filtroHabitacion, opts);
        vm.habitacionesDisponibles = opts;

        vm.filas = filas;

        vm.totalFarmacia = totalFarmacia;
        vm.totalHospInsumos = totalHospInsumos;
        vm.totalHonorarios = totalHonorarios;
        vm.totalGeneral = totalGeneral;

        return vm;
    }

    // =========================
    // Dropdown union (EM + GM + históricos) + dedupe por nombre
    // =========================
    private List<HabitacionOpt> buildHabitacionOptionsUnion(List<GmMovimientoCuenta> movsRango) {
        LinkedHashMap<Long, String> map = new LinkedHashMap<>();

        // 1) EM vivas (convertimos a ID de movimiento con OFFSET)
        for (EmHabitacion h : safeList(emHabitacionService.listar())) {
            if (h == null || h.getId() == null) continue;
            Long movId = emHabitacionService.toMovimientoHabitacionId(h.getId());
            if (movId == null) continue;
            map.putIfAbsent(movId, emergenciaLabel(h.getNombre(), h.getId()));
        }

        // 2) GM vivas
        for (GmHabitacion h : safeList(gmHabitacionService.listar())) {
            if (h == null || h.getId() == null) continue;
            String nombre = safe(h.getNombre());
            if (nombre.isBlank()) nombre = "Habitación " + h.getId();
            map.putIfAbsent(h.getId(), nombre);
        }

        // 3) Históricos del rango
        for (GmMovimientoCuenta m : safeList(movsRango)) {
            if (m == null || m.getHabitacionId() == null) continue;

            Long id = m.getHabitacionId();
            String nombreNorm = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), id);
            if (nombreNorm == null || nombreNorm.isBlank()) nombreNorm = "Habitación " + id;

            map.putIfAbsent(id, nombreNorm);
        }

        // 3.5) Dedupe por NOMBRE (evita repetidos visuales)
        List<HabitacionOpt> raw = new ArrayList<>();
        for (Map.Entry<Long, String> e : map.entrySet()) {
            String nombre = safe(e.getValue());
            if (nombre.isBlank()) nombre = "Habitación " + e.getKey();
            raw.add(new HabitacionOpt(e.getKey(), nombre));
        }

        LinkedHashMap<String, HabitacionOpt> byName = new LinkedHashMap<>();
        for (HabitacionOpt opt : raw) {
            if (opt == null || opt.id == null) continue;

            String nombre = safe(opt.nombre);
            if (nombre.isBlank()) nombre = "Habitación " + opt.id;

            String key = normalizeNameKey(nombre);
            HabitacionOpt existing = byName.get(key);

            if (existing == null) {
                byName.put(key, new HabitacionOpt(opt.id, nombre));
                continue;
            }

            boolean exIsEm = isEmergenciaId(existing.id) || startsWithEmergencia(existing.nombre);
            boolean newIsEm = isEmergenciaId(opt.id) || startsWithEmergencia(nombre);

            if (newIsEm && !exIsEm) {
                byName.put(key, new HabitacionOpt(opt.id, nombre));
            }
        }

        // 4) Orden: Emergencia primero
        List<HabitacionOpt> emPart = new ArrayList<>();
        List<HabitacionOpt> rest = new ArrayList<>();

        for (HabitacionOpt opt : byName.values()) {
            if (opt == null) continue;
            if (isEmergenciaId(opt.id) || startsWithEmergencia(opt.nombre)) emPart.add(opt);
            else rest.add(opt);
        }

        emPart.sort(Comparator.comparing(o -> o.nombre == null ? "" : o.nombre, String.CASE_INSENSITIVE_ORDER));
        rest.sort(Comparator.comparing(o -> o.nombre == null ? "" : o.nombre, String.CASE_INSENSITIVE_ORDER));

        List<HabitacionOpt> out = new ArrayList<>();
        out.addAll(emPart);
        out.addAll(rest);
        return out;
    }

    private String normalizeNameKey(String s) {
        if (s == null) return "";
        String x = s.trim().replaceAll("\\s{2,}", " ");
        return x.toLowerCase(Locale.ROOT);
    }

    private String buildHabitacionLabel(Long habitacionId, List<HabitacionOpt> opts) {
        if (habitacionId == null) return null;
        if (opts != null) {
            for (HabitacionOpt o : opts) {
                if (o != null && Objects.equals(o.id, habitacionId)) {
                    if (o.nombre != null && !o.nombre.isBlank()) return o.nombre;
                }
            }
        }
        return "Habitación " + habitacionId;
    }

    private String normalizeVista(String v) {
        String x = (v == null) ? "general" : v.trim().toLowerCase();
        return x.equals("habitaciones") ? "habitaciones" : "general";
    }

    private String normalizePeriodo(String p) {
        String x = (p == null) ? "dia" : p.trim().toLowerCase();
        return x.equals("rango") ? "rango" : "dia";
    }

    private LocalDate parseDateOrDefault(String value, LocalDate def) {
        try {
            if (value == null || value.trim().isEmpty()) return def;
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private String buildFilaPdfUrl(String periodoNorm, LocalDate desde, LocalDate hasta, Long habitacionId) {
        if (habitacionId == null) return null;

        StringBuilder sb = new StringBuilder("/gastos-medicos/historial/pdf");
        sb.append("?vista=habitaciones");
        sb.append("&periodo=").append(periodoNorm == null ? "dia" : periodoNorm);
        sb.append("&desde=").append(desde == null ? "" : desde);
        sb.append("&hasta=").append(hasta == null ? "" : hasta);
        sb.append("&habitacionId=").append(habitacionId);
        return sb.toString();
    }

    private String safe(String s) {
        if (s == null) return "";
        String t = s.trim();
        return t.isBlank() ? "" : t;
    }

    private <T> List<T> safeList(List<T> x) {
        return (x == null) ? Collections.emptyList() : x;
    }

    private boolean isEmergenciaId(Long habitacionId) {
        return habitacionId != null && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private boolean startsWithEmergencia(String s) {
        if (s == null) return false;
        return s.toLowerCase(Locale.ROOT).startsWith("emergencia");
    }

    private String emergenciaLabel(String nombre, Long emId) {
        Integer num = extractFirstNumber(nombre);
        if (num == null && emId != null) {
            try { num = Math.toIntExact(emId); } catch (Exception ignored) {}
        }
        if (num == null) return "Emergencia";
        return "Emergencia (Habitación " + num + ")";
    }

    private Integer extractFirstNumber(String s) {
        if (s == null) return null;
        Matcher m = FIRST_NUMBER.matcher(s);
        if (!m.find()) return null;
        try {
            return Integer.parseInt(m.group(1));
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeHabitacionDisplayName(String raw, Long habitacionId) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;

        boolean isEm = isEmergenciaId(habitacionId) || s.toLowerCase(Locale.ROOT).contains("emergencia");
        if (isEm) {
            Integer num = extractFirstNumber(s);
            if (num == null && habitacionId != null && isEmergenciaId(habitacionId)) {
                Long emId = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
                if (emId != null) {
                    try { num = Math.toIntExact(emId); } catch (Exception ignored) {}
                }
            }
            if (num == null) return "Emergencia";
            return "Emergencia (Habitación " + num + ")";
        }

        s = s.replaceAll("\\s{2,}", " ").trim();
        return s.isEmpty() ? raw.trim() : s;
    }

    // =========================
    // DTOs
    // =========================
    private static class HistorialVM {
        String vista;
        String periodo;
        LocalDate desde;
        LocalDate hasta;

        Long habitacionId;
        String habitacionLabel;
        List<HabitacionOpt> habitacionesDisponibles;

        List<Fila> filas;

        BigDecimal totalFarmacia;
        BigDecimal totalHospInsumos;
        BigDecimal totalHonorarios;
        BigDecimal totalGeneral;
    }

    public static class HabitacionOpt {
        public Long id;
        public String nombre;

        public HabitacionOpt(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }
    }

    public static class Fila {
        public Long habitacionId;
        public String habitacionNombre;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String diagnostico;

        public BigDecimal totalFarmacia = BigDecimal.ZERO;
        public BigDecimal totalHospInsumos = BigDecimal.ZERO;
        public BigDecimal totalHonorarios = BigDecimal.ZERO;
        public BigDecimal totalGeneral = BigDecimal.ZERO;

        public String pdfUrl;
    }
}