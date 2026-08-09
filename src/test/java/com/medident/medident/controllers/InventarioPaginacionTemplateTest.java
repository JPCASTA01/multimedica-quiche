package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InventarioPaginacionTemplateTest {

    @Test
    void todosLosInventariosUsanMiniPagerYConservanTamanoEnBusqueda() throws Exception {
        List<Path> templates = List.of(
                Path.of("src/main/resources/templates/medicamentos/interna.html"),
                Path.of("src/main/resources/templates/medicamentos/publico.html"),
                Path.of("src/main/resources/templates/medicamentos/enfermeria.html"),
                Path.of("src/main/resources/templates/medicamentos/insumos.html"),
                Path.of("src/main/resources/templates/inventario-sala-operaciones/interna.html"),
                Path.of("src/main/resources/templates/inventario-fisico-hijo/lista.html"),
                Path.of("src/main/resources/templates/laboratorios/interna.html")
        );

        for (Path template : templates) {
            String html = Files.readString(template);
            assertThat(html)
                    .as(template.toString())
                    .contains("layout/ui :: miniPager")
                    .contains("name=\"size\"")
                    .contains("${pageSize}")
                    .contains("${totalPages}")
                    .contains("${pageQuerySuffix}");
        }
    }
}
