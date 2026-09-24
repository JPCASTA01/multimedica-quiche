package com.medident.medident.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Shared column values for the screen, exact selections and both exports. */
public final class ReporteInsumosFiltros {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private ReporteInsumosFiltros() {}

    public static List<String> valores(ContabilidadReporteInsumosFarmaciaService.ReporteFila fila) {
        var cantidad = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));
        return List.of(fila.fecha() == null ? "" : FECHA.format(fila.fecha()),
                texto(fila.paciente()), texto(fila.habitacion()), texto(fila.usuario()),
                texto(fila.tipo()), texto(fila.nombre()), cantidad.format(fila.cantidad()));
    }

    public static List<List<String>> opciones(List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filas) {
        List<SortedSet<String>> columns = new ArrayList<>();
        for (int i = 0; i < 7; i++) columns.add(new TreeSet<>());
        for (var fila : filas) {
            var values = valores(fila);
            for (int i = 0; i < 7; i++) columns.get(i).add(values.get(i));
        }
        return columns.stream().map(column -> List.copyOf(column)).toList();
    }

    public static List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> aplicar(
            List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filas, String... filtros) {
        if (filas == null) return List.of();
        List<java.util.function.Predicate<String>> predicates = new ArrayList<>();
        for (String raw : filtros) {
            if (raw == null || raw.isBlank()) { predicates.add(value -> true); continue; }
            if (raw.startsWith("[")) {
                try {
                    Set<String> selected = new HashSet<>(JSON.readValue(raw, new TypeReference<List<String>>() {}));
                    predicates.add(selected::contains);
                } catch (Exception ex) {
                    // An invalid selection must never silently broaden a report.
                    predicates.add(value -> false);
                }
            } else {
                String legacy = normalize(raw);
                predicates.add(value -> normalize(value).contains(legacy));
            }
        }
        return filas.stream().filter(fila -> {
            var values = valores(fila);
            for (int i = 0; i < Math.min(7, predicates.size()); i++)
                if (!predicates.get(i).test(values.get(i))) return false;
            return true;
        }).toList();
    }

    private static String texto(String value) { return value == null ? "" : value; }
    private static String normalize(String value) {
        return java.text.Normalizer.normalize(texto(value), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").trim().toUpperCase(Locale.ROOT);
    }
}
