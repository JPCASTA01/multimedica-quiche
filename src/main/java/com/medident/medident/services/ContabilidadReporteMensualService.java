package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.CobroCuentaHospitalaria;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class ContabilidadReporteMensualService {

    private static final long MODULO_EMERGENCIA_OFFSET = EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET;
    private static final long MODULO_CIRUGIA_MENOR_OFFSET = CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET;
    private static final Set<String> CIRUGIA_KEYWORDS = Set.of(
            "CIRUG", "CESAREA", "LAPAROS", "COLECIST", "APENDIC", "QUIRURG", "PROCEDIM"
    );

    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository;
    private final ObjectMapper objectMapper;

    public ContabilidadReporteMensualService(
            GmResumenHistoricoRepository resumenHistoricoRepository,
            CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository,
            ObjectMapper objectMapper
    ) {
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.cobroCuentaHospitalariaRepository = cobroCuentaHospitalariaRepository;
        this.objectMapper = objectMapper;
    }

    public ReporteMensualResultado generarReporte(YearMonth mes, String modulo, String paciente, String metodoPago) {
        YearMonth mesNormalizado = (mes == null ? YearMonth.now() : mes);
        LocalDate hoy = LocalDate.now();
        LocalDate desde = mesNormalizado.atDay(1);
        LocalDate hasta = mesNormalizado.equals(YearMonth.from(hoy)) ? hoy : mesNormalizado.atEndOfMonth();
        if (hasta.isBefore(desde)) {
            hasta = desde;
        }

        LocalDateTime desdeDt = desde.atStartOfDay();
        LocalDateTime hastaDt = hasta.plusDays(1).atStartOfDay().minusNanos(1);
        String moduloNorm = normalizeModulo(modulo);
        String pacienteNorm = normalizeText(paciente);
        String metodoPagoNorm = normalizeText(metodoPago);

        List<GmResumenHistorico> resumenes = resumenHistoricoRepository
                .findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desdeDt, hastaDt);

        Map<String, CobroCuentaHospitalaria> cobrosPorResumen = resolveCobros(resumenes);

        List<ReporteMensualFila> filas = new ArrayList<>();
        for (GmResumenHistorico resumen : resumenes) {
            if (resumen == null) {
                continue;
            }

            String filaModulo = resolverModulo(resumen.getHabitacionId());
            if (!"todos".equals(moduloNorm) && !moduloNorm.equalsIgnoreCase(filaModulo)) {
                continue;
            }

            CobroCuentaHospitalaria cobro = cobrosPorResumen.get(safe(resumen.getResumenUuid()));
            String metodoPagoFila = normalizeText(cobro != null && cobro.getMetodoPago() != null
                    ? cobro.getMetodoPago().name()
                    : null);
            if (metodoPagoNorm != null && (metodoPagoFila == null || !metodoPagoFila.contains(metodoPagoNorm))) {
                continue;
            }

            String pacienteFila = normalizeText(resumen.getPacienteNombre());
            if (pacienteNorm != null && (pacienteFila == null || !pacienteFila.contains(pacienteNorm))) {
                continue;
            }

            FarmaciaSplit split = calcularFarmaciaSplit(resumen.getFarmaciaDetalleJson(), resumen.getTotalFarmacia());
            String procedimiento = safe(resumen.getDiagnostico());
            TipoAtencion tipoAtencion = clasificarTipoAtencion(procedimiento, filaModulo);

            List<HonorarioDetalle> honorariosDetalle = parseHonorariosDetalle(resumen.getHonorariosDetalleJson());
            ReporteMensualFila fila = new ReporteMensualFila(
                    resumen.getResumenUuid(),
                    resumen.getFechaFinalizacion(),
                    filaModulo,
                    safe(resumen.getHabitacionNombre()),
                    safe(resumen.getPacienteNombre()),
                    procedimiento,
                    metodoPagoFila == null ? "SIN REGISTRO" : metodoPagoFila,
                    safe(cobro != null ? cobro.getNumeroTransaccion() : null),
                    nvl(resumen.getTotalInsumos()),
                    nvl(resumen.getTotalHonorarios()),
                    nvl(resumen.getTotalLaboratorios()),
                    split.global(),
                    split.publico(),
                    nvl(resumen.getTotalGeneral()),
                    tipoAtencion,
                    honorariosDetalle
            );
            filas.add(fila);
        }

        filas.sort(Comparator
                .comparing(ReporteMensualFila::fecha, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ReporteMensualFila::pacienteNombre, String.CASE_INSENSITIVE_ORDER));

        Dashboard dashboard = construirDashboard(filas, mesNormalizado, desde, hasta);
        return new ReporteMensualResultado(
                filas,
                dashboard,
                mesNormalizado,
                desde,
                hasta,
                moduloNorm,
                paciente == null ? "" : paciente.trim(),
                metodoPago == null ? "" : metodoPago.trim()
        );
    }

    private Map<String, CobroCuentaHospitalaria> resolveCobros(List<GmResumenHistorico> resumenes) {
        List<String> uuids = resumenes.stream()
                .map(GmResumenHistorico::getResumenUuid)
                .filter(v -> v != null && !v.isBlank())
                .distinct()
                .toList();
        if (uuids.isEmpty()) {
            return Map.of();
        }

        List<CobroCuentaHospitalaria> cobros = cobroCuentaHospitalariaRepository.findByResumenUuidInOrderByFechaHoraDesc(uuids);
        Map<String, CobroCuentaHospitalaria> out = new HashMap<>();
        for (CobroCuentaHospitalaria cobro : cobros) {
            if (cobro == null) {
                continue;
            }
            String key = safe(cobro.getResumenUuid());
            if (key.isBlank() || out.containsKey(key)) {
                continue;
            }
            out.put(key, cobro);
        }
        return out;
    }

    private Dashboard construirDashboard(List<ReporteMensualFila> filas, YearMonth mes, LocalDate desde, LocalDate hasta) {
        BigDecimal totalIngresado = BigDecimal.ZERO;
        BigDecimal totalHospitalizacion = BigDecimal.ZERO;
        BigDecimal totalHonorarios = BigDecimal.ZERO;
        BigDecimal totalLaboratorios = BigDecimal.ZERO;
        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        int consultas = 0;
        int cirugias = 0;
        int cirugiasMenores = 0;
        int emergencias = 0;
        int hospitalizaciones = 0;

        Map<LocalDate, BigDecimal> ingresosPorDia = new TreeMap<>();
        Set<String> pacientesUnicos = new java.util.HashSet<>();

        for (ReporteMensualFila fila : filas) {
            if (fila == null) {
                continue;
            }
            totalIngresado = totalIngresado.add(nvl(fila.totalPaciente()));
            totalHospitalizacion = totalHospitalizacion.add(nvl(fila.hospitalizacion()));
            totalHonorarios = totalHonorarios.add(nvl(fila.honorarios()));
            totalLaboratorios = totalLaboratorios.add(nvl(fila.laboratorios()));
            totalFarmaciaGlobal = totalFarmaciaGlobal.add(nvl(fila.farmaciaGlobal()));
            totalFarmaciaPublico = totalFarmaciaPublico.add(nvl(fila.farmaciaPublico()));

            if (!safe(fila.pacienteNombre()).isBlank()) {
                pacientesUnicos.add(fila.pacienteNombre().trim().toUpperCase(Locale.ROOT));
            }
            if (fila.fecha() != null) {
                LocalDate fecha = fila.fecha().toLocalDate();
                ingresosPorDia.merge(fecha, nvl(fila.totalPaciente()), BigDecimal::add);
            }

            switch (fila.tipoAtencion()) {
                case CIRUGIA_MENOR -> cirugiasMenores++;
                case CIRUGIA -> cirugias++;
                case EMERGENCIA -> emergencias++;
                case CONSULTA -> consultas++;
            }
            if ("gastos-medicos".equalsIgnoreCase(fila.modulo())) {
                hospitalizaciones++;
            }
        }

        int diasGrafica = Math.max(1, hasta.getDayOfMonth());
        BigDecimal maxDia = BigDecimal.ZERO;
        List<SerieDiaria> serie = new ArrayList<>();
        for (int d = 1; d <= diasGrafica; d++) {
            LocalDate fecha = mes.atDay(d);
            BigDecimal monto = ingresosPorDia.getOrDefault(fecha, BigDecimal.ZERO);
            if (monto.compareTo(maxDia) > 0) {
                maxDia = monto;
            }
            serie.add(new SerieDiaria(d, monto));
        }

        List<SerieDiaria> serieEscalada = new ArrayList<>();
        for (SerieDiaria punto : serie) {
            int altura = maxDia.compareTo(BigDecimal.ZERO) <= 0
                    ? 12
                    : punto.monto().multiply(BigDecimal.valueOf(100))
                    .divide(maxDia, 0, RoundingMode.HALF_UP)
                    .intValue();
            int alturaPx = Math.max(12, Math.min(150, (int) Math.round((altura / 100.0) * 150.0)));
            alturaPx = punto.monto().compareTo(BigDecimal.ZERO) > 0 ? Math.max(18, alturaPx) : 12;
            serieEscalada.add(new SerieDiaria(punto.dia(), punto.monto(), alturaPx));
        }

        List<RubroBarra> rubros = List.of(
                new RubroBarra("Hospitalización", totalHospitalizacion),
                new RubroBarra("Honorarios", totalHonorarios),
                new RubroBarra("Laboratorios", totalLaboratorios),
                new RubroBarra("Farmacia Global", totalFarmaciaGlobal),
                new RubroBarra("Farmacia al Público", totalFarmaciaPublico)
        );
        BigDecimal maxRubro = rubros.stream()
                .map(RubroBarra::monto)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        List<RubroBarra> rubrosEscalados = rubros.stream()
                .map(r -> {
                    int porcentaje = maxRubro.compareTo(BigDecimal.ZERO) <= 0
                            ? 0
                            : r.monto().multiply(BigDecimal.valueOf(100))
                            .divide(maxRubro, 0, RoundingMode.HALF_UP)
                            .intValue();
                    return new RubroBarra(r.nombre(), r.monto(), Math.max(0, Math.min(100, porcentaje)));
                })
                .toList();

        BigDecimal ticketPromedio = filas.isEmpty()
                ? BigDecimal.ZERO
                : totalIngresado.divide(BigDecimal.valueOf(filas.size()), 2, RoundingMode.HALF_UP);

        String tituloPeriodo = mes.getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "GT"))
                + " " + mes.getYear();
        tituloPeriodo = tituloPeriodo.substring(0, 1).toUpperCase(Locale.ROOT) + tituloPeriodo.substring(1);

        return new Dashboard(
                tituloPeriodo,
                totalIngresado,
                filas.size(),
                pacientesUnicos.size(),
                ticketPromedio,
                consultas,
                cirugias,
                cirugiasMenores,
                emergencias,
                hospitalizaciones,
                serieEscalada,
                rubrosEscalados
        );
    }

    private TipoAtencion clasificarTipoAtencion(String procedimiento, String modulo) {
        if ("cirugia-menor".equalsIgnoreCase(modulo)) {
            return TipoAtencion.CIRUGIA_MENOR;
        }
        if ("emergencia".equalsIgnoreCase(modulo)) {
            return TipoAtencion.EMERGENCIA;
        }
        String text = safe(procedimiento).toUpperCase(Locale.ROOT);
        for (String keyword : CIRUGIA_KEYWORDS) {
            if (text.contains(keyword)) {
                return TipoAtencion.CIRUGIA;
            }
        }
        return TipoAtencion.CONSULTA;
    }

    private List<HonorarioDetalle> parseHonorariosDetalle(String honorariosJson) {
        List<Map<String, Object>> rows = readJsonList(honorariosJson);
        List<HonorarioDetalle> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            BigDecimal monto = resolveSubtotal(row);
            if (monto.compareTo(BigDecimal.ZERO) <= 0) {
                monto = asBigDecimal(row.get("monto"));
            }
            if (monto.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String doctor = firstText(row, "doctorNombre", "doctor", "nombre", "medico");
            String cargo = firstText(row, "cargo", "rol", "especialidad", "puesto");
            String origen = firstText(row, "origen", "source", "tipoOrigen");
            out.add(new HonorarioDetalle(
                    safe(doctor),
                    safe(cargo),
                    safe(origen),
                    monto
            ));
        }
        return out;
    }

    private FarmaciaSplit calcularFarmaciaSplit(String farmaciaJson, BigDecimal totalFarmaciaEntity) {
        List<Map<String, Object>> rows = readJsonList(farmaciaJson);
        BigDecimal publico = BigDecimal.ZERO;
        BigDecimal global = BigDecimal.ZERO;

        for (Map<String, Object> row : rows) {
            if (row == null) {
                continue;
            }
            String origen = normalizeText(firstText(row, "origen", "source", "tipoOrigen"));
            BigDecimal subtotal = resolveSubtotal(row);
            if (subtotal.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if ("EXTERNA".equalsIgnoreCase(origen)) {
                publico = publico.add(subtotal);
            } else {
                global = global.add(subtotal);
            }
        }

        BigDecimal totalEntity = nvl(totalFarmaciaEntity);
        if (global.add(publico).compareTo(BigDecimal.ZERO) == 0 && totalEntity.compareTo(BigDecimal.ZERO) > 0) {
            global = totalEntity;
        } else {
            BigDecimal diferencia = totalEntity.subtract(global.add(publico));
            if (diferencia.compareTo(BigDecimal.ZERO) > 0) {
                global = global.add(diferencia);
            }
        }
        return new FarmaciaSplit(global, publico);
    }

    private BigDecimal resolveSubtotal(Map<String, Object> row) {
        BigDecimal subtotal = asBigDecimal(row.get("subtotal"));
        if (subtotal.compareTo(BigDecimal.ZERO) > 0) {
            return subtotal;
        }
        BigDecimal monto = asBigDecimal(row.get("monto"));
        if (monto.compareTo(BigDecimal.ZERO) > 0) {
            return monto;
        }
        BigDecimal precio = asBigDecimal(row.get("precioUnitario"));
        BigDecimal cantidad = asBigDecimal(row.get("cantidad"));
        if (precio.compareTo(BigDecimal.ZERO) > 0 && cantidad.compareTo(BigDecimal.ZERO) > 0) {
            return precio.multiply(cantidad);
        }
        return BigDecimal.ZERO;
    }

    private String resolverModulo(Long habitacionId) {
        if (habitacionId != null && habitacionId >= MODULO_CIRUGIA_MENOR_OFFSET) {
            return "cirugia-menor";
        }
        if (habitacionId != null && habitacionId >= MODULO_EMERGENCIA_OFFSET) {
            return "emergencia";
        }
        return "gastos-medicos";
    }

    private String normalizeModulo(String modulo) {
        String val = normalizeText(modulo);
        if (val == null) {
            return "gastos-medicos";
        }
        if (val.contains("CIRUGIA") && val.contains("MENOR")) {
            return "cirugia-menor";
        }
        if (val.contains("EMERGENCIA")) {
            return "emergencia";
        }
        if (val.contains("GASTOS")) {
            return "gastos-medicos";
        }
        return "gastos-medicos";
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim().replaceAll("\\s+", " ");
        if (out.isBlank()) {
            return null;
        }
        return out.toUpperCase(Locale.ROOT);
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            String raw = String.valueOf(value).trim()
                    .replace("Q.", "")
                    .replace("Q", "")
                    .replace(",", "");
            return raw.isBlank() ? BigDecimal.ZERO : new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private String firstText(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            if (!row.containsKey(key)) {
                continue;
            }
            String value = safe(row.get(key) == null ? null : String.valueOf(row.get(key)));
            if (!value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private List<Map<String, Object>> readJsonList(String json) {
        try {
            String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
            Object parsed = objectMapper.readValue(source, Object.class);
            return normalizeJsonList(parsed);
        } catch (Exception ex) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeJsonList(Object parsed) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (parsed == null) {
            return out;
        }
        if (parsed instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    out.add((Map<String, Object>) map);
                }
            }
            return out;
        }
        if (parsed instanceof Map<?, ?> map) {
            for (String key : List.of("items", "detalle", "detalles", "lista", "data")) {
                Object nested = map.get(key);
                if (nested != null) {
                    return normalizeJsonList(nested);
                }
            }
            out.add((Map<String, Object>) map);
        }
        return out;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private record FarmaciaSplit(BigDecimal global, BigDecimal publico) {
    }

    public enum TipoAtencion {
        CONSULTA,
        CIRUGIA,
        CIRUGIA_MENOR,
        EMERGENCIA
    }

    public record ReporteMensualFila(
            String resumenUuid,
            LocalDateTime fecha,
            String modulo,
            String habitacionNombre,
            String pacienteNombre,
            String procedimiento,
            String metodoPago,
            String boletaNumero,
            BigDecimal hospitalizacion,
            BigDecimal honorarios,
            BigDecimal laboratorios,
            BigDecimal farmaciaGlobal,
            BigDecimal farmaciaPublico,
            BigDecimal totalPaciente,
            TipoAtencion tipoAtencion,
            List<HonorarioDetalle> honorariosDetalle
    ) {
    }

    public record HonorarioDetalle(
            String doctorNombre,
            String cargo,
            String origen,
            BigDecimal monto
    ) {
    }

    public record SerieDiaria(
            int dia,
            BigDecimal monto,
            int porcentajeAltura
    ) {
        public SerieDiaria(int dia, BigDecimal monto) {
            this(dia, monto, 0);
        }
    }

    public record RubroBarra(
            String nombre,
            BigDecimal monto,
            int porcentaje
    ) {
        public RubroBarra(String nombre, BigDecimal monto) {
            this(nombre, monto, 0);
        }
    }

    public record Dashboard(
            String tituloPeriodo,
            BigDecimal totalIngresado,
            int registros,
            int pacientesUnicos,
            BigDecimal ticketPromedio,
            int consultas,
            int cirugias,
            int cirugiasMenores,
            int emergencias,
            int hospitalizaciones,
            List<SerieDiaria> ingresosPorDia,
            List<RubroBarra> rubros
    ) {
    }

    public record ReporteMensualResultado(
            List<ReporteMensualFila> filas,
            Dashboard dashboard,
            YearMonth mes,
            LocalDate desde,
            LocalDate hasta,
            String moduloSeleccionado,
            String pacienteFiltro,
            String metodoPagoFiltro
    ) {
        public List<String> metodosDisponibles() {
            return filas.stream()
                    .map(ReporteMensualFila::metodoPago)
                    .filter(v -> v != null && !v.isBlank())
                    .map(String::toUpperCase)
                    .distinct()
                    .sorted()
                    .toList();
        }

        public Map<String, Integer> volumenPorTipo() {
            Map<String, Integer> out = new LinkedHashMap<>();
            out.put("CONSULTAS", 0);
            out.put("CIRUGÍAS", 0);
            out.put("CIRUGÍAS MENORES", 0);
            out.put("EMERGENCIAS", 0);
            for (ReporteMensualFila fila : filas) {
                if (fila == null) {
                    continue;
                }
                switch (fila.tipoAtencion()) {
                    case CONSULTA -> out.put("CONSULTAS", out.get("CONSULTAS") + 1);
                    case CIRUGIA -> out.put("CIRUGÍAS", out.get("CIRUGÍAS") + 1);
                    case CIRUGIA_MENOR -> out.put("CIRUGÍAS MENORES", out.get("CIRUGÍAS MENORES") + 1);
                    case EMERGENCIA -> out.put("EMERGENCIAS", out.get("EMERGENCIAS") + 1);
                }
            }
            return out;
        }
    }
}
