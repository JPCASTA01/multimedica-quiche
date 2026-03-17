package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.InsumoRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.GmMovimientoCuentaService;
import com.medident.medident.services.GmHabitacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Controller
@RequestMapping("/emergencia")
public class EmergenciaHabitacionesController {

    private final EmergenciaHabitacionService habitacionService;
    private final MedicamentoRepository medicamentoRepository;
    private final InsumoRepository insumoRepository;
    private final GmMovimientoCuentaService movimientoCuentaService;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;

    // ✅ Tus templates están en /templates/emergencia/*.html
    private static final String VIEWS_BASE = "emergencia";

    private static final String INSUMOS_SESSION_KEY_PREFIX = "em_insumos_";
    private static final String PAGOS_SESSION_KEY_PREFIX = "em_pagos_";
    private static final String RESUMEN_SESSION_KEY_PREFIX = "em_resumen_";

    public EmergenciaHabitacionesController(
            EmergenciaHabitacionService habitacionService,
            MedicamentoRepository medicamentoRepository,
            InsumoRepository insumoRepository,
            GmMovimientoCuentaService movimientoCuentaService,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService
    ) {
        this.habitacionService = habitacionService;
        this.medicamentoRepository = medicamentoRepository;
        this.insumoRepository = insumoRepository;
        this.movimientoCuentaService = movimientoCuentaService;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.gmHabitacionService = gmHabitacionService;
    }

    // =========================
    // LISTA (HOME)
    // =========================
    @GetMapping({"", "/", "/habitaciones"})
    public String lista(Model model) {
        model.addAttribute("habitaciones", habitacionService.listarHabitaciones());
        model.addAttribute("creditos", habitacionService.listarCreditosPorCerrar());
        return VIEWS_BASE + "/lista";
    }

    // =========================
    // NUEVA
    // =========================
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("habitacion", habitacionService.nuevaHabitacionVacia());
        return VIEWS_BASE + "/form";
    }

    @PostMapping("/nueva")
    public String crear(@RequestParam(required = false) String nombre, RedirectAttributes ra) {
        try {
            habitacionService.crear(trimOrNull(nombre));
            ra.addFlashAttribute("success", "Habitación creada.");
            return "redirect:/emergencia";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/emergencia/nueva";
        }
    }

    // =========================
    // EDITAR
    // =========================
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("habitacion", habitacionService.getOrThrow(id));
            return VIEWS_BASE + "/form";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/emergencia";
        }
    }

    // =========================
    // GUARDAR BASE (crear/editar)
    // =========================
    @PostMapping({"", "/habitaciones"})
    public String guardarBase(
            @RequestParam(required = false) Long id,
            @RequestParam(required = false) String nombre,
            RedirectAttributes ra
    ) {
        try {
            String n = trimOrNull(nombre);

            if (id != null) {
                habitacionService.actualizarNombre(id, n);
                ra.addFlashAttribute("success", "Habitación actualizada.");
                return "redirect:/emergencia/" + id;
            }

            habitacionService.crear(n);
            ra.addFlashAttribute("success", "Habitación creada.");
            return "redirect:/emergencia";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            if (id != null) return "redirect:/emergencia/" + id + "/editar";
            return "redirect:/emergencia/nueva";
        }
    }

    // =========================
    // DETALLE (habitacion.html)
    // =========================
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes ra) {
        try {
            EmHabitacion habitacion = habitacionService.getOrThrow(id);

            // ✅ Inventario de Enfermería
            List<Medicamento> inventarioFarmaciaExterna =
                    medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.ENFERMERIA, "");
            model.addAttribute("inventarioFarmaciaExterna", inventarioFarmaciaExterna);

            // Habitaciones GM disponibles para encamamiento
            model.addAttribute("habitacionesGmDisponibles", gmHabitacionService.listarDisponibles());

            // Insumos agregados (sesión)
            List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
            BigDecimal totalInsumos = calcTotalInsumos(insumos);

            // Pagos parciales (sesión)
            List<PagoParcial> pagos = getPagosFromSession(session, id);
            BigDecimal totalPagado = calcTotalPagado(pagos);

            model.addAttribute("habitacion", habitacion);
            model.addAttribute("insumosAgregados", insumos);
            model.addAttribute("totalInsumos", totalInsumos);

            model.addAttribute("pagosParciales", pagos);
            model.addAttribute("totalPagado", totalPagado);

            return VIEWS_BASE + "/habitacion";

        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/emergencia";
        }
    }

    @GetMapping("/{id}/agendar-procedimiento")
    public String agendarProcedimiento(@PathVariable Long id) {
        habitacionService.getOrThrow(id);

        String returnTo = "/emergencia/" + id + "#paciente";
        return "redirect:/citas/nuevo-procedimiento?returnTo=" + urlEncode(returnTo);
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    // =========================
    // API (JSON) - Farmacia Externa (PUBLICO)
    // =========================
    @GetMapping("/api/farmacia-externa/medicamentos")
    @ResponseBody
    public List<FarmaciaExternaItem> apiFarmaciaExterna(@RequestParam(required = false) String q) {
        String query = (q == null) ? "" : q.trim();

        List<Medicamento> list = medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.PUBLICO, query);
        if (list == null) list = new ArrayList<>();

        list.sort(Comparator.comparing(
                m -> Optional.ofNullable(m.getNombre()).orElse(""),
                String.CASE_INSENSITIVE_ORDER
        ));

        List<FarmaciaExternaItem> out = new ArrayList<>();
        int max = Math.min(10, list.size());

        for (int i = 0; i < max; i++) {
            Medicamento m = list.get(i);
            if (m == null || m.getId() == null) continue;

            FarmaciaExternaItem dto = new FarmaciaExternaItem();
            dto.id = m.getId();
            dto.nombre = m.getNombre();
            dto.presentacion = m.getPresentacion();
            dto.stockActual = (m.getStockActual() == null) ? 0 : m.getStockActual();
            dto.precioVenta = (m.getPrecioVenta() == null) ? BigDecimal.ZERO : m.getPrecioVenta();

            out.add(dto);
        }

        return out;
    }

    @PostMapping("/{id}/encamamiento")
    public String encamamiento(
            @PathVariable Long id,
            @RequestParam Long gmHabitacionId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        try {
            EmHabitacion em = habitacionService.getOrThrow(id);

            List<InsumoAgregado> insumosEmergencia = getInsumosFromSession(session, id);
            List<GmHabitacionService.TrasladoInsumoItem> insumosTrasladados = new ArrayList<>();

            for (InsumoAgregado src : insumosEmergencia) {
                if (src == null) continue;

                GmHabitacionService.TrasladoInsumoItem dst = new GmHabitacionService.TrasladoInsumoItem();
                dst.setInsumoId(src.insumoId);
                dst.setNombre(trimOrNull(src.titulo));
                dst.setPresentacion("Costo fijo");
                dst.setPrecio(src.precio == null ? BigDecimal.ZERO : src.precio);
                dst.setCantidad(src.cantidad <= 0 ? 0 : src.cantidad);

                if (dst.getCantidad() > 0) {
                    insumosTrasladados.add(dst);
                }
            }

            gmHabitacionService.recibirDesdeEmergencia(gmHabitacionId, em, insumosTrasladados);

            // =========================================
            // Mover insumos a la sesión de GM
            // =========================================
            List<GastosMedicosHabitacionesController.InsumoAgregado> gmInsumos = new ArrayList<>();

            for (GmHabitacionService.TrasladoInsumoItem src : insumosTrasladados) {
                if (src == null) continue;

                GastosMedicosHabitacionesController.InsumoAgregado dst =
                        new GastosMedicosHabitacionesController.InsumoAgregado();

                dst.setId(UUID.randomUUID().toString());
                dst.setInsumoId(src.getInsumoId());
                dst.setNombre(src.getNombre());
                dst.setPresentacion(src.getPresentacion());
                dst.setPrecio(src.getPrecio());
                dst.setCantidad(src.getCantidad());

                gmInsumos.add(dst);
            }


            session.setAttribute("gm_insumos_" + gmHabitacionId, gmInsumos);

            // Limpiar emergencia
            em.limpiarCuentaCompleta();
            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));

            ra.addFlashAttribute("success", "Paciente encamado en Gastos Médicos correctamente.");
            return "redirect:/emergencia";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/emergencia/" + id;
        }
    }


    // =========================
    // API (JSON) - Pacientes (buscador en vivo)
    // =========================
    @GetMapping("/api/pacientes")
    @ResponseBody
    public List<PacienteLite> apiPacientes(@RequestParam(required = false) String q) {
        String query = (q == null) ? "" : q.trim();
        if (query.isBlank()) return new ArrayList<>();

        List<Paciente> list = pacienteRepository
                .findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCaseOrDpiContainingIgnoreCase(query, query, query);

        if (list == null) list = new ArrayList<>();

        list.sort(Comparator.comparing(
                p -> Optional.ofNullable(p.getNombres()).orElse(""),
                String.CASE_INSENSITIVE_ORDER
        ));

        List<PacienteLite> out = new ArrayList<>();
        int max = Math.min(10, list.size());

        for (int i = 0; i < max; i++) {
            Paciente p = list.get(i);
            if (p == null || p.getId() == null) continue;

            PacienteLite dto = new PacienteLite();
            dto.id = p.getId();
            dto.nombres = p.getNombres();
            dto.apellidos = p.getApellidos();
            dto.nombreCompleto = joinNombre(p.getNombres(), p.getApellidos());
            dto.dpi = p.getDpi();
            dto.telefono = p.getTelefono();
            dto.email = p.getEmail();
            dto.edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();

            out.add(dto);
        }

        return out;
    }

    // =========================
    // PACIENTE (GUARDAR: NUEVO / REGISTRADO)
    // =========================
    @PostMapping("/{id}/paciente")
    public String guardarPaciente(
            @PathVariable Long id,

            // selector: NUEVO | REGISTRADO
            @RequestParam(required = false, name = "tipoPaciente") String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,

            // inputs del form (cuando es NUEVO o snapshot manual)
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String pacienteTelefono,

            // en tu UI lo llamas "tituloProcedimiento", pero en EmHabitacion es "diagnostico"
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String diagnostico,

            @RequestParam(required = false) String planTratamiento,

            RedirectAttributes ra
    ) {
        String modo = (tipoPaciente == null) ? "" : tipoPaciente.trim().toUpperCase(Locale.ROOT);
        Integer edadParsed = parseIntegerOrNull(pacienteEdad);

        String diag = firstNonBlank(diagnostico, tituloProcedimiento);
        String plan = trimOrNull(planTratamiento);

        // =============================
        // BLOQUEO: solo permitir asignar paciente 1 vez
        // - Si ya hay paciente, SOLO dejamos actualizar diagnóstico/plan
        //   siempre y cuando el DPI sea el mismo.
        // =============================
        EmHabitacion actual = habitacionService.getOrThrow(id);
        String dpiActual = trimOrNull(actual.getPacienteDpi());
        String nombreActual = trimOrNull(actual.getPacienteNombre());
        boolean yaTienePaciente = (dpiActual != null) || (nombreActual != null);

        String dpiIngresado = trimOrNull(pacienteDpi);

        if (yaTienePaciente) {
            if (dpiActual != null && dpiIngresado != null && !dpiActual.equalsIgnoreCase(dpiIngresado)) {
                ra.addFlashAttribute("error",
                        "Esta habitación ya tiene un paciente guardado. Para cambiarlo, primero finaliza/limpia la habitación.");
                return redirectDetalle(id, "paciente");
            }

            String nombresSeguros = firstNonBlank(trimOrNull(pacienteNombre), actual.getPacienteNombres(), actual.getPacienteNombre());
            String apellidosSeguros = firstNonBlank(trimOrNull(pacienteApellidos), actual.getPacienteApellidos());
            Integer edadActualSegura = (edadParsed != null) ? edadParsed : actual.getPacienteEdad();
            String dpiActualSeguro = firstNonBlank(trimOrNull(pacienteDpi), actual.getPacienteDpi());
            String telActualSeguro = firstNonBlank(trimOrNull(pacienteTelefono), actual.getPacienteTelefono());
            String correoActualSeguro = firstNonBlank(trimOrNull(pacienteCorreo), actual.getPacienteCorreo());

            habitacionService.guardarPaciente(
                    id,
                    trimOrNull(pacienteNombre),
                    trimOrNull(pacienteApellidos),
                    edadParsed,
                    trimOrNull(pacienteDpi),
                    trimOrNull(pacienteTelefono),
                    trimOrNull(pacienteCorreo),
                    trimOrNull(diag),
                    plan
            );

            ra.addFlashAttribute("success", "Datos del paciente actualizados.");
            return redirectDetalle(id, "paciente");
        }

        try {
            // =============================
            // REGISTRADO: snapshot desde BD
            // =============================
            if ("REGISTRADO".equals(modo)) {
                if (pacienteId == null) {
                    ra.addFlashAttribute("error", "Selecciona un paciente registrado.");
                    return redirectDetalle(id, "paciente");
                }

                Paciente p = pacienteRepository.findById(pacienteId).orElse(null);
                if (p == null) {
                    ra.addFlashAttribute("error", "Paciente no encontrado.");
                    return redirectDetalle(id, "paciente");
                }

                String nombreCompleto = joinNombre(p.getNombres(), p.getApellidos());
                Integer edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();

                habitacionService.guardarPaciente(
                        id,
                        trimOrNull(p.getNombres()),
                        trimOrNull(p.getApellidos()),
                        edad,
                        trimOrNull(p.getDpi()),
                        trimOrNull(p.getTelefono()),
                        trimOrNull(p.getEmail()),
                        trimOrNull(diag),
                        plan
                );

                ra.addFlashAttribute("success", "Paciente registrado asignado a la habitación.");
                return redirectDetalle(id, "paciente");
            }

            // =============================



// NUEVO: snapshot + crear en BD
// =============================
// FIX “blindado”: aunque el HTML mande mal los names,
// aquí aseguramos nombres/apellidos coherentes.
            String nombresRaw = trimOrNull(pacienteNombre);
            String apellidosRaw = trimOrNull(pacienteApellidos);

// Caso 1: no vino "pacienteNombre" pero sí vino algo en apellidos (HTML raro)
            if (nombresRaw == null && apellidosRaw != null) {
                // asumimos que ahí venía el nombre completo
                nombresRaw = apellidosRaw;
                apellidosRaw = null;
            }

            if (nombresRaw == null) {
                ra.addFlashAttribute("error", "Ingresa el nombre del paciente.");
                return redirectDetalle(id, "paciente");
            }

// Normalizamos: si apellidos no vino, inferimos del nombre completo
            String nombresFinal = nombresRaw;
            String apellidosFinal = apellidosRaw;

            if (apellidosFinal == null) {
                NameParts parts = splitNombreApellido(nombresFinal);
                nombresFinal = parts.nombres;
                apellidosFinal = parts.apellidos;
            } else {
                // Si apellidos vino, pero nombres vino con apellido incluido,
                // evitamos duplicar (ej: nombres="Juan Perez", apellidos="Perez")
                String nClean = nombresFinal.trim().replaceAll("\\s+", " ");
                String aClean = apellidosFinal.trim().replaceAll("\\s+", " ");

                if (nClean.toLowerCase(Locale.ROOT).endsWith((" " + aClean).toLowerCase(Locale.ROOT))) {
                    // quitamos el apellido del final de nombres
                    nClean = nClean.substring(0, nClean.length() - (aClean.length() + 1)).trim();
                    nombresFinal = trimOrNull(nClean);
                    if (nombresFinal == null) nombresFinal = nombresRaw; // fallback
                }
            }

            String fullName = joinNombre(nombresFinal, apellidosFinal);

// Guardar snapshot en habitación
            habitacionService.guardarPaciente(
                    id,
                    trimOrNull(pacienteNombre),
                    trimOrNull(pacienteApellidos),
                    edadParsed,
                    trimOrNull(pacienteDpi),
                    trimOrNull(pacienteTelefono),
                    trimOrNull(pacienteCorreo),
                    trimOrNull(diag),
                    plan
            );

// Crear paciente mínimo en BD
            Paciente nuevo = new Paciente();
            nuevo.setNombres(nombresFinal);
            nuevo.setApellidos(apellidosFinal);
            nuevo.setDpi(trimOrNull(pacienteDpi));
            nuevo.setTelefono(trimOrNull(pacienteTelefono));
            nuevo.setEmail(trimOrNull(pacienteCorreo));
            if (edadParsed != null && edadParsed >= 0) nuevo.setEdad(edadParsed);

// ✅ asignar clínica real del usuario logueado
            Usuario u = getUsuarioActual();
            if (u != null && u.getClinica() != null) {
                try { nuevo.setClinica(u.getClinica()); } catch (Exception ignored) {}
            }

            try {
                pacienteRepository.save(nuevo);
            } catch (org.springframework.dao.DataIntegrityViolationException dup) {
                String dpi = trimOrNull(pacienteDpi);
                if (dpi != null) {
                    ra.addFlashAttribute("error",
                            "Ya existe un paciente con este DPI (" + dpi + "). Cambia a “Registrado” y selecciónalo para asignarlo.");
                } else {
                    ra.addFlashAttribute("error",
                            "No se pudo crear el paciente (datos duplicados). Si ya existe, usa “Registrado”.");
                }
                return redirectDetalle(id, "paciente");
            }

            ra.addFlashAttribute("success", "Paciente guardado y creado en módulo Pacientes.");
            return redirectDetalle(id, "paciente");

        } catch (Exception ex) {
            ra.addFlashAttribute("error", (ex.getMessage() == null ? "Error guardando paciente." : ex.getMessage()));
            return redirectDetalle(id, "paciente");
        }
    }

    @PostMapping("/{id}/paciente/autoguardar")
    @ResponseBody
    public Map<String, Object> autoguardarDiagnosticoPlan(
            @PathVariable Long id,
            @RequestParam(required = false) String diagnostico,
            @RequestParam(required = false) String tituloProcedimiento,
            @RequestParam(required = false) String planTratamiento
    ) {
        Map<String, Object> out = new LinkedHashMap<>();

        try {
            EmHabitacion actual = habitacionService.getOrThrow(id);

            String diag = firstNonBlank(diagnostico, tituloProcedimiento);
            String plan = trimOrNull(planTratamiento);

            habitacionService.guardarPaciente(
                    id,
                    actual.getPacienteNombres(),
                    actual.getPacienteApellidos(),
                    actual.getPacienteEdad(),
                    actual.getPacienteDpi(),
                    actual.getPacienteTelefono(),
                    actual.getPacienteCorreo(),
                    trimOrNull(diag),
                    plan
            );

            out.put("ok", true);
            out.put("message", "Cambios guardados.");
            return out;

        } catch (Exception ex) {
            out.put("ok", false);
            out.put("message", ex.getMessage() == null ? "No se pudieron guardar los cambios." : ex.getMessage());
            return out;
        }
    }

    // =========================
    // FARMACIA EXTERNA (stock real)
    // =========================
    @PostMapping("/{id}/gastos-farmacia/agregar")
    public String agregarGastoFarmacia(
            @PathVariable Long id,
            @RequestParam(required = false) String inventarioOrigen,
            @RequestParam(required = false) Long medicamentoId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long medicamento,
            @RequestParam(required = false, name = "medicamento_id") Long medicamento_id,
            @RequestParam(required = false) Integer cantidad,
            @RequestParam(required = false) Integer qty,
            RedirectAttributes ra
    ) {
        Long medId = firstNonNull(medicamentoId, itemId, medicamento, medicamento_id);
        Integer cant = firstNonNullInt(cantidad, qty);
        int realQty = (cant == null || cant <= 0) ? 1 : cant;

        if (medId == null) {
            ra.addFlashAttribute("error", "Selecciona un item de la lista antes de agregar.");
            return redirectDetalle(id, "farmacia");
        }

        try {
            habitacionService.agregarFarmacia(id, inventarioOrigen, medId, realQty);
            ra.addFlashAttribute("success", "Item agregado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }

        return redirectDetalle(id, "farmacia");
    }

    @PostMapping("/{id}/gastos-farmacia/{itemId}/eliminar")
    public String eliminarGastoFarmacia(
            @PathVariable Long id,
            @PathVariable Long itemId,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.eliminarFarmaciaItem(id, itemId);
            ra.addFlashAttribute("success", "Item eliminado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "farmacia");
    }

    // =========================
    // HONORARIOS
    // =========================
    @PostMapping("/{id}/honorarios/agregar")
    public String agregarHonorario(
            @PathVariable Long id,
            @RequestParam(required = false) String doctorNombre,
            @RequestParam(required = false) String cargo,
            @RequestParam(required = false) BigDecimal monto,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.agregarHonorario(
                    id,
                    trimOrNull(doctorNombre),
                    trimOrNull(cargo),
                    (monto == null ? BigDecimal.ZERO : monto)
            );
            ra.addFlashAttribute("success", "Honorario agregado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    @PostMapping("/{id}/honorarios/{itemId}/eliminar")
    public String eliminarHonorario(
            @PathVariable Long id,
            @PathVariable Long itemId,
            RedirectAttributes ra
    ) {
        try {
            habitacionService.eliminarHonorarioItem(id, itemId);
            ra.addFlashAttribute("success", "Honorario eliminado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectDetalle(id, "honorarios");
    }

    // =========================
    // INSUMOS (SESSION)
    // =========================
    @PostMapping("/{id}/hospitalizacion-insumos/agregar")
    public String agregarInsumos(
            @PathVariable Long id,
            @RequestParam(value = "insumoIds", required = false) List<Long> insumoIds,
            @RequestParam(value = "medicamentoIds", required = false) List<Long> medicamentoIds,
            HttpSession session,
            RedirectAttributes ra
    ) {
        List<Long> ids = (insumoIds != null && !insumoIds.isEmpty()) ? insumoIds : medicamentoIds;

        if (ids == null || ids.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona uno o más insumos antes de agregar.");
            return redirectDetalle(id, "insumos");
        }

        habitacionService.getOrThrow(id);

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        int added = 0;

        for (Long anyId : ids) {
            if (anyId == null) continue;

            InsumoAgregado existing = null;
            for (InsumoAgregado x : insumos) {
                if (x != null && Objects.equals(x.insumoId, anyId)) {
                    existing = x;
                    break;
                }
            }

            if (existing != null) {
                existing.cantidad = (existing.cantidad <= 0 ? 1 : existing.cantidad) + 1;
                added++;
                continue;
            }

            Insumo ins = insumoRepository.findById(anyId).orElse(null);
            if (ins == null) continue;

            InsumoAgregado it = new InsumoAgregado();
            it.insumoId = anyId;
            it.titulo = safe(ins.getTitulo());
            it.precio = nz(ins.getCosto());
            it.cantidad = 1;
            insumos.add(it);
            added++;
        }

        session.setAttribute(insumosSessionKey(id), insumos);
        ra.addFlashAttribute("success", added > 0 ? ("Insumos agregados: " + added) : "No se agregaron insumos.");
        return redirectDetalle(id, "insumos");
    }

    @PostMapping("/{id}/hospitalizacion-insumos/{insumoId}/qty")
    public String cambiarQtyInsumo(
            @PathVariable Long id,
            @PathVariable Long insumoId,
            @RequestParam(value = "qty", required = false) Integer qty,
            HttpSession session,
            RedirectAttributes ra
    ) {
        habitacionService.getOrThrow(id);

        int q = (qty == null ? 1 : qty);
        if (q < 1) q = 1;

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        for (InsumoAgregado it : insumos) {
            if (it != null && Objects.equals(it.insumoId, insumoId)) {
                it.cantidad = q;
                break;
            }
        }
        session.setAttribute(insumosSessionKey(id), insumos);
        ra.addFlashAttribute("success", "Cantidad actualizada.");
        return redirectDetalle(id, "insumos");
    }

    @PostMapping("/{id}/hospitalizacion-insumos/{insumoId}/eliminar")
    public String eliminarInsumo(
            @PathVariable Long id,
            @PathVariable Long insumoId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        habitacionService.getOrThrow(id);

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        insumos.removeIf(x -> x != null && Objects.equals(x.insumoId, insumoId));
        session.setAttribute(insumosSessionKey(id), insumos);

        ra.addFlashAttribute("success", "Insumo eliminado.");
        return redirectDetalle(id, "insumos");
    }

    // =========================
    // PAGOS PARCIALES (SESSION)
    // =========================
    @PostMapping("/{id}/pagos/parcial")
    public String registrarPagoParcial(
            @PathVariable Long id,
            @RequestParam(value = "monto", required = false) BigDecimal monto,
            HttpSession session,
            RedirectAttributes ra
    ) {
        BigDecimal m = (monto == null) ? BigDecimal.ZERO : monto;
        if (m.compareTo(BigDecimal.ZERO) <= 0) {
            ra.addFlashAttribute("error", "El monto del pago debe ser mayor a 0.");
            return redirectDetalle(id, "finalizar");
        }

        habitacionService.getOrThrow(id);

        List<PagoParcial> pagos = getPagosFromSession(session, id);

        PagoParcial p = new PagoParcial();
        p.id = UUID.randomUUID().toString();
        p.monto = m;
        p.fechaEpoch = System.currentTimeMillis();

        pagos.add(p);
        session.setAttribute(pagosSessionKey(id), pagos);

        ra.addFlashAttribute("success", "Pago parcial registrado: Q. " + m);
        return redirectDetalle(id, "finalizar");
    }

    @PostMapping("/{id}/pagos/parcial/{pagoId}/eliminar")
    public String eliminarPagoParcial(
            @PathVariable Long id,
            @PathVariable String pagoId,
            HttpSession session,
            RedirectAttributes ra
    ) {
        habitacionService.getOrThrow(id);

        List<PagoParcial> pagos = getPagosFromSession(session, id);
        pagos.removeIf(x -> x != null && Objects.equals(x.id, pagoId));
        session.setAttribute(pagosSessionKey(id), pagos);

        ra.addFlashAttribute("success", "Pago eliminado.");
        return redirectDetalle(id, "finalizar");
    }

    // =========================
    // FINALIZAR
    // =========================
    @PostMapping("/{id}/finalizar")
    public String finalizar(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        try {
            EmHabitacion h = habitacionService.getOrThrow(id);

            List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
            BigDecimal totalInsumos = calcTotalInsumos(insumos);

            ResumenCuenta resumen = buildResumen(h, insumos, totalInsumos, session);
            resumen.tipoCierre = "FINALIZAR";
            session.setAttribute(resumenSessionKey(id), resumen);

            habitacionService.registrarMovimientosCierre(id, insumos, movimientoCuentaService);
            habitacionService.finalizarCuenta(id);

            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));

            ra.addFlashAttribute("success", "Cuenta finalizada. Resumen generado.");
            return "redirect:/emergencia/" + id + "/resumen";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

    // =========================
    // CREDITO
    // =========================
    @PostMapping("/{id}/credito")
    public String credito(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        try {
            EmHabitacion h = habitacionService.getOrThrow(id);

            List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
            BigDecimal totalInsumos = calcTotalInsumos(insumos);

            ResumenCuenta resumen = buildResumen(h, insumos, totalInsumos, session);
            resumen.tipoCierre = "CREDITO";
            session.setAttribute(resumenSessionKey(id), resumen);

            habitacionService.registrarMovimientosCierre(id, insumos, movimientoCuentaService);
            habitacionService.enviarACredito(id);

            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));

            ra.addFlashAttribute("success", "Cuenta enviada a crédito. Resumen generado.");
            return "redirect:/emergencia/" + id + "/resumen";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return redirectDetalle(id, "finalizar");
        }
    }

    // =========================
    // RESUMEN
    // =========================
    @GetMapping("/{id}/resumen")
    public String verResumen(@PathVariable Long id, HttpSession session, Model model) {

        Object obj = session.getAttribute(resumenSessionKey(id));
        if (obj instanceof ResumenCuenta resumen) {
            model.addAttribute("resumen", resumen);
            model.addAttribute("id", id);
            return VIEWS_BASE + "/resumen";
        }

        EmHabitacion h = habitacionService.getOrThrow(id);

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        BigDecimal totalInsumos = calcTotalInsumos(insumos);

        ResumenCuenta resumen = buildResumen(h, insumos, totalInsumos, session);
        resumen.tipoCierre = (h.getEstado() == EmHabitacion.Estado.CREDITO_POR_CERRAR) ? "CREDITO" : "RESUMEN";

        model.addAttribute("resumen", resumen);
        model.addAttribute("id", id);
        return VIEWS_BASE + "/resumen";
    }

    @GetMapping("/{id}/resumen/parcial/pdf")
    public String resumenParcialPdf(@PathVariable Long id, HttpSession session, Model model) {
        EmHabitacion h = habitacionService.getOrThrow(id);

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        BigDecimal totalInsumos = calcTotalInsumos(insumos);

        ResumenCuenta resumen = buildResumen(h, insumos, totalInsumos, session);
        model.addAttribute("resumen", resumen);
        return VIEWS_BASE + "/resumen-pdf";
    }

    @GetMapping("/{id}/resumen/pdf")
    public String resumenPdf(@PathVariable Long id, HttpSession session, Model model) {

        Object obj = session.getAttribute(resumenSessionKey(id));
        if (obj instanceof ResumenCuenta resumen) {
            model.addAttribute("resumen", resumen);
            return VIEWS_BASE + "/resumen-pdf";
        }

        EmHabitacion h = habitacionService.getOrThrow(id);

        List<InsumoAgregado> insumos = getInsumosFromSession(session, id);
        BigDecimal totalInsumos = calcTotalInsumos(insumos);

        ResumenCuenta resumen = buildResumen(h, insumos, totalInsumos, session);
        resumen.tipoCierre = (h.getEstado() == EmHabitacion.Estado.CREDITO_POR_CERRAR) ? "CREDITO" : "RESUMEN";

        model.addAttribute("resumen", resumen);
        return VIEWS_BASE + "/resumen-pdf";
    }

    // =========================
    // ELIMINAR
    // =========================
    @PostMapping("/{id}/eliminar")
    public String eliminarHabitacion(@PathVariable Long id, RedirectAttributes ra, HttpSession session) {
        try {
            habitacionService.eliminarSoloSiDisponible(id);
            session.removeAttribute(insumosSessionKey(id));
            session.removeAttribute(pagosSessionKey(id));
            session.removeAttribute(resumenSessionKey(id));
            ra.addFlashAttribute("success", "Habitación eliminada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/emergencia";
    }

    // =========================
    // HELPERS
    // =========================
    private static String redirectDetalle(Long id, String anchor) {
        return "redirect:/emergencia/" + id + (anchor == null ? "" : ("#" + anchor));
    }

    private static String resumenSessionKey(Long id) {
        return RESUMEN_SESSION_KEY_PREFIX + id;
    }

    private static String insumosSessionKey(Long id) {
        return INSUMOS_SESSION_KEY_PREFIX + id;
    }

    private static String pagosSessionKey(Long id) {
        return PAGOS_SESSION_KEY_PREFIX + id;
    }

    private static List<PagoParcial> getPagosFromSession(HttpSession session, Long id) {
        Object obj = session.getAttribute(pagosSessionKey(id));
        if (obj instanceof List<?> list) {
            List<PagoParcial> out = new ArrayList<>();
            for (Object x : list) if (x instanceof PagoParcial pp) out.add(pp);
            return out;
        }
        return new ArrayList<>();
    }

    private static BigDecimal calcTotalPagado(List<PagoParcial> pagos) {
        BigDecimal t = BigDecimal.ZERO;
        for (PagoParcial p : safeList(pagos)) {
            if (p == null || p.monto == null) continue;
            if (p.monto.compareTo(BigDecimal.ZERO) <= 0) continue;
            t = t.add(p.monto);
        }
        return t;
    }

    private static List<InsumoAgregado> getInsumosFromSession(HttpSession session, Long id) {
        Object obj = session.getAttribute(insumosSessionKey(id));
        if (obj instanceof List<?> list) {
            List<InsumoAgregado> out = new ArrayList<>();
            for (Object x : list) if (x instanceof InsumoAgregado ia) out.add(ia);
            return out;
        }
        return new ArrayList<>();
    }

    private static BigDecimal calcTotalInsumos(List<InsumoAgregado> insumos) {
        BigDecimal t = BigDecimal.ZERO;
        for (InsumoAgregado it : safeList(insumos)) {
            if (it == null) continue;
            BigDecimal precio = nz(it.precio);
            int qty = (it.cantidad <= 0 ? 0 : it.cantidad);
            if (qty <= 0) continue;
            t = t.add(precio.multiply(BigDecimal.valueOf(qty)));
        }
        return t;
    }

    private ResumenCuenta buildResumen(
            EmHabitacion habitacion,
            List<InsumoAgregado> insumos,
            BigDecimal totalInsumos,
            HttpSession session
    ) {

        ResumenCuenta resumen = new ResumenCuenta();
        Long hid = (habitacion == null ? null : habitacion.getId());

        resumen.habitacionId = hid;
        resumen.habitacionNombre = (habitacion == null ? null : habitacion.getNombre());
        resumen.estadoAntes = (habitacion == null ? "" : String.valueOf(habitacion.getEstado()));

        // Paciente
        resumen.pacienteNombre = (habitacion == null ? null : habitacion.getPacienteNombre());
        resumen.pacienteEdad = (habitacion == null ? null : habitacion.getPacienteEdad());
        resumen.pacienteDpi = (habitacion == null ? null : habitacion.getPacienteDpi());
        resumen.pacienteTelefono = (habitacion == null ? null : habitacion.getPacienteTelefono());
        resumen.pacienteCorreo = (habitacion == null ? null : habitacion.getPacienteCorreo());

        resumen.diagnostico = (habitacion == null ? null : safe(habitacion.getDiagnostico()));
        resumen.tituloProcedimiento = resumen.diagnostico; // compat
        resumen.planTratamiento = (habitacion == null ? null : safe(habitacion.getPlanTratamiento()));

        // ========= FARMACIA EXTERNA =========
        resumen.gastosFarmacia = (habitacion != null && habitacion.getGastosFarmacia() != null)
                ? habitacion.getGastosFarmacia()
                : new ArrayList<>();

        resumen.farmacia = new ArrayList<>();
        BigDecimal totalFarmacia = BigDecimal.ZERO;

        for (EmGastoFarmaciaItem it : resumen.gastosFarmacia) {
            if (it == null) continue;

            BigDecimal pu = (it.getPrecioUnitario() == null) ? BigDecimal.ZERO : it.getPrecioUnitario();
            Integer cantObj = it.getCantidad();
            int cant = (cantObj == null || cantObj <= 0) ? 0 : cantObj;

            if (cant <= 0) continue;

            ResumenFarmaciaItem dto = new ResumenFarmaciaItem();
            dto.nombre = it.getNombre();
            dto.presentacion = it.getPresentacion();
            dto.precioUnitario = pu;
            dto.cantidad = cant;
            dto.subtotal = pu.multiply(BigDecimal.valueOf(cant));

            totalFarmacia = totalFarmacia.add(dto.subtotal);
            resumen.farmacia.add(dto);
        }

        resumen.totalFarmacia = totalFarmacia;

        // Alias para resumen-pdf.html (que usa "medicamentos")
        resumen.medicamentos = resumen.farmacia;
        resumen.totalMedicamentos = resumen.totalFarmacia;

        // ========= INSUMOS =========
        resumen.insumosAgregados = (insumos != null) ? insumos : new ArrayList<>();
        resumen.insumos = new ArrayList<>();

        BigDecimal totalInsumosCalc = BigDecimal.ZERO;
        for (InsumoAgregado ins : resumen.insumosAgregados) {
            if (ins == null) continue;

            BigDecimal precio = (ins.precio == null) ? BigDecimal.ZERO : ins.precio;
            int cant = (ins.cantidad <= 0) ? 0 : ins.cantidad;
            if (cant <= 0) continue;

            ResumenInsumoItem dto = new ResumenInsumoItem();
            dto.nombre = ins.titulo;
            dto.presentacion = "Costo fijo";
            dto.descripcion = "Costo fijo";
            dto.precio = precio;
            dto.costoUnitario = precio;
            dto.cantidad = cant;
            dto.subtotal = precio.multiply(BigDecimal.valueOf(cant));

            totalInsumosCalc = totalInsumosCalc.add(dto.subtotal);
            resumen.insumos.add(dto);
        }

        if ((resumen.insumosAgregados == null || resumen.insumosAgregados.isEmpty()) && totalInsumos != null) {
            resumen.totalInsumos = totalInsumos;
        } else {
            resumen.totalInsumos = totalInsumosCalc;
        }

        // ========= HONORARIOS =========
        resumen.honorariosMedicos = (habitacion != null && habitacion.getHonorariosMedicos() != null)
                ? habitacion.getHonorariosMedicos()
                : new ArrayList<>();

        resumen.honorarios = new ArrayList<>();
        BigDecimal totalHonorarios = BigDecimal.ZERO;

        for (EmHonorarioMedicoItem h : resumen.honorariosMedicos) {
            if (h == null) continue;

            BigDecimal monto = (h.getMonto() == null) ? BigDecimal.ZERO : h.getMonto();

            ResumenHonorarioItem dto = new ResumenHonorarioItem();
            dto.doctorNombre = h.getDoctorNombre();
            dto.cargo = h.getCargo();
            dto.monto = monto;

            totalHonorarios = totalHonorarios.add(monto);
            resumen.honorarios.add(dto);
        }

        resumen.totalHonorarios = totalHonorarios;
        resumen.totalHonorariosMedicos = totalHonorarios;

        // ========= TOTAL =========
        resumen.totalIntervencion = resumen.totalMedicamentos
                .add(resumen.totalInsumos)
                .add(resumen.totalHonorarios);

        resumen.totalCuenta = resumen.totalIntervencion;

        // Formatos
        resumen.totalFarmaciaFmt = fmt(resumen.totalFarmacia);
        resumen.totalMedicamentosFmt = fmt(resumen.totalMedicamentos);
        resumen.totalInsumosFmt = fmt(resumen.totalInsumos);
        resumen.totalHonorariosFmt = fmt(resumen.totalHonorarios);
        resumen.totalIntervencionFmt = fmt(resumen.totalIntervencion);
        resumen.totalCuentaFmt = fmt(resumen.totalCuenta);

        // Pagos (session)
        List<PagoParcial> pagos = (hid == null) ? new ArrayList<>() : getPagosFromSession(session, hid);
        resumen.totalPagado = calcTotalPagado(pagos);
        resumen.saldoPendiente = resumen.totalIntervencion.subtract(resumen.totalPagado);
        if (resumen.saldoPendiente.compareTo(BigDecimal.ZERO) < 0) resumen.saldoPendiente = BigDecimal.ZERO;
        resumen.saldoPendienteFmt = fmt(resumen.saldoPendiente);

        return resumen;
    }

    // ✅ FIX: Optional<Usuario> -> Usuario
    private Usuario getUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return usuarioRepository.findByUsername(auth.getName()).orElse(null);
    }

    private static Long firstNonNull(Long... vals) {
        if (vals == null) return null;
        for (Long v : vals) if (v != null) return v;
        return null;
    }

    private static Integer firstNonNullInt(Integer... vals) {
        if (vals == null) return null;
        for (Integer v : vals) if (v != null) return v;
        return null;
    }

    private static Integer parseIntegerOrNull(String s) {
        try {
            if (s == null) return null;
            String t = s.trim();
            if (t.isBlank()) return null;
            return Integer.parseInt(t);
        } catch (Exception e) {
            return null;
        }
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private static String safe(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static <T> List<T> safeList(List<T> list) {
        return (list == null) ? new ArrayList<>() : list;
    }

    private static String firstNonBlank(String a, String b) {
        String x = trimOrNull(a);
        if (x != null) return x;
        return trimOrNull(b);
    }

    private static String joinNombre(String nombres, String apellidos) {
        String n = trimOrNull(nombres);
        String a = trimOrNull(apellidos);
        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;
        return (n + " " + a).trim();
    }

    private static class NameParts {
        String nombres;
        String apellidos;
        NameParts(String n, String a) { this.nombres = n; this.apellidos = a; }
    }

    // Divide "Juan Pablo Perez Lopez" => nombres="Juan Pablo Perez", apellidos="Lopez"
    // Si solo hay 1 palabra => apellidos=null
    private static NameParts splitNombreApellido(String full) {
        String t = trimOrNull(full);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.trim().split("\\s+");
        if (parts.length <= 1) return new NameParts(t, null);

        String ap = parts[parts.length - 1];
        String nom = String.join(" ", Arrays.copyOf(parts, parts.length - 1)).trim();
        return new NameParts(trimOrNull(nom), trimOrNull(ap));
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.trim().isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    // =========================
    // DTOs internos (Session/Resumen)
    // =========================
    public static class FarmaciaExternaItem {
        public Long id;
        public String nombre;
        public String presentacion;
        public Integer stockActual;
        public BigDecimal precioVenta;
    }

    public static class PacienteLite {
        public Long id;
        public String nombres;
        public String apellidos;
        public String nombreCompleto;
        public String dpi;
        public String telefono;
        public String email;
        public Integer edad;
    }

    public static class InsumoAgregado {
        public Long insumoId;
        public String titulo;
        public BigDecimal precio;
        public int cantidad;
    }

    public static class PagoParcial {
        public String id;
        public BigDecimal monto;
        public long fechaEpoch;
    }

    public static class ResumenCuenta {
        public Long habitacionId;
        public String habitacionNombre;
        public String estadoAntes;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String pacienteDpi;
        public String pacienteTelefono;
        public String pacienteCorreo;

        public String diagnostico;
        public String planTratamiento;

        // compat
        public String tituloProcedimiento;

        // raw (compat)
        public List<EmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
        public List<EmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();
        public List<InsumoAgregado> insumosAgregados = new ArrayList<>();

        // listas que iteran los templates
        public List<ResumenFarmaciaItem> farmacia = new ArrayList<>();
        public List<ResumenFarmaciaItem> medicamentos = new ArrayList<>();
        public List<ResumenInsumoItem> insumos = new ArrayList<>();
        public List<ResumenHonorarioItem> honorarios = new ArrayList<>();

        public BigDecimal totalFarmacia = BigDecimal.ZERO;
        public BigDecimal totalMedicamentos = BigDecimal.ZERO;
        public BigDecimal totalInsumos = BigDecimal.ZERO;

        public BigDecimal totalHonorarios = BigDecimal.ZERO;
        public BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;

        public BigDecimal totalIntervencion = BigDecimal.ZERO;
        public BigDecimal totalCuenta = BigDecimal.ZERO;

        public BigDecimal totalPagado = BigDecimal.ZERO;
        public BigDecimal saldoPendiente = BigDecimal.ZERO;

        public String totalFarmaciaFmt;
        public String totalMedicamentosFmt;
        public String totalInsumosFmt;
        public String totalHonorariosFmt;
        public String totalIntervencionFmt;
        public String totalCuentaFmt;
        public String saldoPendienteFmt;

        public String tipoCierre;
    }

    public static class ResumenFarmaciaItem {
        public String nombre;
        public String presentacion;
        public BigDecimal precioUnitario = BigDecimal.ZERO;
        public int cantidad = 0;
        public BigDecimal subtotal = BigDecimal.ZERO;
    }

    public static class ResumenInsumoItem {
        public String nombre;

        public String presentacion;
        public BigDecimal precio = BigDecimal.ZERO;

        public String descripcion;
        public BigDecimal costoUnitario = BigDecimal.ZERO;

        public int cantidad = 0;
        public BigDecimal subtotal = BigDecimal.ZERO;
    }

    public static class ResumenHonorarioItem {
        public String doctorNombre;
        public String cargo;
        public BigDecimal monto = BigDecimal.ZERO;
    }
}