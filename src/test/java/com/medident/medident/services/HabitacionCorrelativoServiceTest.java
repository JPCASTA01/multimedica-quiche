package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.EmHabitacionStore;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmHabitacionStore;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.EmHabitacionStoreRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HabitacionCorrelativoServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void gastosMedicosNormalizaPorOrdenVisualYNoReutilizaNumeros() throws Exception {
        GmHabitacionStoreRepository storeRepository = mock(GmHabitacionStoreRepository.class);
        when(storeRepository.findAll()).thenReturn(List.of(
                gmStore(101L, "Pediatría"),
                gmStore(102L, "Habitación 20")
        ));

        GmHabitacionService service = new GmHabitacionService(
                mock(GmFarmaciaInternaService.class),
                storeRepository,
                mock(CalProcedimientoRepository.class),
                objectMapper,
                mock(MedicamentoRepository.class),
                mock(InventarioEnfermeriaItemRepository.class),
                mock(InventarioSalaOperacionesRepository.class),
                mock(InventarioFisicoHijoService.class)
        );

        service.initFromDb();

        GmHabitacion primera = service.getOrThrow(102L);
        GmHabitacion segunda = service.getOrThrow(101L);
        assertEquals(1, primera.getNumeroHabitacion());
        assertEquals("Habitación No.1", primera.getNombre());
        assertNull(primera.getAliasHabitacion());
        assertEquals(2, segunda.getNumeroHabitacion());
        assertEquals("Habitación No.2 - Pediatría", segunda.getNombre());

        service.eliminar(101L);
        service.crear("Aislamiento", false);

        GmHabitacion nueva = service.getOrThrow(103L);
        assertEquals(3, nueva.getNumeroHabitacion());
        assertEquals("Habitación No.3 - Aislamiento", nueva.getNombre());
    }

    @Test
    void emergenciaNormalizaPorOrdenVisualConPrefijoPropio() throws Exception {
        EmHabitacionStoreRepository storeRepository = mock(EmHabitacionStoreRepository.class);
        when(storeRepository.findAll()).thenReturn(List.of(
                emStore(1001L, "Shock", 20),
                emStore(1002L, "Emergencia 8 - Observación", 10)
        ));

        EmergenciaHabitacionService service = new EmergenciaHabitacionService(
                storeRepository,
                objectMapper,
                mock(MedicamentoRepository.class),
                mock(InventarioEnfermeriaItemRepository.class),
                mock(GmFarmaciaInternaService.class),
                mock(InventarioSalaOperacionesRepository.class),
                mock(InventarioFisicoHijoService.class)
        );

        service.initFromDb();

        EmHabitacion primera = service.getOrThrow(1002L);
        EmHabitacion segunda = service.getOrThrow(1001L);
        assertEquals(1, primera.getNumeroHabitacion());
        assertEquals("Emergencia No.1 - Observación", primera.getNombre());
        assertEquals(2, segunda.getNumeroHabitacion());
        assertEquals("Emergencia No.2 - Shock", segunda.getNombre());

        service.eliminarSoloSiDisponible(1001L);
        service.crear(null, null, false);
        EmHabitacion nueva = service.getOrThrow(1003L);
        assertEquals(3, nueva.getNumeroHabitacion());
        assertEquals("Emergencia No.3", nueva.getNombre());
    }

    private GmHabitacionStore gmStore(Long id, String nombre) throws Exception {
        GmHabitacion habitacion = new GmHabitacion();
        habitacion.setId(id);
        habitacion.setNombre(nombre);
        habitacion.setEstado(GmHabitacion.Estado.DISPONIBLE);
        return new GmHabitacionStore(id, objectMapper.writeValueAsString(habitacion));
    }

    private EmHabitacionStore emStore(Long id, String nombre, Integer orden) throws Exception {
        EmHabitacion habitacion = new EmHabitacion();
        habitacion.setId(id);
        habitacion.setNombre(nombre);
        habitacion.setOrden(orden);
        habitacion.setEstado(EmHabitacion.Estado.DISPONIBLE);
        EmHabitacionStore store = new EmHabitacionStore();
        store.setId(id);
        store.setPayloadJson(objectMapper.writeValueAsString(habitacion));
        return store;
    }
}
