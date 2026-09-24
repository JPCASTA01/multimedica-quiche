package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ContabilidadReporteInsumosFarmaciaService {

    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final ObjectMapper objectMapper;

    public ContabilidadReporteInsumosFarmaciaService(
            GmResumenHistoricoRepository resumenHistoricoRepository,
            ObjectMapper objectMapper
    ) {
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.objectMapper = objectMapper;
    }

    public ReporteResultado generarReporte(LocalDate desde, LocalDate hasta) {
        LocalDate hoy = LocalDate.now();
        LocalDate desdeSafe = desde == null ? hoy : desde;
        LocalDate hastaSafe = hasta == null ? hoy : hasta;
        if (hastaSafe.isBefore(desdeSafe)) {
            LocalDate tmp = desdeSafe;
            desdeSafe = hastaSafe;
            hastaSafe = tmp;
        }

        LocalDateTime desdeDt = desdeSafe.atStartOfDay();
        LocalDateTime hastaDt = hastaSafe.plusDays(1).atStartOfDay().minusNanos(1);
        List<GmResumenHistorico> resumenes = resumenHistoricoRepository
                .findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desdeDt, hastaDt);

        List<ReporteFila> filas = new ArrayList<>();
        for (GmResumenHistorico resumen : resumenes) {
            if (resumen == null) {
                continue;
            }
            filas.addAll(parseFarmaciaItems(resumen));
            filas.addAll(parseInsumoItems(resumen));
        }

        filas.sort(Comparator
                .comparing(ReporteFila::fecha, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ReporteFila::modulo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ReporteFila::paciente, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ReporteFila::habitacion, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ReporteFila::tipo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ReporteFila::nombre, String.CASE_INSENSITIVE_ORDER));
        filas = consolidarFilasRepetidas(filas);

        BigDecimal totalCantidad = BigDecimal.ZERO;
        for (ReporteFila fila : filas) {
            totalCantidad = totalCantidad.add(nvl(fila.cantidad()));
        }

        return new ReporteResultado(
                filas,
                desdeSafe,
                hastaSafe,
                new Dashboard(filas.size(), contarPacientesUnicos(filas), totalCantidad)
        );
    }

    private List<ReporteFila> consolidarFilasRepetidas(List<ReporteFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }
        Map<String, ReporteFila> agrupadas = new LinkedHashMap<>();
        for (ReporteFila fila : filas) {
            if (fila == null) {
                continue;
            }
            String key = safe(fila.fecha() == null ? "" : fila.fecha().toString())
                    + "|" + normalizeText(fila.modulo())
                    + "|" + normalizeText(fila.paciente())
                    + "|" + normalizeText(fila.habitacion())
                    + "|" + safe(fila.usuario())
                    + "|" + normalizeText(fila.tipo())
                    + "|" + normalizeText(fila.nombre());

            ReporteFila existente = agrupadas.get(key);
            if (existente == null) {
                agrupadas.put(key, fila);
                continue;
            }
            agrupadas.put(key, new ReporteFila(
                    existente.fecha(),
                    existente.modulo(),
                    existente.paciente(),
                    existente.habitacion(),
                    existente.tipo(),
                    existente.nombre(),
                    nvl(existente.cantidad()).add(nvl(fila.cantidad())),
                    existente.usuario()
            ));
        }
        return new ArrayList<>(agrupadas.values());
    }

    private int contarPacientesUnicos(List<ReporteFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return 0;
        }
        java.util.Set<String> unicos = new java.util.HashSet<>();
        for (ReporteFila fila : filas) {
            String key = normalizeText(fila.modulo()) + "|" + normalizeText(fila.paciente()) + "|" + normalizeText(fila.habitacion());
            unicos.add(key);
        }
        return unicos.size();
    }

    private List<ReporteFila> parseFarmaciaItems(GmResumenHistorico resumen) {
        List<Map<String, Object>> rows = readJsonList(resumen.getFarmaciaDetalleJson());
        List<ReporteFila> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            BigDecimal cantidad = resolveCantidad(row);
            if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String tipo = resolveInventarioLabel(row, "FARMACIA GENERAL");
            String nombre = firstText(row, "nombre", "medicamento", "item", "descripcion", "titulo");
            out.add(new ReporteFila(
                    resumen.getFechaFinalizacion(),
                    resolverModulo(resumen.getHabitacionId()),
                    safe(resumen.getPacienteNombre()),
                    safe(resumen.getHabitacionNombre()),
                    tipo,
                    safe(nombre),
                    cantidad,
                    firstText(row, "usuarioRegistro").isBlank() ? "Sin registro" : firstText(row, "usuarioRegistro")
            ));
        }
        return out;
    }

    private List<ReporteFila> parseInsumoItems(GmResumenHistorico resumen) {
        List<Map<String, Object>> rows = readJsonList(resumen.getInsumosDetalleJson());
        List<ReporteFila> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (row == null || row.isEmpty()) {
                continue;
            }
            BigDecimal cantidad = resolveCantidad(row);
            if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            String tipo = resolveInventarioLabel(row, "INSUMOS");
            String nombre = firstText(row, "nombre", "insumo", "item", "descripcion", "titulo");
            out.add(new ReporteFila(
                    resumen.getFechaFinalizacion(),
                    resolverModulo(resumen.getHabitacionId()),
                    safe(resumen.getPacienteNombre()),
                    safe(resumen.getHabitacionNombre()),
                    tipo,
                    safe(nombre),
                    cantidad,
                    firstText(row, "usuarioRegistro").isBlank() ? "Sin registro" : firstText(row, "usuarioRegistro")
            ));
        }
        return out;
    }

    private String resolveInventarioLabel(Map<String, Object> row, String fallback) {
        String origen = normalizeText(firstText(row, "origen", "source", "tipoOrigen"));
        if (origen.contains("EXTERNA")) {
            return "FARMACIA PUBLICO";
        }
        if (origen.contains("USO_PACIENTE_INTERNO")) {
            return "USO DE PACIENTE INTERNO";
        }
        if (origen.contains("CARRITO_ROJO")) {
            return "CARRITO ROJO";
        }
        if (origen.contains("INTERNA")) {
            return "FARMACIA GENERAL";
        }
        if (origen.contains("ENFERMERIA")) {
            return "ENFERMERIA";
        }
        if (origen.contains("SALA")) {
            return "SALA DE OPERACIONES";
        }
        return fallback;
    }

    private String resolverModulo(Long habitacionId) {
        if (habitacionId != null && habitacionId >= CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET) {
            return "Cirugía Menor";
        }
        if (habitacionId != null && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET) {
            return "Emergencia";
        }
        return "Gastos Médicos";
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private BigDecimal resolveCantidad(Map<String, Object> row) {
        BigDecimal cantidad = asBigDecimal(firstValue(row, "cantidad", "cant", "unidades"));
        return cantidad.compareTo(BigDecimal.ZERO) > 0 ? cantidad : BigDecimal.ZERO;
    }

    private Object firstValue(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            if (row.containsKey(key)) {
                return row.get(key);
            }
        }
        return null;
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
        return "";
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

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record ReporteFila(
            LocalDateTime fecha,
            String modulo,
            String paciente,
            String habitacion,
            String tipo,
            String nombre,
            BigDecimal cantidad,
            String usuario
    ) {
    }

    public record ReporteResultado(
            List<ReporteFila> filas,
            LocalDate desde,
            LocalDate hasta,
            Dashboard dashboard
    ) {
    }

    public record Dashboard(
            int registros,
            int pacientes,
            BigDecimal cantidadTotal
    ) {
    }
}
