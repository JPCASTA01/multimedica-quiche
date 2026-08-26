package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.CmGastoFarmaciaItem;
import com.medident.medident.model.CmHabitacion;
import com.medident.medident.repositories.CmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CirugiaMenorHabitacionServiceCierreInventarioTest {

    private final CmHabitacionStoreRepository storeRepository = mock(CmHabitacionStoreRepository.class);
    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final InventarioEnfermeriaItemRepository enfermeriaRepository = mock(InventarioEnfermeriaItemRepository.class);
    private final GmFarmaciaInternaService farmaciaInternaService = mock(GmFarmaciaInternaService.class);
    private final InventarioSalaOperacionesRepository salaRepository = mock(InventarioSalaOperacionesRepository.class);
    private final InventarioFisicoHijoService inventarioFisicoHijoService = mock(InventarioFisicoHijoService.class);

    private final CirugiaMenorHabitacionService service = new CirugiaMenorHabitacionService(
            storeRepository,
            new ObjectMapper().findAndRegisterModules(),
            medicamentoRepository,
            enfermeriaRepository,
            farmaciaInternaService,
            salaRepository,
            inventarioFisicoHijoService
    );

    @Test
    void inicializaNo1UnaSolaVezYConservaCorrelativoIndependiente() {
        List<com.medident.medident.model.CmHabitacionStore> persisted = new ArrayList<>();
        when(storeRepository.findAll()).thenAnswer(invocation -> new ArrayList<>(persisted));
        when(storeRepository.findById(any())).thenAnswer(invocation -> persisted.stream()
                .filter(row -> row.getId().equals(invocation.getArgument(0)))
                .findFirst());
        when(storeRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            com.medident.medident.model.CmHabitacionStore saved = invocation.getArgument(0);
            persisted.removeIf(row -> row.getId().equals(saved.getId()));
            persisted.add(saved);
            return saved;
        });

        service.initFromDb();
        CirugiaMenorHabitacionService restartedService = new CirugiaMenorHabitacionService(
                storeRepository,
                new ObjectMapper().findAndRegisterModules(),
                medicamentoRepository,
                enfermeriaRepository,
                farmaciaInternaService,
                salaRepository,
                inventarioFisicoHijoService
        );
        restartedService.initFromDb();
        restartedService.crear("Procedimientos rápidos", null, false);

        assertThat(restartedService.listarHabitaciones())
                .extracting(CmHabitacion::getNombre)
                .containsExactly("Cirugía Menor No.1", "Cirugía Menor No.2 - Procedimientos rápidos");
        assertThat(CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET)
                .isGreaterThan(EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET);
    }

    @Test
    void cerrarCuentaNoDevuelveStockDeNingunInventario() {
        CmHabitacion habitacion = habitacionConTodosLosInventarios(101L);
        registrarEnMemoria(habitacion);
        when(storeRepository.findById(101L)).thenReturn(Optional.empty());
        when(storeRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.finalizarCuenta(101L);

        assertThat(habitacion.getGastosFarmacia()).isEmpty();
        verifyNoInteractions(
                medicamentoRepository,
                enfermeriaRepository,
                farmaciaInternaService,
                salaRepository,
                inventarioFisicoHijoService
        );
    }

    @Test
    void enviarACreditoTampocoDevuelveStockDeNingunInventario() {
        CmHabitacion habitacion = habitacionConTodosLosInventarios(102L);
        registrarEnMemoria(habitacion);
        when(storeRepository.findById(any())).thenReturn(Optional.empty());
        when(storeRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.enviarACredito(102L);

        assertThat(habitacion.getGastosFarmacia()).isEmpty();
        verifyNoInteractions(
                medicamentoRepository,
                enfermeriaRepository,
                farmaciaInternaService,
                salaRepository,
                inventarioFisicoHijoService
        );
    }

    @Test
    void trasladoAGmLiberaOrigenSinDevolverStock() {
        CmHabitacion habitacion = habitacionConTodosLosInventarios(103L);
        registrarEnMemoria(habitacion);
        when(storeRepository.findById(103L)).thenReturn(Optional.empty());
        when(storeRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.limpiarSinDevolverStock(103L);

        assertThat(habitacion.getGastosFarmacia()).isEmpty();
        verifyNoInteractions(
                medicamentoRepository,
                enfermeriaRepository,
                farmaciaInternaService,
                salaRepository,
                inventarioFisicoHijoService
        );
    }

    private CmHabitacion habitacionConTodosLosInventarios(Long id) {
        CmHabitacion habitacion = new CmHabitacion();
        habitacion.setId(id);
        habitacion.setNombre("Cirugía Menor No.1");
        habitacion.setEstado(CmHabitacion.Estado.OCUPADA);
        habitacion.setGastosFarmacia(new ArrayList<>(List.of(
                item(1L, "ENFERMERIA"),
                item(2L, "INTERNA"),
                item(3L, "EXTERNA"),
                item(4L, "SALA_OPERACIONES"),
                item(5L, "USO_PACIENTE_INTERNO"),
                item(6L, "CARRITO_ROJO")
        )));
        habitacion.setCargosExtras(new ArrayList<>());
        habitacion.setHonorariosMedicos(new ArrayList<>());
        return habitacion;
    }

    private CmGastoFarmaciaItem item(Long id, String origen) {
        CmGastoFarmaciaItem item = new CmGastoFarmaciaItem();
        item.setId(id);
        item.setMedicamentoId(id);
        item.setOrigen(origen);
        item.setNombre(origen);
        item.setCantidad(1);
        item.setPrecioUnitario(BigDecimal.TEN);
        return item;
    }

    @SuppressWarnings("unchecked")
    private void registrarEnMemoria(CmHabitacion habitacion) {
        try {
            java.lang.reflect.Field field = CirugiaMenorHabitacionService.class.getDeclaredField("db");
            field.setAccessible(true);
            ((Map<Long, CmHabitacion>) field.get(service)).put(habitacion.getId(), habitacion);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
