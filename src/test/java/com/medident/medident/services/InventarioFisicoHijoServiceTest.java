package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.repositories.InventarioFisicoHijoItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioFisicoHijoServiceTest {

    private final InventarioFisicoHijoItemRepository itemRepository = mock(InventarioFisicoHijoItemRepository.class);
    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final InventarioFisicoHijoService service = new InventarioFisicoHijoService(
            itemRepository, medicamentoRepository, usuarioRepository);

    private Medicamento padre;
    private InventarioFisicoHijoItem hijo;

    @BeforeEach
    void setUp() {
        Clinica clinica = new Clinica();
        setId(clinica, 7L);

        padre = new Medicamento();
        setId(padre, 20L);
        padre.setClinica(clinica);
        padre.setTipoFarmacia(TipoFarmacia.INTERNA);
        padre.setStockActual(12);
        padre.setStockMinimo(3);

        hijo = new InventarioFisicoHijoItem();
        setId(hijo, 100L);
        hijo.setClinica(clinica);
        hijo.setParentMedicamento(padre);
        hijo.setTipo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO);
        hijo.setStockActual(0);
        hijo.setStockMinimo(3);
        hijo.setAlertasActivas(false);

        when(medicamentoRepository.findByIdAndClinica_Id(20L, 7L)).thenReturn(Optional.of(padre));
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(20L, 7L)).thenReturn(Optional.of(padre));
        when(medicamentoRepository.save(any(Medicamento.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(itemRepository.save(any(InventarioFisicoHijoItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void transferenciaActivaAlertasYConservaElTotalDeStock() {
        when(itemRepository.findForUpdateByParent(
                20L, 7L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)).thenReturn(Optional.of(hijo));

        service.moverDesdeFarmaciaGeneral(7L, 20L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, 5);

        assertThat(padre.getStockActual()).isEqualTo(7);
        assertThat(hijo.getStockActual()).isEqualTo(5);
        assertThat(hijo.isAlertasActivas()).isTrue();
    }

    @Test
    void rechazaTransferenciaCuandoFarmaciaGeneralNoTieneStock() {
        assertThatThrownBy(() -> service.moverDesdeFarmaciaGeneral(
                7L, 20L, TipoInventarioFisicoHijo.CARRITO_ROJO, 13))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Stock insuficiente");

        verify(itemRepository, never()).save(any());
    }

    @Test
    void sincronizacionEsIdempotenteCuandoAmbosHijosYaExisten() {
        InventarioFisicoHijoItem carrito = new InventarioFisicoHijoItem();
        carrito.setTipo(TipoInventarioFisicoHijo.CARRITO_ROJO);
        when(itemRepository.findForUpdateByParent(20L, 7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)).thenReturn(Optional.of(hijo));
        when(itemRepository.findForUpdateByParent(20L, 7L,
                TipoInventarioFisicoHijo.CARRITO_ROJO)).thenReturn(Optional.of(carrito));

        service.sincronizarPadre(7L, 20L);

        verify(itemRepository, never()).save(any());
    }

    @Test
    void importacionAgregarAplicaDeltaSobreElStockBloqueadoActual() {
        hijo.setStockActual(4);
        when(itemRepository.findForUpdateByParent(
                20L, 7L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)).thenReturn(Optional.of(hijo));

        service.aplicarImportacion(
                7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                Map.of(20L, 5),
                false
        );

        assertThat(hijo.getStockActual()).isEqualTo(9);
        assertThat(padre.getStockActual()).isEqualTo(7);
    }

    @Test
    void importacionSustituirUsaObjetivoAbsolutoDentroDeLaTransaccion() {
        hijo.setStockActual(4);
        when(itemRepository.findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
                7L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)).thenReturn(java.util.List.of(hijo));
        when(itemRepository.findForUpdateByParent(
                20L, 7L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)).thenReturn(Optional.of(hijo));

        service.aplicarImportacion(
                7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                Map.of(20L, 2),
                true
        );

        assertThat(hijo.getStockActual()).isEqualTo(2);
        assertThat(padre.getStockActual()).isEqualTo(14);
    }

    @Test
    void listadoPaginadoConservaTotalYDelegaLimiteAlRepositorio() {
        Pageable pageable = PageRequest.of(1, 20);
        Page<InventarioFisicoHijoItem> pagina = new PageImpl<>(List.of(hijo), pageable, 41);
        when(itemRepository.findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
                7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                pageable
        )).thenReturn(pagina);

        Page<InventarioFisicoHijoItem> resultado = service.listar(
                7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                null,
                pageable
        );

        assertThat(resultado.getContent()).containsExactly(hijo);
        assertThat(resultado.getTotalElements()).isEqualTo(41);
        assertThat(resultado.getTotalPages()).isEqualTo(3);
        verify(itemRepository).findByClinica_IdAndTipoOrderByParentMedicamento_NombreAsc(
                7L,
                TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                pageable
        );
    }

    private void setId(Object target, Long id) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
