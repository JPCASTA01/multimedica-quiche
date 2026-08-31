package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HonorarioExternoTemplateTest {

    private static final List<String> TEMPLATES = List.of(
            "/templates/gastos-medicos/habitaciones/detalle.html",
            "/templates/emergencia/habitacion.html",
            "/templates/cirugia-menor/habitacion.html"
    );

    @Test
    void confirmacionExternaUsaElEnvioFinalProtegido() throws IOException {
        for (String template : TEMPLATES) {
            String html = readResource(template);
            String confirmationBlock = between(
                    html,
                    "function requestManualSubmitConfirmed()",
                    "function submitHonorarioForm()"
            );

            assertTrue(confirmationBlock.contains("setConfirmarExterno(true);"), template);
            assertTrue(confirmationBlock.contains("submitHonorarioForm();"), template);
            assertFalse(confirmationBlock.contains("form.requestSubmit();"), template);
        }
    }

    @Test
    void honorariosSeBloqueaSoloDespuesDeValidarModal() throws IOException {
        for (String template : TEMPLATES) {
            String html = readResource(template);
            String genericGuard = between(
                    html,
                    "const singleSubmitForms = document.querySelectorAll(",
                    ");"
            );

            assertTrue(html.contains("let honorarioSubmitting = false;"), template);
            assertTrue(html.contains("if (allowHonorarioSubmit)"), template);
            assertTrue(html.contains("lockHonorarioSubmit();"), template);
            assertFalse(genericGuard.contains("#gmHonorarioForm"), template);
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

    private String between(String value, String start, String end) {
        int startIndex = value.indexOf(start);
        assertTrue(startIndex >= 0, "No se encontró el inicio: " + start);
        int endIndex = value.indexOf(end, startIndex + start.length());
        assertTrue(endIndex > startIndex, "No se encontró el cierre: " + end);
        return value.substring(startIndex, endIndex);
    }
}
