package com.medident.medident.controllers;

import com.medident.medident.model.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryNavigationRenderingTest {
    @ParameterizedTest
    @CsvSource({
        "medicamentos/interna,INTERNA",
        "medicamentos/publico,PUBLICO",
        "medicamentos/enfermeria,ENFERMERIA",
        "inventario-sala-operaciones/interna,INTERNA",
        "inventario-fisico-hijo/lista,USO_PACIENTE_INTERNO",
        "inventario-fisico-hijo/lista,CARRITO_ROJO",
        "medicamentos/insumos,INTERNA",
        "laboratorios/interna,INTERNA",
        "medicamentos/editar,INTERNA",
        "medicamentos/editar,PUBLICO",
        "medicamentos/insumos-form,INTERNA",
        "laboratorios/editar,INTERNA"
    })
    void rendersNavigationWithActualTemplates(String template, String type) throws Exception {
        try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
            var context = fixture.context;
            TipoFarmacia farmacia = type.equals("PUBLICO") ? TipoFarmacia.PUBLICO : TipoFarmacia.INTERNA;
            Medicamento medicamento = new Medicamento();
            ReflectionTestUtils.setField(medicamento, "id", 10L);
            medicamento.setNombre("Producto QA");
            medicamento.setTipoFarmacia(farmacia);
            medicamento.setStockActual(30);
            medicamento.setStockMinimo(5);
            Insumo insumo = new Insumo();
            ReflectionTestUtils.setField(insumo, "id", 10L);
            insumo.setTitulo("Insumo QA");
            Laboratorio laboratorio = new Laboratorio();
            ReflectionTestUtils.setField(laboratorio, "id", 10L);
            laboratorio.setNombre("Laboratorio QA");
            InventarioFisicoHijoItem hijo = new InventarioFisicoHijoItem();
            ReflectionTestUtils.setField(hijo, "id", 10L);
            hijo.setParentMedicamento(medicamento);
            hijo.setStockActual(30);
            hijo.setStockMinimo(5);
            InventarioEnfermeriaItem enfermeria = new InventarioEnfermeriaItem();
            ReflectionTestUtils.setField(enfermeria, "id", 10L);
            enfermeria.setMedicamento(medicamento);
            enfermeria.setStockEnfermeria(30);
            InventarioSalaOperaciones sala = new InventarioSalaOperaciones();
            ReflectionTestUtils.setField(sala, "id", 10L);
            sala.setNombre("Producto QA");
            sala.setStockActual(30);
            sala.setStockMinimo(5);
            var navigation = new InventoryNavigation();
            navigation.setReturnPage(3);
            navigation.setReturnQuery("Ácido & vitamina +");
            context.setVariable("inventoryNavigation", navigation);
            context.setVariable("currentPage", 3);
            context.setVariable("pageSize", 20);
            context.setVariable("totalPages", 9);
            context.setVariable("totalItems", 180);
            context.setVariable("pageQuerySuffix", "&q=%C3%81cido");
            context.setVariable("buscar", navigation.getReturnQuery());
            context.setVariable("q", navigation.getReturnQuery());
            context.setVariable("titulo", "Inventario QA");
            context.setVariable("tituloFarmacia", "Inventario QA");
            context.setVariable("tipoFarmacia", farmacia);
            context.setVariable("tipoFarmaciaSlug", type.equals("PUBLICO") ? "publico" : "interna");
            context.setVariable("rutaListado", "/medicamentos/" + (type.equals("PUBLICO") ? "publico" : "interna"));
            context.setVariable("rutaPdf", "/medicamentos/interna/pdf");
            context.setVariable("rutaHistorial", "/medicamentos/interna/historial");
            context.setVariable("rutaVolver", navigation.url("/medicamentos/interna", "buscar"));
            var tipo = type.equals("CARRITO_ROJO") ? TipoInventarioFisicoHijo.CARRITO_ROJO : TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO;
            context.setVariable("tipo", tipo);
            context.setVariable("basePath", "/inventario/" + tipo.getSlug());
            context.setVariable("medicamento", medicamento);
            context.setVariable("medicamentos", List.of(medicamento));
            context.setVariable("proveedores", List.of());
            context.setVariable("duplicados", List.of());
            context.setVariable("hasNoImportados", false);
            context.setVariable("noImportadosCount", 0);
            context.setVariable("insumo", insumo);
            context.setVariable("insumos", List.of(insumo));
            context.setVariable("modo", "editar");
            context.setVariable("item", laboratorio);
            context.setVariable("items", template.startsWith("inventario-fisico") ? List.of(hijo)
                    : template.startsWith("inventario-sala") ? List.of(sala)
                    : template.equals("medicamentos/enfermeria") ? List.of(enfermeria) : List.of(laboratorio));
            var request = new org.springframework.mock.web.MockHttpServletRequest(fixture.app.getServletContext());
            request.setAttribute(org.springframework.web.servlet.DispatcherServlet.WEB_APPLICATION_CONTEXT_ATTRIBUTE, fixture.app);
            var springContext = new org.springframework.web.servlet.support.RequestContext(request,
                    new org.springframework.mock.web.MockHttpServletResponse(), fixture.app.getServletContext(),
                    java.util.Map.of("item", laboratorio));
            context.setVariable("thymeleafRequestContext",
                    new org.thymeleaf.spring6.context.webmvc.SpringWebMvcThymeleafRequestContext(springContext, request));
            String html = fixture.engine.process(template, context);
            assertThat(html).contains("</html>").doesNotContain("th:replace=");
            if (template.equals("medicamentos/interna") && type.equals("INTERNA")) {
                for (boolean failed : List.of(false, true)) {
                    context.setVariable("mostrarResultadoEnvio", true);
                    context.setVariable("msgOk", failed ? null : "Envio realizado correctamente.");
                    context.setVariable("msgError", failed ? "Stock insuficiente" : null);
                    String result = fixture.engine.process(template, context);
                    assertThat(result).contains("id=\"sendResultInterna\"", "is-centered open",
                            failed ? "Envío no realizado" : "Envío realizado",
                            failed ? "No se modificaron las existencias" : "Se descontó la cantidad");
                    java.nio.file.Files.writeString(java.nio.file.Path.of("target", "envio-resultado-" + (failed ? "error" : "ok") + ".html"), result);
                }
            }
            if (template.equals("medicamentos/insumos") || template.equals("laboratorios/interna")) {
                assertThat(html).contains("returnPage=3", "returnQuery=");
            } else {
                assertThat(html).contains("name=\"returnPage\" value=\"3\"", "name=\"returnQuery\" value=\"Ácido &amp; vitamina +\"");
            }
            if (template.equals("laboratorios/editar") || template.equals("medicamentos/insumos-form")) {
                assertThat(html).contains("page=3", "q=");
            }
            if (Boolean.getBoolean("renderInventoryFixtures")) {
                for (int page : List.of(1, 2, 3, 7)) {
                    context.setVariable("currentPage", page);
                    navigation.setReturnPage(page);
                    Path output = Path.of("target/inventory-navigation-fixtures",
                            template.replace('/', '-') + "-" + type + "-" + page + ".html");
                    Files.createDirectories(output.getParent());
                    Files.writeString(output, fixture.engine.process(template, context));
                }
            }
        }
    }
}
