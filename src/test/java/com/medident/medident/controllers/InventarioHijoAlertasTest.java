package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InventarioPadreHijoService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventarioHijoAlertasTest {

    @Test
    void accionMasivaExponeOrigenEstableParaFiltrarTopbar() {
        GlobalUserModelAdvice.AlertaStockBulkActionVm accion =
                new GlobalUserModelAdvice.AlertaStockBulkActionVm(
                        AlertaStockDescartada.InventarioOrigen.ENFERMERIA,
                        "Enfermeria",
                        "/inventario/enfermeria/alertas/descartar-todas",
                        4
                );

        assertThat(accion.getInventarioOrigen())
                .isEqualTo(AlertaStockDescartada.InventarioOrigen.ENFERMERIA);
        assertThat(accion.getLabel()).isEqualTo("Enfermeria");
        assertThat(accion.getTotal()).isEqualTo(4);
    }

    @Test
    void topbarRenderizaSelectorCompactoYOcultaItemsInicialmente() throws Exception {
        String topbar = com.medident.medident.TemplateSource.read(Path.of("src/main/resources/templates/layout/topbar.html")) + Files.readString(Path.of("src/main/resources/static/js/app.js"));

        assertThat(topbar)
                .contains("js-stock-alert-filter")
                .contains("stock-alert-active-actions")
                .contains("stock-alert-trash")
                .contains("id=\"stockAlertsList\"")
                .contains("setActiveStockOrigin")
                .contains("resetStockSelection")
                .contains("Ir al stock")
                .doesNotContain("class=\"btn btn-sm btn-danger-soft\">Descartar</button>");
    }

    @Test
    void enfermeriaMuestraFlashErrorCuandoUsoInternoNoTieneStock() {
        InventarioEnfermeriaItemRepository itemRepository = mock(InventarioEnfermeriaItemRepository.class);
        MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        AlertaStockDescartadaRepository alertaRepository = mock(AlertaStockDescartadaRepository.class);
        InventarioPadreHijoService padreHijoService = mock(InventarioPadreHijoService.class);

        InventarioEnfermeriaController controller = new InventarioEnfermeriaController(
                itemRepository,
                medicamentoRepository,
                usuarioRepository,
                proveedorRepository,
                alertaRepository,
                padreHijoService
        );

        Clinica clinica = new Clinica();
        ReflectionTestUtils.setField(clinica, "id", 7L);

        Usuario usuario = new Usuario();
        usuario.setUsername("demo");
        usuario.setClinica(clinica);

        Medicamento medicamento = new Medicamento();
        medicamento.setClinica(clinica);

        InventarioEnfermeriaItem item = new InventarioEnfermeriaItem();
        ReflectionTestUtils.setField(item, "id", 10L);
        item.setMedicamento(medicamento);
        item.setParentMedicamentoId(22L);

        when(usuarioRepository.findByUsername("demo")).thenReturn(Optional.of(usuario));
        when(itemRepository.findByIdConMedicamento(10L)).thenReturn(Optional.of(item));
        org.mockito.Mockito.doThrow(new IllegalArgumentException("Stock insuficiente en Uso Interno. Disponible: 0"))
                .when(padreHijoService)
                .moverHaciaEnfermeria(eq(7L), eq(22L), eq(3));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        UserDetails userDetails = User.withUsername("demo").password("x").authorities("INV_ENFERMERIA").build();

        String view = controller.sumarStock(new InventoryNavigation(), 10L, 3, ra, userDetails);

        assertThat(view).isEqualTo("redirect:/medicamentos/enfermeria");
        assertThat(ra.getFlashAttributes().get("msgError"))
                .isEqualTo("No se pudo actualizar el stock: Stock insuficiente en Uso Interno. Disponible: 0");
    }

    @Test
    void templatesDeInventariosHijosIncluyenModalDeErrorCentrado() throws Exception {
        String enfermeria = com.medident.medident.TemplateSource.read(Path.of("src/main/resources/templates/medicamentos/enfermeria.html"));
        String sala = com.medident.medident.TemplateSource.read(Path.of("src/main/resources/templates/inventario-sala-operaciones/interna.html"));

        assertThat(enfermeria)
                .contains("inventoryErrorModal")
                .contains("th:classappend=\"${msgError != null} ? ' open' : ''\"");
        assertThat(sala)
                .contains("inventoryErrorModalSO")
                .contains("th:classappend=\"${error != null} ? ' open' : ''\"");
    }
}
