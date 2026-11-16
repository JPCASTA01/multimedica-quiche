package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import com.medident.medident.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InventoryNavigationMvcTest {
    @Mock MedicamentoRepository medicamentos;
    @Mock UsuarioRepository usuarios;
    @Mock ProveedorRepository proveedores;
    @Mock AlertaStockDescartadaRepository alertas;
    @Mock InventarioEnfermeriaItemRepository enfermeria;
    @Mock InventarioSalaOperacionesRepository sala;
    @Mock InsumoRepository insumos;
    @Mock LaboratorioRepository laboratorios;
    @Mock InventarioPadreHijoService padreHijo;
    @Mock InventarioFisicoHijoService fisicos;
    @Mock InventarioRequerimientoService requerimientos;
    @Mock InventarioHistorialService historial;
    @InjectMocks MedicamentoController medicamentosController;
    @InjectMocks InventarioEnfermeriaController enfermeriaController;
    @InjectMocks InventarioSalaOperacionesController salaController;
    @InjectMocks InventarioFisicoHijoController fisicosController;
    @InjectMocks InsumoController insumosController;
    @InjectMocks LaboratorioController laboratoriosController;
    MockMvc mvc;
    Medicamento medicamento;

    @BeforeEach void setup() {
        Clinica clinica = new Clinica();
        ReflectionTestUtils.setField(clinica, "id", 7L);
        Usuario usuario = new Usuario();
        usuario.setUsername("navigation-test");
        usuario.setRol("ADMIN");
        usuario.setClinica(clinica);
        lenient().when(usuarios.findByUsername("navigation-test")).thenReturn(Optional.of(usuario));
        medicamento = new Medicamento();
        ReflectionTestUtils.setField(medicamento, "id", 10L);
        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(TipoFarmacia.INTERNA);
        medicamento.setStockActual(30);
        medicamento.setStockMinimo(0);
        lenient().when(medicamentos.findByIdAndClinica_Id(10L, 7L)).thenReturn(Optional.of(medicamento));
        InventarioEnfermeriaItem item = new InventarioEnfermeriaItem();
        ReflectionTestUtils.setField(item, "id", 10L);
        item.setMedicamento(medicamento);
        item.setParentMedicamentoId(10L);
        item.setStockEnfermeria(30);
        lenient().when(enfermeria.findByIdConMedicamento(10L)).thenReturn(Optional.of(item));
        InventarioSalaOperaciones salaItem = new InventarioSalaOperaciones();
        ReflectionTestUtils.setField(salaItem, "id", 10L);
        salaItem.setParentMedicamentoId(10L);
        salaItem.setStockActual(30);
        lenient().when(sala.findById(10L)).thenReturn(Optional.of(salaItem));
        lenient().when(padreHijo.perteneceAClinica(7L, 10L)).thenReturn(true);
        InventarioFisicoHijoItem fisico = new InventarioFisicoHijoItem();
        ReflectionTestUtils.setField(fisico, "id", 10L);
        fisico.setParentMedicamento(medicamento);
        fisico.setStockActual(30);
        fisico.setStockMinimo(0);
        lenient().when(fisicos.obtener(eq(7L), any(), eq(10L))).thenReturn(fisico);
        Insumo insumo = new Insumo();
        ReflectionTestUtils.setField(insumo, "id", 10L);
        lenient().when(insumos.findByIdAndClinica_Id(10L, 7L)).thenReturn(Optional.of(insumo));
        Laboratorio laboratorio = new Laboratorio();
        ReflectionTestUtils.setField(laboratorio, "id", 10L);
        lenient().when(laboratorios.findByIdAndClinica_Id(10L, 7L)).thenReturn(Optional.of(laboratorio));
        mvc = MockMvcBuilders.standaloneSetup(medicamentosController, enfermeriaController,
                salaController, fisicosController, insumosController, laboratoriosController)
                .setCustomArgumentResolvers(new HandlerMethodArgumentResolver() {
                    public boolean supportsParameter(MethodParameter p) {
                        return p.hasParameterAnnotation(AuthenticationPrincipal.class);
                    }
                    public Object resolveArgument(MethodParameter p, ModelAndViewContainer m,
                                                  NativeWebRequest r, WebDataBinderFactory b) {
                        return User.withUsername("navigation-test").password("unused").roles("ADMIN").build();
                    }
                }).build();
    }

    @ParameterizedTest
    @CsvSource({
        "/medicamentos/10,/medicamentos/interna,buscar,INTERNA",
        "/medicamentos/10,/medicamentos/publico,buscar,PUBLICO",
        "/medicamentos/enfermeria/10/actualizar,/medicamentos/enfermeria,buscar,INTERNA",
        "/inventario/sala-operaciones/actualizar-stock/10,/inventario/sala-operaciones,q,INTERNA",
        "/inventario/uso-paciente-interno/10/actualizar-stock,/inventario/uso-paciente-interno,q,INTERNA",
        "/inventario/carrito-rojo/10/actualizar-stock,/inventario/carrito-rojo,q,INTERNA",
        "/medicamentos/insumos/10,/medicamentos/insumos,q,INTERNA",
        "/inventario/laboratorios/actualizar/10,/inventario/laboratorios,q,INTERNA"
    })
    void savesReturnToFirstMiddleAndLastPageWithTheirFilter(String endpoint, String list, String key, String type) throws Exception {
        medicamento.setTipoFarmacia(TipoFarmacia.valueOf(type));
        for (int page : List.of(1, 2, 3, 9)) {
            for (String query : List.of("", "Ácido & vitamina + 10%")) {
                mvc.perform(post(endpoint).param("returnPage", "" + page).param("returnQuery", query)
                                .param("tipoFarmacia", type).param("stockActual", "31")
                                .param("stockEnfermeria", "31").param("nombre", "Producto QA")
                                .param("titulo", "Insumo QA"))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl(expected(list, key, page, query)));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
        "/medicamentos/actualizar-minimos,/medicamentos/interna,buscar,INTERNA",
        "/medicamentos/actualizar-minimos,/medicamentos/publico,buscar,PUBLICO",
        "/medicamentos/enfermeria/actualizar-minimos,/medicamentos/enfermeria,buscar,INTERNA",
        "/inventario/sala-operaciones/actualizar-minimos,/inventario/sala-operaciones,q,INTERNA",
        "/inventario/uso-paciente-interno/actualizar-minimos,/inventario/uso-paciente-interno,q,INTERNA",
        "/inventario/carrito-rojo/actualizar-minimos,/inventario/carrito-rojo,q,INTERNA",
        "/medicamentos/10/agregar-stock,/medicamentos/interna,buscar,INTERNA",
        "/medicamentos/10/agregar-stock,/medicamentos/publico,buscar,PUBLICO",
        "/medicamentos/enfermeria/10/sumar,/medicamentos/enfermeria,buscar,INTERNA",
        "/inventario/sala-operaciones/agregar-stock/10,/inventario/sala-operaciones,q,INTERNA",
        "/inventario/uso-paciente-interno/10/agregar-stock,/inventario/uso-paciente-interno,q,INTERNA",
        "/inventario/carrito-rojo/10/agregar-stock,/inventario/carrito-rojo,q,INTERNA"
    })
    void stockAndMinimumFormsKeepContext(String endpoint, String list, String key, String type) throws Exception {
        medicamento.setTipoFarmacia(TipoFarmacia.valueOf(type));
        mvc.perform(post(endpoint).param("returnPage", "3").param("returnQuery", "Vitamina")
                        .param("tipoFarmacia", type).param("itemIds", "10").param("minimos", "5")
                        .param("cantidadAgregar", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(expected(list, key, 3, "Vitamina")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void parentConfirmationKeepsContextAndExistingMovementChoice(boolean adjust) throws Exception {
        mvc.perform(post("/inventario/carrito-rojo/10/actualizar-stock")
                        .param("returnPage", "2").param("returnQuery", "Vitamina")
                        .param("stockActual", "31").param("ajustarFarmaciaGeneral", "" + adjust))
                .andExpect(redirectedUrl(expected("/inventario/carrito-rojo", "q", 2, "Vitamina")));
        if (adjust) verify(fisicos).ajustarObjetivo(7L, 10L, TipoInventarioFisicoHijo.CARRITO_ROJO, 31);
        else verify(fisicos).ajustarFisico(7L, TipoInventarioFisicoHijo.CARRITO_ROJO, 10L, 31);
    }

    @Test void stockErrorKeepsContextAndErrorMessage() throws Exception {
        doThrow(new IllegalArgumentException("Stock insuficiente"))
                .when(fisicos).ajustarObjetivo(anyLong(), anyLong(), any(), anyInt());
        mvc.perform(post("/inventario/uso-paciente-interno/10/actualizar-stock")
                        .param("returnPage", "3").param("returnQuery", "Ácido")
                        .param("stockActual", "999").param("ajustarFarmaciaGeneral", "true"))
                .andExpect(redirectedUrl(expected("/inventario/uso-paciente-interno", "q", 3, "Ácido")))
                .andExpect(flash().attribute("error", "No se pudo actualizar la cantidad: Stock insuficiente"));
    }

    @Test void editAndValidationFailureKeepFormContext() throws Exception {
        mvc.perform(get("/inventario/laboratorios/editar/10").param("returnPage", "3").param("returnQuery", "Ácido"))
                .andExpect(view().name("laboratorios/editar"))
                .andExpect(model().attributeExists("inventoryNavigation"));
        doThrow(new IllegalArgumentException("Prueba de validación")).when(laboratorios).save(any());
        var result = mvc.perform(post("/inventario/laboratorios/actualizar/10")
                        .param("nombre", "Laboratorio QA").param("returnPage", "3").param("returnQuery", "Ácido"))
                .andExpect(view().name("laboratorios/editar"))
                .andExpect(model().attributeExists("error")).andReturn();
        var navigation = (InventoryNavigation) result.getModelAndView().getModel().get("inventoryNavigation");
        assertThat(navigation.getReturnPage()).isEqualTo(3);
        assertThat(navigation.getReturnQuery()).isEqualTo("Ácido");
    }

    @ParameterizedTest @ValueSource(ints = {0, 21})
    void vanishedPageLoadsLastAvailablePage(int total) throws Exception {
        when(insumos.buscar(eq(7L), eq("Ácido"), any(Pageable.class))).thenAnswer(inv -> {
            Pageable p = inv.getArgument(2);
            return new PageImpl<Insumo>(p.getPageNumber() == 1 && total > 0 ? List.of(new Insumo()) : List.of(), p, total);
        });
        mvc.perform(get("/medicamentos/insumos").param("page", "9").param("q", "Ácido"))
                .andExpect(model().attribute("currentPage", total == 0 ? 1 : 2))
                .andExpect(model().attribute("q", "Ácido"));
        verify(insumos).buscar(eq(7L), eq("Ácido"), argThat(p -> p.getPageNumber() == (total == 0 ? 0 : 1)));
    }

    @Test void navigationIsIndependentBetweenRequestsAndOptionalForOldClients() throws Exception {
        for (int page : List.of(2, 7, 2)) {
            mvc.perform(post("/medicamentos/insumos/10").param("returnPage", "" + page))
                    .andExpect(redirectedUrl(expected("/medicamentos/insumos", "q", page, "")));
        }
        mvc.perform(post("/medicamentos/insumos/10")).andExpect(redirectedUrl("/medicamentos/insumos"));
        mvc.perform(post("/medicamentos/insumos/10").param("returnPage", "-10"))
                .andExpect(redirectedUrl(expected("/medicamentos/insumos", "q", 1, "")));
    }

    private String expected(String path, String key, int page, String query) {
        return path + "?page=" + page + "&size=20" + (query.isEmpty() ? "" : "&" + key + "="
                + URLEncoder.encode(query, StandardCharsets.UTF_8));
    }

    @Test void envioIndividualConfirmaResultadoYConservaFiltro() throws Exception {
        mvc.perform(post("/medicamentos/10/enviar-inventario").param("cantidadEnviar", "1")
                        .param("destino", "SALA_OPERACIONES").param("personaRecibe", "Encargada")
                        .param("returnPage", "3").param("returnQuery", "punta"))
                .andExpect(redirectedUrl(expected("/medicamentos/interna", "buscar", 3, "punta")))
                .andExpect(flash().attribute("mostrarResultadoEnvio", true))
                .andExpect(flash().attribute("msgOk", "Envio realizado correctamente."));
        verify(padreHijo).enviarDesdeInterna(eq(7L), eq(10L), eq(1), eq(HistorialEnvioInventarioDestino.SALA_OPERACIONES), eq("Encargada"), any());
    }

    @Test void envioIndividualFallidoMuestraResultadoSinExito() throws Exception {
        doThrow(new IllegalArgumentException("Stock insuficiente"))
                .when(padreHijo).enviarDesdeInterna(anyLong(), anyLong(), anyInt(), any(), anyString(), any());
        mvc.perform(post("/medicamentos/10/enviar-inventario").param("cantidadEnviar", "1")
                        .param("destino", "SALA_OPERACIONES").param("personaRecibe", "Encargada"))
                .andExpect(flash().attribute("mostrarResultadoEnvio", true))
                .andExpect(flash().attribute("msgError", "Stock insuficiente"))
                .andExpect(flash().attributeCount(2));
    }
}
