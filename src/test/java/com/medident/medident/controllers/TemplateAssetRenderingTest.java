package com.medident.medident.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.config.PublicAssetCacheHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.expression.ThymeleafEvaluationContext;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateAssetRenderingTest {
    @Test void surgeryNotesRenderWithTheirStylesAndUrls() throws Exception {
        try (var fixture = new Fixture()) {
            var cirugia = new com.medident.medident.model.CalProcedimiento();
            org.springframework.test.util.ReflectionTestUtils.setField(cirugia, "id", 42L);
            fixture.context.setVariable("cirugia", cirugia);
            fixture.context.setVariable("activeKey", "cirugias");
            for (String list : List.of("entriesPro", "entriesHal", "entriesCie", "entriesCom", "entriesEvo", "docs"))
                fixture.context.setVariable(list, List.of());
            for (boolean admin : List.of(false, true)) {
                fixture.context.setVariable("esAdmin", admin);
                String html = fixture.engine.process("cirugias/ver", fixture.context);
                assertThat(html).contains("</html>", "href=\"/cirugias/42/pdf\"", "action=\"/cirugias/42/docs/upload\"");
                assertThat(html.substring(0, html.indexOf("</head>")))
                        .contains("/css/pages/cirugias/ver.css?v=" + PublicAssetCacheHeaders.VERSION);
            }
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"notas-cuenta", "notas-evolucion-cuenta"})
    void accountNotesRenderWithTheirStylesAndAccountUrls(String page) throws Exception {
        try (var fixture = new Fixture()) {
            var cuenta = new com.medident.medident.model.NotaOperatoriaCuenta();
            org.springframework.test.util.ReflectionTestUtils.setField(cuenta, "id", 42L);
            cuenta.setHabitacionId(7L);
            fixture.context.setVariable("cuenta", cuenta);
            fixture.context.setVariable("activeKey", "gastos-medicos");
            for (String list : List.of("entriesPro", "entriesHal", "entriesCie", "entriesCom", "entriesEvo", "docs"))
                fixture.context.setVariable(list, List.of());
            for (boolean admin : List.of(false, true)) {
                fixture.context.setVariable("esAdmin", admin);
                String name = "gastos-medicos/habitaciones/" + page;
                String html = fixture.engine.process(name, fixture.context);
                assertThat(html).contains("</html>", "/gastos-medicos/habitaciones/notas-cuenta/42/pdf",
                        "/js/pages/" + name + "-1.js?v=" + PublicAssetCacheHeaders.VERSION);
                assertThat(html.substring(0, html.indexOf("</head>")))
                        .contains("/css/pages/" + name + ".css?v=" + PublicAssetCacheHeaders.VERSION);
            }
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"citas/consultas", "cirugias/index"})
    void topbarClinicalPagesRenderWithTheirStyles(String name) throws Exception {
        try (var fixture = new Fixture()) {
            fixture.context.setVariable("rows", List.of());
            fixture.context.setVariable("consultas", List.of());
            fixture.context.setVariable("currentPage", 1);
            fixture.context.setVariable("totalPages", 1);
            fixture.context.setVariable("pageSize", 25);
            fixture.context.setVariable("total", 0);
            for (boolean admin : List.of(false, true)) {
                fixture.context.setVariable("esAdmin", admin);
                String html = fixture.engine.process(name, fixture.context);
                assertThat(html).contains("</html>", "href=\"/citas/consultas\"", "href=\"/cirugias\"");
                assertThat(html.substring(0, html.indexOf("</head>")))
                        .contains("/css/pages/" + name + ".css?v=" + PublicAssetCacheHeaders.VERSION);
            }
        }
    }

    @org.junit.jupiter.api.TestFactory
    List<org.junit.jupiter.api.DynamicTest> accountingAndCertificatePagesRenderCompletely() throws Exception {
        var tests = new ArrayList<org.junit.jupiter.api.DynamicTest>();
        for (String module : List.of("contabilidad", "certificaciones")) {
            try (var paths = Files.list(Path.of("src/main/resources/templates", module))) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".html")).sorted().toList()) {
                    String name = module + "/" + path.getFileName().toString().replace(".html", "");
                    tests.add(org.junit.jupiter.api.DynamicTest.dynamicTest(name, () -> {
                        try (var fixture = new Fixture()) {
                            var dashboard = new HashMap<String, Object>();
                            for (String key : List.of("totalGasto", "totalIngresado", "ticketPromedio", "registros",
                                    "proveedoresUnicos", "pagosEfectivo", "pagosTarjeta", "pagosTransferencia",
                                    "cantidadTotal", "pacientes", "pacientesUnicos", "cirugias", "cirugiasMenores",
                                    "consultas", "emergencias", "hospitalizaciones")) dashboard.put(key, 0);
                            for (String key : List.of("rubros", "gastosPorDia", "ingresosPorDia")) dashboard.put(key, List.of());
                            dashboard.put("tituloPeriodo", "Septiembre 2026");
                            fixture.context.setVariable("dashboard", dashboard);
                            fixture.context.setVariable("totalPages", 1);
                            fixture.context.setVariable("currentPage", 1);
                            fixture.context.setVariable("pageSize", 25);
                            fixture.context.setVariable("totalFiltrado", 0);
                            fixture.context.setVariable("total", 0);
                            fixture.context.setVariable("esAdmin", true);
                            String html = fixture.engine.process(name, fixture.context);
                            assertThat(html).contains("<h1", "</html>");
                            assertThat(html.substring(0, html.indexOf("</head>")))
                                    .contains("/css/pages/" + name + ".css?v=" + PublicAssetCacheHeaders.VERSION);
                            if (Boolean.getBoolean("renderModuleFixtures")) {
                                Path output = Path.of("target/module-touch-qa", name + ".html");
                                Files.createDirectories(output.getParent());
                                Files.writeString(output, html);
                            }
                        }
                    }));
                }
            }
        }
        return tests;
    }

    @Test void moduleEntryPagesRenderWithTheirStylesInHead() throws Exception {
        try (var fixture = new Fixture()) {
            for (boolean admin : List.of(false, true)) {
                fixture.context.setVariable("esAdmin", admin);
                for (String name : List.of("contabilidad/index", "certificaciones/lista")) {
                    String html = fixture.engine.process(name, fixture.context);
                    assertThat(html).as(name).contains("<h1>", "</html>");
                    assertThat(html.substring(0, html.indexOf("</head>")))
                            .contains("/css/pages/" + name + ".css?v=" + PublicAssetCacheHeaders.VERSION);
                }
            }
        }
    }

    @Test void everyPageStylesFragmentRendersWithExistingVersionedResources() throws Exception {
        try (var fixture = new Fixture()) {
            Path root = Path.of("src/main/resources/templates");
            try (var paths = Files.walk(root)) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".html")).toList()) {
                    String source = Files.readString(path);
                    if (!source.contains("th:fragment=\"pageStyles\"")) continue;
                    String name = root.relativize(path).toString().replace('\\', '/').replace(".html", "");
                    String html = fixture.engine.process(name, Set.of("pageStyles"), fixture.context);
                    assertThat(html).as(name).doesNotContain("<style", "<script", "${");
                    var resources = Pattern.compile("href=\"([^\"]+)\"").matcher(html);
                    while (resources.find()) {
                        String url = resources.group(1);
                        assertThat(url).matches(".*\\?v=" + Pattern.quote(PublicAssetCacheHeaders.VERSION) + "(?:&(?:amp;)?rev=\\d{8})?");
                        assertThat(getClass().getResource("/static" + url.split("\\?")[0])).as(url).isNotNull();
                    }
                }
            }
        }
    }

    @Test void pageDataRemainsPrivateAndEscapedInsteadOfBecomingExecutableJavascript() throws Exception {
        try (var fixture = new Fixture()) {
            String hostile = "</script><script>alert('test')</script>\"&\n";
            fixture.context.setVariable("basePath", hostile);
            String html = fixture.engine.process("inventario-fisico-hijo/lista",
                    Set.of("#md-config-inventario-fisico-hijo-lista-1"), fixture.context);
            String json = html.substring(html.indexOf('>') + 1, html.lastIndexOf("</script>"));
            assertThat(json).doesNotContain("</script>");
            assertThat(new ObjectMapper().readTree(json).get("v0").asText()).isEqualTo(hostile);
        }
    }

    static class Fixture implements AutoCloseable {
        final StaticWebApplicationContext app = new StaticWebApplicationContext();
        final SpringTemplateEngine engine = new SpringTemplateEngine();
        final WebContext context;
        Fixture() {
            var servlet = new MockServletContext(); app.setServletContext(servlet);
            app.getBeanFactory().registerSingleton("publicAssets", new PublicAssetCacheHeaders()); app.refresh();
            var resolver = new SpringResourceTemplateResolver(); resolver.setApplicationContext(app);
            resolver.setPrefix("classpath:/templates/"); resolver.setSuffix(".html"); resolver.setCharacterEncoding("UTF-8");
            engine.setTemplateResolver(resolver);
            var exchange = JakartaServletWebApplication.buildApplication(servlet)
                    .buildExchange(new MockHttpServletRequest(servlet), new MockHttpServletResponse());
            context = new WebContext(exchange, Locale.forLanguageTag("es-GT"));
            context.setVariable(ThymeleafEvaluationContext.THYMELEAF_EVALUATION_CONTEXT_CONTEXT_VARIABLE_NAME,
                    new ThymeleafEvaluationContext(app, null));
            context.setVariable("_csrf", new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "qa-token"));
            context.setVariable("esAdmin", false); context.setVariable("modulosPermitidos", Set.of());
        }
        public void close() { app.close(); }
    }
}
