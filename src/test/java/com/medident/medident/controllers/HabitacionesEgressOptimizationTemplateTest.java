package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class HabitacionesEgressOptimizationTemplateTest {

    private static final String[] TEMPLATES = {
            "templates/gastos-medicos/habitaciones/detalle.html",
            "templates/emergencia/habitacion.html",
            "templates/cirugia-menor/habitacion.html"
    };

    @Test
    void limitaConsultasEvitaInicializacionesDuplicadasYCancelaBusquedasObsoletas() throws IOException {
        for (String template : TEMPLATES) {
            String content;
            try (var input = getClass().getClassLoader().getResourceAsStream(template)) {
                assertThat(input).as(template).isNotNull();
                content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }

            assertThat(content).as(template)
                    .contains("/api/insumos?q=' + encodeURIComponent(q || '') + '&limit=15")
                    .contains("/api/laboratorios?q=' + encodeURIComponent(q || '') + '&limit=10")
                    .contains("if (query === insumoLastQuery) return")
                    .contains("if (query === labLastQuery) return")
                    .contains("const searchCache = new Map()")
                    .contains("new AbortController()")
                    .contains("searchCache.has(cacheKey)");
        }
    }
}
