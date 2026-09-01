package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyBackForwardCacheTemplateTest {

    private static final List<String> TEMPLATES = List.of(
            "/templates/gastos-medicos/habitaciones/detalle.html",
            "/templates/emergencia/habitacion.html",
            "/templates/cirugia-menor/habitacion.html"
    );

    @Test
    void paginaRestauradaRenuevaIdempotenciaAntesDelSiguienteEnvio() throws IOException {
        for (String template : TEMPLATES) {
            String html = readResource(template);
            String guardBlock = from(
                    html,
                    "const idempotentForms = document.querySelectorAll("
            );

            assertTrue(guardBlock.contains("idempotentForms.forEach((form) => {"), template);
            assertTrue(guardBlock.contains("if (!event.persisted) return;"), template);
            assertTrue(guardBlock.contains(
                    "const idempotencyInput = form.querySelector('.js-idempotency-key');"
            ), template);
            assertTrue(guardBlock.contains("idempotencyInput.value = '';"), template);
        }
    }

    private String readResource(String path) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("No se encontró el recurso " + path);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String from(String value, String start) {
        int startIndex = value.indexOf(start);
        assertTrue(startIndex >= 0, "No se encontró el inicio: " + start);
        return value.substring(startIndex);
    }
}
