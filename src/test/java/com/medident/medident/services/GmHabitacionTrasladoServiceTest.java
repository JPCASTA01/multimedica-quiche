package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GmHabitacionTrasladoServiceTest {

    private GmFarmaciaInternaService farmaciaInternaService;
    private GmHabitacionStoreRepository storeRepository;
    private CalProcedimientoRepository procedimientoRepository;
    private MedicamentoRepository medicamentoRepository;
    private InventarioEnfermeriaItemRepository enfermeriaRepository;
    private InventarioSalaOperacionesRepository salaRepository;
    private InventarioFisicoHijoService inventarioFisicoHijoService;
    private GmHabitacionService service;

    @BeforeEach
    void setUp() {
        farmaciaInternaService = mock(GmFarmaciaInternaService.class);
        storeRepository = mock(GmHabitacionStoreRepository.class);
        procedimientoRepository = mock(CalProcedimientoRepository.class);
        medicamentoRepository = mock(MedicamentoRepository.class);
        enfermeriaRepository = mock(InventarioEnfermeriaItemRepository.class);
        salaRepository = mock(InventarioSalaOperacionesRepository.class);
        inventarioFisicoHijoService = mock(InventarioFisicoHijoService.class);

        service = new GmHabitacionService(
                farmaciaInternaService,
                storeRepository,
                procedimientoRepository,
                new ObjectMapper().findAndRegisterModules(),
                medicamentoRepository,
                enfermeriaRepository,
                salaRepository,
                inventarioFisicoHijoService
        );
        service.crear("Origen", false);
        service.crear("Destino", true);
    }

    @Test
    void trasladaCuentaCompletaSinMoverInventarioYLiberaOrigen() {
        GmHabitacion origen = service.getOrThrow(101L);
        GmHabitacion destino = service.getOrThrow(102L);
        LocalDateTime ingreso = LocalDateTime.of(2026, 7, 29, 8, 15);
        LocalDateTime agregado = LocalDateTime.of(2026, 7, 29, 9, 30);

        origen.setEstado(GmHabitacion.Estado.OCUPADA);
        origen.setPacienteNombre("Paciente Prueba");
        origen.setPacienteDpi("1234567890101");
        origen.setDoctorAsignado("Dra. Prueba");
        origen.setFechaHoraIngreso(ingreso);
        origen.setCuentaActivaUuid("cuenta-activa-uuid");
        origen.setNotaImportante("Traslado clinico");
        origen.setNotaImportanteFecha(agregado);

        GmGastoFarmaciaItem farmacia = new GmGastoFarmaciaItem();
        farmacia.setId(77L);
        farmacia.setUsuarioRegistro("enfermera.origen");
        farmacia.setMedicamentoId(15L);
        farmacia.setNombre("Medicamento");
        farmacia.setCantidad(2);
        farmacia.setPrecioUnitario(new BigDecimal("25.50"));
        farmacia.setFechaAgregado(agregado);
        origen.setGastosFarmacia(new ArrayList<>(List.of(farmacia)));

        CalProcedimiento futuro = new CalProcedimiento();
        futuro.setHabitacionId(101L);
        when(procedimientoRepository
                .findByHabitacionIdAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(eq(101L), any(LocalDateTime.class)))
                .thenReturn(List.of(futuro));

        service.trasladarCuenta(101L, 102L);

        GmHabitacion origenFinal = service.getOrThrow(101L);
        GmHabitacion destinoFinal = service.getOrThrow(102L);

        assertEquals(GmHabitacion.Estado.DISPONIBLE, origenFinal.getEstado());
        assertNull(origenFinal.getPacienteNombre());
        assertEquals(BigDecimal.ZERO, origenFinal.getTotalCuenta());

        assertEquals(102L, destinoFinal.getId());
        assertEquals("Habitación No.2 - Destino", destinoFinal.getNombre());
        assertEquals(2, destinoFinal.getNumeroHabitacion());
        assertEquals("Destino", destinoFinal.getAliasHabitacion());
        assertEquals(true, destinoFinal.isMostrarBotonEliminarEnLista());
        assertEquals(GmHabitacion.Estado.OCUPADA, destinoFinal.getEstado());
        assertEquals("Paciente Prueba", destinoFinal.getPacienteNombre());
        assertEquals("cuenta-activa-uuid", destinoFinal.getCuentaActivaUuid());
        assertEquals("Traslado clinico", destinoFinal.getNotaImportante());
        assertEquals(ingreso, destinoFinal.getFechaHoraIngreso());
        assertEquals(agregado, destinoFinal.getNotaImportanteFecha());
        assertEquals(agregado, destinoFinal.getGastosFarmacia().get(0).getFechaAgregado());
        assertEquals("enfermera.origen", destinoFinal.getGastosFarmacia().get(0).getUsuarioRegistro());
        assertEquals(new BigDecimal("51.00"), destinoFinal.getTotalCuenta());

        assertEquals(102L, futuro.getHabitacionId());
        verify(procedimientoRepository).saveAll(List.of(futuro));
        verifyNoInteractions(
                farmaciaInternaService,
                medicamentoRepository,
                enfermeriaRepository,
                salaRepository,
                inventarioFisicoHijoService
        );
    }

    @Test
    void rechazaDestinoOcupadoSinModificarHabitaciones() {
        GmHabitacion origen = service.getOrThrow(101L);
        GmHabitacion destino = service.getOrThrow(102L);
        origen.setEstado(GmHabitacion.Estado.OCUPADA);
        origen.setPacienteNombre("Paciente Origen");
        destino.setEstado(GmHabitacion.Estado.OCUPADA);
        destino.setPacienteNombre("Paciente Destino");

        assertThrows(IllegalStateException.class, () -> service.trasladarCuenta(101L, 102L));

        assertEquals("Paciente Origen", service.getOrThrow(101L).getPacienteNombre());
        assertEquals("Paciente Destino", service.getOrThrow(102L).getPacienteNombre());
        verify(procedimientoRepository, never()).saveAll(any());
    }
}
