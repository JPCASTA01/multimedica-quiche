package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.EmGastoFarmaciaItem;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.repositories.EmHabitacionStoreRepository;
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

class EmergenciaHabitacionServiceCierreInventarioTest {

    private final EmHabitacionStoreRepository storeRepository = mock(EmHabitacionStoreRepository.class);
    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final InventarioEnfermeriaItemRepository enfermeriaRepository = mock(InventarioEnfermeriaItemRepository.class);
    private final GmFarmaciaInternaService farmaciaInternaService = mock(GmFarmaciaInternaService.class);
    private final InventarioSalaOperacionesRepository salaRepository = mock(InventarioSalaOperacionesRepository.class);
    private final InventarioFisicoHijoService inventarioFisicoHijoService = mock(InventarioFisicoHijoService.class);

    private final EmergenciaHabitacionService service = new EmergenciaHabitacionService(
            storeRepository,
            new ObjectMapper().findAndRegisterModules(),
            medicamentoRepository,
            enfermeriaRepository,
            farmaciaInternaService,
            salaRepository,
            inventarioFisicoHijoService
    );

    @Test
    void cerrarCuentaNoDevuelveStockDeNingunInventario() {
        EmHabitacion habitacion = habitacionConTodosLosInventarios(101L);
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
        EmHabitacion habitacion = habitacionConTodosLosInventarios(102L);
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

    private EmHabitacion habitacionConTodosLosInventarios(Long id) {
        EmHabitacion habitacion = new EmHabitacion();
        habitacion.setId(id);
        habitacion.setNombre("Emergencia No. 1");
        habitacion.setEstado(EmHabitacion.Estado.OCUPADA);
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

    private EmGastoFarmaciaItem item(Long id, String origen) {
        EmGastoFarmaciaItem item = new EmGastoFarmaciaItem();
        item.setId(id);
        item.setMedicamentoId(id);
        item.setOrigen(origen);
        item.setNombre(origen);
        item.setCantidad(1);
        item.setPrecioUnitario(BigDecimal.TEN);
        return item;
    }

    @SuppressWarnings("unchecked")
    private void registrarEnMemoria(EmHabitacion habitacion) {
        try {
            java.lang.reflect.Field field = EmergenciaHabitacionService.class.getDeclaredField("db");
            field.setAccessible(true);
            ((Map<Long, EmHabitacion>) field.get(service)).put(habitacion.getId(), habitacion);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
