package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.CmGastoFarmaciaItem;
import com.medident.medident.model.CmHabitacion;
import com.medident.medident.model.EmGastoFarmaciaItem;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.Medicamento;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CmHabitacionStoreRepository;
import com.medident.medident.repositories.EmHabitacionStoreRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HabitacionDosisRepetidaServiceTest {

    @org.junit.jupiter.api.BeforeEach
    void actor() {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("enfermera.prueba", "", java.util.List.of()));
    }
    @org.junit.jupiter.api.AfterEach
    void clearActor() { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }

    private static final LocalDateTime ORIGINAL_DATE = LocalDateTime.of(2026, 9, 3, 8, 15);

    @Test
    void gmCreaUnaLineaIndependienteConFechaActual() {
        GmFarmaciaInternaService farmacia = mock(GmFarmaciaInternaService.class);
        when(farmacia.consumir(44L, 2)).thenReturn(medicamento(44L, "Paracetamol"));

        GmHabitacionService service = new GmHabitacionService(
                farmacia,
                mock(GmHabitacionStoreRepository.class),
                mock(CalProcedimientoRepository.class),
                objectMapper(),
                mock(MedicamentoRepository.class),
                mock(InventarioEnfermeriaItemRepository.class),
                mock(InventarioSalaOperacionesRepository.class),
                mock(InventarioFisicoHijoService.class)
        );
        GmHabitacion habitacion = new GmHabitacion();
        habitacion.setId(5L);
        habitacion.setEstado(GmHabitacion.Estado.OCUPADA);
        GmGastoFarmaciaItem original = gmItem(900L, 44L, "Paracetamol", 1, ORIGINAL_DATE);
        habitacion.getGastosFarmacia().add(original);
        putInMemory(service, 5L, habitacion);

        LocalDateTime before = LocalDateTime.now();
        service.agregarGastoFarmacia(5L, "INTERNA", 44L, 2, null);
        LocalDateTime after = LocalDateTime.now();

        assertThat(habitacion.getGastosFarmacia()).hasSize(2);
        assertThat(original.getId()).isEqualTo(900L);
        assertThat(original.getCantidad()).isEqualTo(1);
        assertThat(original.getFechaAgregado()).isEqualTo(ORIGINAL_DATE);
        GmGastoFarmaciaItem nueva = habitacion.getGastosFarmacia().get(1);
        assertThat(nueva.getId()).isNotEqualTo(original.getId());
        assertThat(nueva.getCantidad()).isEqualTo(2);
        assertThat(nueva.getFechaAgregado()).isBetween(before, after);
        assertThat(nueva.getUsuarioRegistro()).isEqualTo("enfermera.prueba");
        assertThat(original.getUsuarioRegistro()).isNull();
        service.agregarCargoExtraInsumo(habitacion.getId(), 1L, "Gasa", "Unidad", BigDecimal.ONE, 1);
        assertThat(habitacion.getCargosExtras().getFirst().getUsuarioRegistro()).isEqualTo("enfermera.prueba");
    }

    @Test
    void emergenciaCreaUnaLineaIndependienteConFechaActual() {
        GmFarmaciaInternaService farmacia = mock(GmFarmaciaInternaService.class);
        when(farmacia.consumir(77L, 3)).thenReturn(medicamento(77L, "Ampicilina"));

        EmergenciaHabitacionService service = new EmergenciaHabitacionService(
                mock(EmHabitacionStoreRepository.class),
                objectMapper(),
                mock(MedicamentoRepository.class),
                mock(InventarioEnfermeriaItemRepository.class),
                farmacia,
                mock(InventarioSalaOperacionesRepository.class),
                mock(InventarioFisicoHijoService.class)
        );
        EmHabitacion habitacion = new EmHabitacion();
        habitacion.setId(8L);
        habitacion.setEstado(EmHabitacion.Estado.OCUPADA);
        EmGastoFarmaciaItem original = emItem(901L, 77L, "Ampicilina", 1, ORIGINAL_DATE);
        habitacion.getGastosFarmacia().add(original);
        putInMemory(service, 8L, habitacion);

        LocalDateTime before = LocalDateTime.now();
        service.agregarFarmacia(8L, "INTERNA", 77L, 3, null);
        LocalDateTime after = LocalDateTime.now();

        assertThat(habitacion.getGastosFarmacia()).hasSize(2);
        assertThat(original.getId()).isEqualTo(901L);
        assertThat(original.getCantidad()).isEqualTo(1);
        assertThat(original.getFechaAgregado()).isEqualTo(ORIGINAL_DATE);
        EmGastoFarmaciaItem nueva = habitacion.getGastosFarmacia().get(1);
        assertThat(nueva.getId()).isNotEqualTo(original.getId());
        assertThat(nueva.getCantidad()).isEqualTo(3);
        assertThat(nueva.getFechaAgregado()).isBetween(before, after);
        assertThat(nueva.getUsuarioRegistro()).isEqualTo("enfermera.prueba");
        assertThat(original.getUsuarioRegistro()).isNull();
        service.agregarCargoExtraInsumo(habitacion.getId(), 1L, "Gasa", "Unidad", BigDecimal.ONE, 1);
        assertThat(habitacion.getCargosExtras().getFirst().getUsuarioRegistro()).isEqualTo("enfermera.prueba");
    }

    @Test
    void cirugiaMenorCreaUnaLineaIndependienteConFechaActual() {
        GmFarmaciaInternaService farmacia = mock(GmFarmaciaInternaService.class);
        when(farmacia.consumir(88L, 1)).thenReturn(medicamento(88L, "Ceftriaxona"));

        CirugiaMenorHabitacionService service = new CirugiaMenorHabitacionService(
                mock(CmHabitacionStoreRepository.class),
                objectMapper(),
                mock(MedicamentoRepository.class),
                mock(InventarioEnfermeriaItemRepository.class),
                farmacia,
                mock(InventarioSalaOperacionesRepository.class),
                mock(InventarioFisicoHijoService.class)
        );
        CmHabitacion habitacion = new CmHabitacion();
        habitacion.setId(11L);
        habitacion.setEstado(CmHabitacion.Estado.OCUPADA);
        CmGastoFarmaciaItem original = cmItem(902L, 88L, "Ceftriaxona", 2, ORIGINAL_DATE);
        habitacion.getGastosFarmacia().add(original);
        putInMemory(service, 11L, habitacion);

        LocalDateTime before = LocalDateTime.now();
        service.agregarFarmacia(11L, "INTERNA", 88L, 1, null);
        LocalDateTime after = LocalDateTime.now();

        assertThat(habitacion.getGastosFarmacia()).hasSize(2);
        assertThat(original.getId()).isEqualTo(902L);
        assertThat(original.getCantidad()).isEqualTo(2);
        assertThat(original.getFechaAgregado()).isEqualTo(ORIGINAL_DATE);
        CmGastoFarmaciaItem nueva = habitacion.getGastosFarmacia().get(1);
        assertThat(nueva.getId()).isNotEqualTo(original.getId());
        assertThat(nueva.getCantidad()).isEqualTo(1);
        assertThat(nueva.getFechaAgregado()).isBetween(before, after);
        assertThat(nueva.getUsuarioRegistro()).isEqualTo("enfermera.prueba");
        assertThat(original.getUsuarioRegistro()).isNull();
        service.agregarCargoExtraInsumo(habitacion.getId(), 1L, "Gasa", "Unidad", BigDecimal.ONE, 1);
        assertThat(habitacion.getCargosExtras().getFirst().getUsuarioRegistro()).isEqualTo("enfermera.prueba");
    }

    private static ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    private static Medicamento medicamento(Long id, String nombre) {
        Medicamento medicamento = new Medicamento();
        ReflectionTestUtils.setField(medicamento, "id", id);
        medicamento.setNombre(nombre);
        medicamento.setPresentacion("Unidad");
        medicamento.setPrecioVenta(new BigDecimal("10.00"));
        return medicamento;
    }

    private static GmGastoFarmaciaItem gmItem(
            Long id, Long medicamentoId, String nombre, int cantidad, LocalDateTime fecha
    ) {
        GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
        item.setId(id);
        item.setMedicamentoId(medicamentoId);
        item.setNombre(nombre);
        item.setCantidad(cantidad);
        item.setOrigen("INTERNA");
        item.setFechaAgregado(fecha);
        return item;
    }

    private static EmGastoFarmaciaItem emItem(
            Long id, Long medicamentoId, String nombre, int cantidad, LocalDateTime fecha
    ) {
        EmGastoFarmaciaItem item = new EmGastoFarmaciaItem();
        item.setId(id);
        item.setMedicamentoId(medicamentoId);
        item.setNombre(nombre);
        item.setCantidad(cantidad);
        item.setOrigen("INTERNA");
        item.setFechaAgregado(fecha);
        return item;
    }

    private static CmGastoFarmaciaItem cmItem(
            Long id, Long medicamentoId, String nombre, int cantidad, LocalDateTime fecha
    ) {
        CmGastoFarmaciaItem item = new CmGastoFarmaciaItem();
        item.setId(id);
        item.setMedicamentoId(medicamentoId);
        item.setNombre(nombre);
        item.setCantidad(cantidad);
        item.setOrigen("INTERNA");
        item.setFechaAgregado(fecha);
        return item;
    }

    @SuppressWarnings("unchecked")
    private static <T> void putInMemory(Object service, Long id, T habitacion) {
        Map<Long, T> db = (Map<Long, T>) ReflectionTestUtils.getField(service, "db");
        if (db == null) {
            throw new IllegalStateException("No se encontró el almacenamiento en memoria del servicio.");
        }
        db.put(id, habitacion);
    }
}
