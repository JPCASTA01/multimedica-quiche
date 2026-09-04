package com.medident.medident.controllers;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NavegacionPermisosTemplateTest {

    @Test
    void sidebarMuestraInicioYFiltraCadaModuloPorSuPermisoAsignado() throws Exception {
        String sidebar = read("src/main/resources/templates/layout/sidebar.html");

        assertThat(sidebar).contains("th:href=\"@{/inicio}\"");

        Map<String, String> permisosPorRuta = Map.ofEntries(
                Map.entry("/citas", "CITAS"),
                Map.entry("/emergencia", "EMERGENCIA_247"),
                Map.entry("/gastos-medicos/habitaciones", "GASTOS_MEDICOS"),
                Map.entry("/farmacia/atencion", "FARMACIA"),
                Map.entry("/medicamentos", "INVENTARIO_GENERAL"),
                Map.entry("/historial-financiero", "HISTORIAL_FINANCIERO"),
                Map.entry("/contabilidad", "CONTABILIDAD"),
                Map.entry("/certificaciones", "CERTIFICACIONES"),
                Map.entry("/general", "GENERAL")
        );

        permisosPorRuta.forEach((ruta, permiso) -> assertThat(sidebar)
                .as("Visibilidad de %s", ruta)
                .contains("th:if=\"${esAdmin or modulosPermitidos.contains('" + permiso + "')}\"")
                .contains("th:href=\"@{" + ruta + "}\""));

        String topbar = read("src/main/resources/templates/layout/topbar.html");
        assertThat(topbar)
                .as("Pacientes permanece en topbar y respeta su permiso")
                .contains("th:if=\"${esAdmin or modulosPermitidos.contains('PACIENTES')}\"")
                .contains("th:href=\"@{/pacientes}\"");
    }

    @Test
    void selectoresOcultanTarjetasSinPermisoYOfrecenEstadoVacio() throws Exception {
        Map<String, List<String>> permisosPorTemplate = Map.of(
                "src/main/resources/templates/contabilidad/index.html", List.of(
                        "CONT_HONORARIOS_MEDICOS", "CONT_NOMINA", "CONT_REPORTE_MENSUAL",
                        "CONT_REPORTE_GASTOS_INTERNOS", "CONT_REPORTE_INSUMOS_FARMACIA"),
                "src/main/resources/templates/certificaciones/lista.html", List.of(
                        "CERT_BUENA_SALUD", "CERT_VISITA_MEDICA", "RECETAS", "CERT_CONSENTIMIENTOS"),
                "src/main/resources/templates/general/index.html", List.of(
                        "CLINICAS", "PROVEEDORES", "GENERAL_DOCTORES", "GENERAL_PERSONAL",
                        "GENERAL_REGISTRO_ACTIVIDAD", "GENERAL_AUDITORIA", "GENERAL_BACKUP")
        );

        permisosPorTemplate.forEach((template, permisos) -> {
            String html = readUnchecked(template);
            assertThat(html)
                    .as(template)
                    .doesNotContain("Sin acceso")
                    .doesNotContain("th:with=\"enabled=")
                    .contains("No tienes submódulos");

            permisos.forEach(permiso -> assertThat(html)
                    .as("%s debe filtrar %s", template, permiso)
                    .contains("th:if=\"${esAdmin or modulosPermitidos.contains('" + permiso + "')}\""));
        });
    }

    @Test
    void selectorDeInventarioConservaSusOchoFiltrosYEstadoVacio() throws Exception {
        String selector = read("src/main/resources/templates/medicamentos/selector.html");

        assertThat(selector)
                .contains(
                        "th:if=\"${puedeVerInvInterna}\"",
                        "th:if=\"${puedeVerInvEnfermeria}\"",
                        "th:if=\"${puedeVerInvPublica}\"",
                        "th:if=\"${puedeVerInvSala}\"",
                        "th:if=\"${puedeVerInvUsoPacienteInterno}\"",
                        "th:if=\"${puedeVerInvCarritoRojo}\"",
                        "th:if=\"${puedeVerInvInsumos}\"",
                        "th:if=\"${puedeVerInvLaboratorios}\"",
                        "th:if=\"${sinSubmodulosInventario}\"");
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }

    private static String readUnchecked(String path) {
        try {
            return read(path);
        } catch (Exception ex) {
            throw new AssertionError("No se pudo leer " + path, ex);
        }
    }
}
