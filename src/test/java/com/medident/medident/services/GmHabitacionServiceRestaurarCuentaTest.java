package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmHabitacionStore;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.GmHabitacionStoreRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GmHabitacionServiceRestaurarCuentaTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private final GmFarmaciaInternaService farmaciaInternaService = mock(GmFarmaciaInternaService.class);
    private final GmHabitacionStoreRepository storeRepo = mock(GmHabitacionStoreRepository.class);
    private final CalProcedimientoRepository calProcedimientoRepository = mock(CalProcedimientoRepository.class);
    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository = mock(InventarioEnfermeriaItemRepository.class);
    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository = mock(InventarioSalaOperacionesRepository.class);
    private final InventarioFisicoHijoService inventarioFisicoHijoService = mock(InventarioFisicoHijoService.class);

    @BeforeEach
    void stubPersistence() {
        when(storeRepo.save(any(GmHabitacionStore.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void restauraCuentaDesdeSnapshotRecienteCuandoExisteCoincidenciaExacta() throws Exception {
        GmHabitacion original = new GmHabitacion(101L, "Habitacion 101");
        original.setEstado(GmHabitacion.Estado.OCUPADA);
        original.setPacienteNombre("Ana Lopez");
        original.setPacienteEdad(37);
        original.setPacienteDpi("1234");
        original.setPacienteTelefono("5555-1111");
        original.setPacienteCorreo("ana@example.com");
        original.setTituloProcedimiento("Neumonia");
        original.setPlanTratamiento("Observacion");
        original.setFechaHoraIngreso(LocalDateTime.of(2026, 5, 5, 8, 30));
        original.setFechaHoraEgreso(LocalDateTime.of(2026, 5, 5, 18, 0));
        original.setCuentaActivaUuid("cuenta-activa-ana");

        GmGastoFarmaciaItem item = new GmGastoFarmaciaItem();
        item.setId(10L);
        item.setUsuarioRegistro("enfermera.original");
        item.setMedicamentoId(77L);
        item.setNombre("Ceftriaxona");
        item.setPresentacion("Ampolla");
        item.setOrigen("INTERNA");
        item.setCantidad(2);
        item.setPrecioUnitario(new BigDecimal("25.00"));
        original.setGastosFarmacia(List.of(item));
        original.recalcularTotales();

        GmHabitacionService service = initServiceWithRooms(original);
        service.finalizar(101L);

        GmResumenHistorico historico = new GmResumenHistorico();
        historico.setHabitacionId(101L);
        historico.setHabitacionNombre("Habitacion 101");
        historico.setPacienteNombre("Ana Lopez");
        historico.setPacienteEdad(37);
        historico.setPacienteDpi("1234");
        historico.setPacienteTelefono("5555-1111");
        historico.setPacienteCorreo("ana@example.com");
        historico.setDiagnostico("Neumonia");
        historico.setPlanTratamiento("Observacion");
        historico.setTotalFarmacia(new BigDecimal("50.00"));
        historico.setTotalGeneral(new BigDecimal("50.00"));

        service.restaurarCuentaFinalizada(historico);

        GmHabitacion restaurada = service.getOrThrow(101L);
        assertThat(restaurada.getEstado()).isEqualTo(GmHabitacion.Estado.OCUPADA);
        assertThat(restaurada.getPacienteNombre()).isEqualTo("Ana Lopez");
        assertThat(restaurada.getFechaHoraIngreso()).isEqualTo(LocalDateTime.of(2026, 5, 5, 8, 30));
        assertThat(restaurada.getFechaHoraEgreso()).isEqualTo(LocalDateTime.of(2026, 5, 5, 18, 0));
        assertThat(restaurada.getCuentaActivaUuid()).isEqualTo("cuenta-activa-ana");
        assertThat(restaurada.getGastosFarmacia()).hasSize(1);
        assertThat(restaurada.getGastosFarmacia().get(0).getMedicamentoId()).isEqualTo(77L);
        assertThat(restaurada.getGastosFarmacia().get(0).getUsuarioRegistro()).isEqualTo("enfermera.original");
        assertThat(restaurada.getTotalIntervencion()).isEqualByComparingTo("50.00");
    }

    @Test
    void reconstruyeCuentaDesdeHistoricoCuandoNoHaySnapshotDisponible() throws Exception {
        GmHabitacion disponible = new GmHabitacion(102L, "Habitacion 102");
        disponible.setEstado(GmHabitacion.Estado.DISPONIBLE);

        GmHabitacionService service = initServiceWithRooms(disponible);

        GmResumenHistorico historico = new GmResumenHistorico();
        historico.setHabitacionId(102L);
        historico.setHabitacionNombre("Habitacion 102");
        historico.setPacienteNombre("Mario Perez");
        historico.setPacienteEdad(50);
        historico.setDiagnostico("Dengue");
        historico.setPlanTratamiento("Hidratacion");
        historico.setFarmaciaDetalleJson("""
                [{"nombre":"Paracetamol","presentacion":"Tableta","origen":"EXTERNA","precioUnitario":8.5,"cantidad":2,"subtotal":17.0,"usuarioRegistro":"enfermera.original"}]
                """);
        historico.setInsumosDetalleJson("""
                [{"nombre":"Guantes","presentacion":"Caja","precioUnitario":12.0,"cantidad":1,"subtotal":12.0,"usuarioRegistro":"enfermero.insumos"}]
                """);
        historico.setLaboratoriosDetalleJson("""
                [{"nombre":"Hemograma","presentacion":"Perfil","precioUnitario":35.0,"cantidad":1,"subtotal":35.0}]
                """);
        historico.setHonorariosDetalleJson("""
                [{"doctorId":9,"doctorNombre":"Dr. Ruiz","cargo":"Internista","origen":"MANUAL","monto":120.0}]
                """);
        historico.setTotalFarmacia(new BigDecimal("17.00"));
        historico.setTotalInsumos(new BigDecimal("12.00"));
        historico.setTotalLaboratorios(new BigDecimal("35.00"));
        historico.setTotalHonorarios(new BigDecimal("120.00"));
        historico.setTotalGeneral(new BigDecimal("184.00"));

        service.restaurarCuentaFinalizada(historico);

        GmHabitacion restaurada = service.getOrThrow(102L);
        assertThat(restaurada.getEstado()).isEqualTo(GmHabitacion.Estado.OCUPADA);
        assertThat(restaurada.getPacienteNombre()).isEqualTo("Mario Perez");
        assertThat(restaurada.getPlanTratamiento()).isEqualTo("Hidratacion");
        assertThat(restaurada.getGastosFarmacia().getFirst().getUsuarioRegistro()).isEqualTo("enfermera.original");
        assertThat(restaurada.getCargosExtras()).filteredOn(cargo -> cargo.getNombre().equals("Guantes"))
                .extracting(GmHabitacion.CargoExtra::getUsuarioRegistro).containsExactly("enfermero.insumos");
        assertThat(restaurada.getCuentaActivaUuid()).isNotBlank();
        assertThat(restaurada.getFechaHoraEgreso()).isNull();
        assertThat(restaurada.getGastosFarmacia()).hasSize(1);
        assertThat(restaurada.getHonorariosMedicos()).hasSize(1);
        assertThat(restaurada.getInsumosAgregados()).hasSize(1);
        assertThat(restaurada.getLaboratoriosAgregados()).hasSize(1);
        assertThat(restaurada.getTotalIntervencion()).isEqualByComparingTo("184.00");
    }

    @Test
    void rechazaRestauracionSiLaHabitacionNoEstaDisponible() throws Exception {
        GmHabitacion ocupada = new GmHabitacion(103L, "Habitacion 103");
        ocupada.setEstado(GmHabitacion.Estado.OCUPADA);
        ocupada.setPacienteNombre("Paciente Actual");

        GmHabitacionService service = initServiceWithRooms(ocupada);

        GmResumenHistorico historico = new GmResumenHistorico();
        historico.setHabitacionId(103L);
        historico.setHabitacionNombre("Habitacion 103");
        historico.setPacienteNombre("Paciente Anterior");

        assertThatThrownBy(() -> service.restaurarCuentaFinalizada(historico))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no esta disponible");
    }

    private GmHabitacionService initServiceWithRooms(GmHabitacion... habitaciones) throws Exception {
        when(storeRepo.findAll()).thenReturn(buildStores(habitaciones));
        GmHabitacionService service = new GmHabitacionService(
                farmaciaInternaService,
                storeRepo,
                calProcedimientoRepository,
                objectMapper,
                medicamentoRepository,
                inventarioEnfermeriaItemRepository,
                inventarioSalaOperacionesRepository,
                inventarioFisicoHijoService
        );
        service.initFromDb();
        return service;
    }

    private List<GmHabitacionStore> buildStores(GmHabitacion... habitaciones) throws Exception {
        java.util.ArrayList<GmHabitacionStore> rows = new java.util.ArrayList<>();
        for (GmHabitacion habitacion : habitaciones) {
            habitacion.recalcularTotales();
            GmHabitacionStore row = new GmHabitacionStore();
            row.setId(habitacion.getId());
            row.setPayloadJson(objectMapper.writeValueAsString(habitacion));
            rows.add(row);
        }
        return rows;
    }
}
