package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.HistorialEnvioInventario;
import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.HistorialEnvioInventarioRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioPadreHijoServiceEnvioHistorialTest {

    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository = mock(InventarioEnfermeriaItemRepository.class);
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository = mock(InventarioSalaOperacionesRepository.class);
    private final HistorialEnvioInventarioRepository historialEnvioInventarioRepository = mock(HistorialEnvioInventarioRepository.class);
    private final InventarioFisicoHijoService inventarioFisicoHijoService = mock(InventarioFisicoHijoService.class);

    private InventarioPadreHijoService service;

    @BeforeEach
    void setUp() {
        when(medicamentoRepository.save(any(Medicamento.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(inventarioEnfermeriaItemRepository.save(any(InventarioEnfermeriaItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(inventarioSalaOperacionesRepository.save(any(InventarioSalaOperaciones.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(historialEnvioInventarioRepository.save(any(HistorialEnvioInventario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service = new InventarioPadreHijoService(
                medicamentoRepository,
                inventarioEnfermeriaItemRepository,
                inventarioSalaOperacionesRepository,
                historialEnvioInventarioRepository,
                inventarioFisicoHijoService
        );
    }

    @Test
    void enviaHaciaEnfermeriaYRegistraHistorialConSnapshot() {
        Clinica clinica = clinica(8L);
        Medicamento parent = medicamentoInterna(55L, clinica, "Enoxaparina 40mg", "Ampollas", 10);
        Usuario usuario = usuario("inventarios", clinica);

        when(medicamentoRepository.findByIdAndClinica_Id(55L, 8L)).thenReturn(Optional.of(parent));
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(55L, 8L)).thenReturn(Optional.of(parent));
        when(inventarioEnfermeriaItemRepository.findByParentMedicamentoIdAndMedicamento_Clinica_Id(55L, 8L))
                .thenReturn(Optional.empty());

        HistorialEnvioInventario historial = service.enviarDesdeInterna(
                8L,
                55L,
                3,
                HistorialEnvioInventarioDestino.ENFERMERIA,
                "Lic. Andrea",
                usuario
        );

        assertThat(parent.getStockActual()).isEqualTo(7);
        assertThat(historial.getCantidad()).isEqualTo(3);
        assertThat(historial.getDestino()).isEqualTo(HistorialEnvioInventarioDestino.ENFERMERIA);
        assertThat(historial.getMedicamentoPadreId()).isEqualTo(55L);
        assertThat(historial.getMedicamentoNombre()).isEqualTo("Enoxaparina 40mg");
        assertThat(historial.getMedicamentoPresentacion()).isEqualTo("Ampollas");
        assertThat(historial.getPersonaRecibe()).isEqualTo("Lic. Andrea");
        assertThat(historial.getUsernameEnvio()).isEqualTo("inventarios");
        assertThat(historial.getClinica()).isSameAs(clinica);
        assertThat(historial.getFechaEnvio()).isNotNull();
    }

    @Test
    void rechazaEnvioSiPersonaRecibeVieneVacia() {
        assertThatThrownBy(() -> service.enviarDesdeInterna(
                8L,
                55L,
                1,
                HistorialEnvioInventarioDestino.SALA_OPERACIONES,
                "   ",
                usuario("inventarios", clinica(8L))
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("recibe");
    }

    @Test
    void rechazaEnvioSiUsuarioPerteneceAOtraClinica() {
        assertThatThrownBy(() -> service.enviarDesdeInterna(
                8L,
                55L,
                1,
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Lic. Andrea",
                usuario("inventarios", clinica(9L))
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no pertenece");
    }

    @Test
    void sincronizacionDeArranqueNoBloqueaPadresCompletos() {
        Clinica clinica = clinica(8L);
        Medicamento parent = medicamentoInterna(55L, clinica, "Enoxaparina 40mg", "Ampollas", 10);
        when(medicamentoRepository.findByTipoFarmaciaOrderByIdAsc(TipoFarmacia.INTERNA))
                .thenReturn(List.of(parent));
        when(inventarioEnfermeriaItemRepository.findParentMedicamentoIdsVinculados())
                .thenReturn(List.of(55L));
        when(inventarioSalaOperacionesRepository.findParentMedicamentoIdsVinculados())
                .thenReturn(List.of(55L));
        when(inventarioFisicoHijoService.obtenerParentIdsVinculados(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO))
                .thenReturn(Set.of(55L));
        when(inventarioFisicoHijoService.obtenerParentIdsVinculados(TipoInventarioFisicoHijo.CARRITO_ROJO))
                .thenReturn(Set.of(55L));

        int reparados = service.sincronizarFaltantesPadreHijos();

        assertThat(reparados).isZero();
        verify(inventarioEnfermeriaItemRepository, never())
                .findByParentMedicamentoIdAndMedicamento_Clinica_Id(55L, 8L);
        verify(inventarioSalaOperacionesRepository, never())
                .findByParentMedicamentoIdAndClinicaId(55L, 8L);
        verify(inventarioFisicoHijoService, never())
                .asegurarVinculo(org.mockito.ArgumentMatchers.anyLong(),
                        org.mockito.ArgumentMatchers.anyLong(),
                        any(TipoInventarioFisicoHijo.class));
    }

    @Test
    void sincronizacionDeArranqueReparaSoloElVinculoFaltante() {
        Clinica clinica = clinica(8L);
        Medicamento parent = medicamentoInterna(55L, clinica, "Enoxaparina 40mg", "Ampollas", 10);
        when(medicamentoRepository.findByTipoFarmaciaOrderByIdAsc(TipoFarmacia.INTERNA))
                .thenReturn(List.of(parent));
        when(inventarioEnfermeriaItemRepository.findParentMedicamentoIdsVinculados())
                .thenReturn(List.of(55L));
        when(inventarioSalaOperacionesRepository.findParentMedicamentoIdsVinculados())
                .thenReturn(List.of(55L));
        when(inventarioFisicoHijoService.obtenerParentIdsVinculados(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO))
                .thenReturn(Set.of(55L));
        when(inventarioFisicoHijoService.obtenerParentIdsVinculados(TipoInventarioFisicoHijo.CARRITO_ROJO))
                .thenReturn(Set.of());

        int reparados = service.sincronizarFaltantesPadreHijos();

        assertThat(reparados).isEqualTo(1);
        verify(inventarioFisicoHijoService)
                .asegurarVinculo(8L, 55L, TipoInventarioFisicoHijo.CARRITO_ROJO);
        verify(inventarioFisicoHijoService, never())
                .asegurarVinculo(8L, 55L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO);
    }

    @ParameterizedTest
    @EnumSource(HistorialEnvioInventarioDestino.class)
    void devolucionSinHistorialCubreLosCuatroInventarios(HistorialEnvioInventarioDestino destino) {
        Clinica clinica = clinica(8L);
        Medicamento parent = medicamentoInterna(55L, clinica, "Medicamento", "Unidad", 6);
        when(medicamentoRepository.findByIdAndClinica_Id(55L, 8L)).thenReturn(Optional.of(parent));
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(55L, 8L)).thenReturn(Optional.of(parent));

        if (destino == HistorialEnvioInventarioDestino.ENFERMERIA) {
            Medicamento child = medicamentoInterna(155L, clinica, "Medicamento", "Unidad", 4);
            child.setTipoFarmacia(TipoFarmacia.ENFERMERIA);
            InventarioEnfermeriaItem item = new InventarioEnfermeriaItem(child, 4);
            item.setParentMedicamentoId(55L);
            when(inventarioEnfermeriaItemRepository.findForUpdateByParentMedicamentoIdAndClinicaId(55L, 8L))
                    .thenReturn(Optional.of(item));
        } else if (destino == HistorialEnvioInventarioDestino.SALA_OPERACIONES) {
            InventarioSalaOperaciones item = new InventarioSalaOperaciones();
            item.setParentMedicamentoId(55L);
            item.setStockActual(4);
            when(inventarioSalaOperacionesRepository.findForUpdateByParentMedicamentoIdAndClinicaId(55L, 8L))
                    .thenReturn(Optional.of(item));
        }

        service.validarDevolucionDesdeDestino(8L, 55L, 3, destino);
        service.devolverHaciaInternaSinHistorial(8L, 55L, 3, destino);

        switch (destino) {
            case ENFERMERIA -> {
                InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository
                        .findForUpdateByParentMedicamentoIdAndClinicaId(55L, 8L).orElseThrow();
                assertThat(item.getStockEnfermeria()).isEqualTo(1);
                assertThat(parent.getStockActual()).isEqualTo(9);
            }
            case SALA_OPERACIONES -> {
                InventarioSalaOperaciones item = inventarioSalaOperacionesRepository
                        .findForUpdateByParentMedicamentoIdAndClinicaId(55L, 8L).orElseThrow();
                assertThat(item.getStockActual()).isEqualTo(1);
                assertThat(parent.getStockActual()).isEqualTo(9);
            }
            case USO_PACIENTE_INTERNO -> {
                verify(inventarioFisicoHijoService).validarDevolucionAFarmaciaGeneral(
                        8L, 55L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, 3);
                verify(inventarioFisicoHijoService).devolverAFarmaciaGeneral(
                        8L, 55L, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO, 3);
            }
            case CARRITO_ROJO -> {
                verify(inventarioFisicoHijoService).validarDevolucionAFarmaciaGeneral(
                        8L, 55L, TipoInventarioFisicoHijo.CARRITO_ROJO, 3);
                verify(inventarioFisicoHijoService).devolverAFarmaciaGeneral(
                        8L, 55L, TipoInventarioFisicoHijo.CARRITO_ROJO, 3);
            }
        }
    }

    private Medicamento medicamentoInterna(Long id, Clinica clinica, String nombre, String presentacion, int stockActual) {
        Medicamento medicamento = new Medicamento();
        setId(medicamento, id);
        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(TipoFarmacia.INTERNA);
        medicamento.setNombre(nombre);
        medicamento.setPresentacion(presentacion);
        medicamento.setStockActual(stockActual);
        medicamento.setStockMinimo(2);
        medicamento.setActivo(true);
        return medicamento;
    }

    private Clinica clinica(Long id) {
        Clinica clinica = new Clinica();
        setId(clinica, id);
        clinica.setNombre("Multimedica");
        return clinica;
    }

    private Usuario usuario(String username, Clinica clinica) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setClinica(clinica);
        usuario.setRol("ADMIN");
        return usuario;
    }

    private void setId(Object target, Long id) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
