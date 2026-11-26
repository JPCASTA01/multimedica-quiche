package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada.InventarioOrigen;
import com.medident.medident.model.Medicamento;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class StockAlertasFragmentTest {
    @Test
    void elPanelEscapaElContenidoYConservaElFormularioCsrfSoloParaAdministradores() {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        var servlet = new MockServletContext();
        var request = new MockHttpServletRequest(servlet);
        var exchange = JakartaServletWebApplication.buildApplication(servlet)
                .buildExchange(request, new MockHttpServletResponse());
        var medicamento = new Medicamento();
        org.springframework.test.util.ReflectionTestUtils.setField(medicamento, "id", 1L);
        medicamento.setTipoFarmacia(com.medident.medident.model.TipoFarmacia.INTERNA);
        medicamento.setNombre("<script>prueba</script>");
        var item = GlobalUserModelAdvice.AlertaStockItemVm.fromMedicamento(medicamento, "Farmacia",
                InventarioOrigen.FARMACIA_INTERNA);
        for (boolean admin : List.of(true, false)) {
            var context = new WebContext(exchange);
            context.setVariable("esAdmin", admin);
            context.setVariable("_csrf", new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "token-prueba"));
            context.setVariable("alertasStockCount", 1);
            context.setVariable("alertasStock", List.of(item));
            context.setVariable("alertasStockAccionesMasivas", List.of(
                    new GlobalUserModelAdvice.AlertaStockBulkActionVm(InventarioOrigen.FARMACIA_INTERNA,
                            "Farmacia", "/medicamentos/alertas/FARMACIA_INTERNA/descartar-todas", 1)));
            String html = engine.process("layout/stock-alertas", Set.of("panel"), context);
            assertThat(html).contains("data-count=\"1\"", "&lt;script&gt;prueba&lt;/script&gt;");
            assertThat(html.contains("js-alert-dismiss-form")).isEqualTo(admin);
            if (admin) assertThat(html).contains("token-prueba");
        }
    }
}
