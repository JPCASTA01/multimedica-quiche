package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class HabitacionesDuplicadoModalTemplateTest {

    private static final String[] TEMPLATES = {
            "templates/gastos-medicos/habitaciones/detalle.html",
            "templates/emergencia/habitacion.html",
            "templates/cirugia-menor/habitacion.html"
    };

    @Test
    void modalUsaEtiquetaDinamicaYConservaFallbackParaInsumos() throws IOException {
        for (String template : TEMPLATES) {
            String content;
            try (var input = getClass().getClassLoader().getResourceAsStream(template)) {
                assertThat(input).as(template).isNotNull();
                content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }

            assertThat(content)
                    .as(template)
                    .contains("duplicateItemConfirmLabel != null ? duplicateItemConfirmLabel : 'Sí, sumar cantidad'")
                    .contains(">Sí, sumar cantidad</button>");
        }
    }
}
