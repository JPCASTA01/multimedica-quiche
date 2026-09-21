package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class InventarioRequerimientoHistorialTemplateTest {

    @Test
    void accionesSonAdminSoloParaRequerimientosYUsanModalesConCsrf() throws Exception {
        String html = com.medident.medident.TemplateSource.read(Path.of(
                "src/main/resources/templates/medicamentos/interna-historial.html"));

        assertThat(html)
                .contains("class=\"col-actions\">Acciones", "item.requerimiento and esAdmin and !item.protegido")
                .contains("th:if=\"${item.requerimiento}\"")
                .contains("history-action-edit", "history-action-delete")
                .contains("id=\"historyEditModal\"", "id=\"historyDeleteModal\"")
                .contains("/interna/requerimientos/${encodeURIComponent(data.numero)}/editar")
                .contains("/interna/requerimientos/${encodeURIComponent(data.numero)}/eliminar")
                .contains("th:name=\"${_csrf.parameterName}\"")
                .contains("Los artículos volverán a Farmacia General")
                .contains("if (editItems.size === 0)");
    }

    @Test
    void tablaNoImponeScrollHorizontalYSeConvierteEnTarjetas() throws Exception {
        String html = com.medident.medident.TemplateSource.read(Path.of(
                "src/main/resources/templates/medicamentos/interna-historial.html"));

        assertThat(html)
                .contains("table-layout:fixed")
                .contains(".inv-table-wrap{ overflow:visible; }")
                .contains("tr.history-data-row")
                .contains("content:attr(data-label)")
                .doesNotContain("min-width:1020px");
    }
}
