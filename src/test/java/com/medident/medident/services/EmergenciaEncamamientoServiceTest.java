package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmergenciaEncamamientoServiceTest {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final EmHabitacionStoreRepository emStore = mock(EmHabitacionStoreRepository.class);
    private final GmHabitacionStoreRepository gmStore = mock(GmHabitacionStoreRepository.class);
    private final MedicamentoRepository medicamentos = mock(MedicamentoRepository.class);
    private final InventarioEnfermeriaItemRepository enfermeria = mock(InventarioEnfermeriaItemRepository.class);
    private final InventarioSalaOperacionesRepository sala = mock(InventarioSalaOperacionesRepository.class);
    private final InventarioFisicoHijoService hijos = mock(InventarioFisicoHijoService.class);
    private final GmFarmaciaInternaService farmacia = mock(GmFarmaciaInternaService.class);
    private EmbeddedDatabase database;
    private JdbcTemplate jdbc;
    private EmergenciaHabitacionService em;
    private GmHabitacionService gm;
    private EmergenciaEncamamientoService traslado;

    @BeforeEach
    void preparar() throws Exception {
        database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        jdbc = new JdbcTemplate(database);
        jdbc.execute("create table cuentas (modulo varchar(2), id bigint, payload clob, primary key(modulo,id))");
        em = new EmergenciaHabitacionService(emStore, mapper, medicamentos, enfermeria, farmacia, sala, hijos);
        gm = new GmHabitacionService(farmacia, gmStore, mock(CalProcedimientoRepository.class), mapper,
                medicamentos, enfermeria, sala, hijos);
        when(gmStore.save(any())).thenAnswer(call -> {
            GmHabitacionStore row = call.getArgument(0);
            guardar("GM", row.getId(), row.getPayloadJson());
            return row;
        });
        when(emStore.findById(any())).thenAnswer(call -> {
            Long id = call.getArgument(0);
            EmHabitacionStore row = new EmHabitacionStore();
            row.setId(id);
            row.setPayloadJson(payload("EM", id));
            return Optional.of(row);
        });
        when(emStore.saveAndFlush(any())).thenAnswer(call -> {
            EmHabitacionStore row = call.getArgument(0);
            guardar("EM", row.getId(), row.getPayloadJson());
            return row;
        });
        gm.crear("Destino", true);
        EmHabitacion origen = new EmHabitacion();
        origen.setId(1003L);
        origen.setNumeroHabitacion(1);
        origen.setNombre("Emergencia No.1");
        origen.setEstado(EmHabitacion.Estado.OCUPADA);
        origen.setPacienteNombres("Paciente");
        origen.setPacienteApellidos("Prueba Traslado");
        origen.setDoctorAsignado("Doctora Prueba");
        origen.setDiagnostico("Diagnóstico de prueba");
        origen.setPlanTratamiento("Plan de prueba");
        origen.setNotaImportante("Nota que debe viajar");
        origen.setNotaImportanteFecha(LocalDateTime.of(2026,9,25,8,0));
        origen.setFechaHoraIngreso(LocalDateTime.of(2026,9,25,7,0));
        long id = 10;
        for (String inventario : List.of("ENFERMERIA", "INTERNA", "EXTERNA", "SALA_OPERACIONES",
                "USO_PACIENTE_INTERNO", "CARRITO_ROJO")) {
            EmGastoFarmaciaItem item = new EmGastoFarmaciaItem();
            item.setId(id++);
            item.setMedicamentoId(id);
            item.setNombre(inventario);
            item.setOrigen(inventario);
            item.setCantidad(2);
            item.setPrecioUnitario(BigDecimal.TEN);
            item.setFechaAgregado(origen.getFechaHoraIngreso());
            item.setUsuarioRegistro("enfermeria.prueba");
            origen.getGastosFarmacia().add(item);
        }
        origen.agregarCargoExtra(80L, EmHabitacion.TipoCargoExtra.INSUMO, "Insumo", "Detalle", 2, BigDecimal.TEN);
        origen.agregarCargoExtra(81L, EmHabitacion.TipoCargoExtra.LABORATORIO, "Laboratorio", "Detalle", 1, BigDecimal.TEN);
        EmHonorarioMedicoItem honorario = new EmHonorarioMedicoItem();
        honorario.setId(90L);
        honorario.setDoctorId(1L);
        honorario.setDoctorNombre("Doctora Prueba");
        honorario.setMonto(BigDecimal.TEN);
        honorario.setFechaAgregado(origen.getFechaHoraIngreso());
        origen.getHonorariosMedicos().add(honorario);
        origen.recalcularTotales();
        em.restaurarEnMemoriaTrasRollback(origen);
        guardar("EM", 1003L, mapper.writeValueAsString(origen));
        traslado = new EmergenciaEncamamientoService(em, gm, mapper, new DataSourceTransactionManager(database));
    }

    @AfterEach
    void cerrar() { database.shutdown(); }

    @Test
    void mueveTodaLaCuentaYLiberaOrigenSinTocarNingunInventario() throws Exception {
        EmHabitacion anterior = traslado.trasladar(1003L, 101L);
        GmHabitacion destino = gm.getOrThrow(101L);
        EmHabitacion origen = em.getOrThrow(1003L);
        assertThat(origen.getEstado()).isEqualTo(EmHabitacion.Estado.DISPONIBLE);
        assertThat(origen.getPacienteNombre()).isNull();
        assertThat(origen.getGastosFarmacia()).isEmpty();
        assertThat(origen.getHonorariosMedicos()).isEmpty();
        assertThat(origen.getCargosExtras()).isEmpty();
        assertThat(origen.getTotalCuenta()).isZero();
        assertThat(destino.getPacienteNombres()).isEqualTo(anterior.getPacienteNombres());
        assertThat(destino.getPacienteApellidos()).isEqualTo(anterior.getPacienteApellidos());
        assertThat(destino.getDoctorAsignado()).isEqualTo(anterior.getDoctorAsignado());
        assertThat(destino.getTituloProcedimiento()).isEqualTo(anterior.getDiagnostico());
        assertThat(destino.getPlanTratamiento()).isEqualTo(anterior.getPlanTratamiento());
        assertThat(destino.getNotaImportante()).isEqualTo(anterior.getNotaImportante());
        assertThat(destino.getNotaImportanteFecha()).isEqualTo(anterior.getNotaImportanteFecha());
        assertThat(destino.getFechaHoraIngreso()).isEqualTo(anterior.getFechaHoraIngreso());
        assertThat(destino.getGastosFarmacia()).hasSize(6).allSatisfy(item -> {
            assertThat(item.getUsuarioRegistro()).isEqualTo("enfermeria.prueba");
            assertThat(item.getFechaAgregado()).isEqualTo(anterior.getFechaHoraIngreso());
        });
        assertThat(destino.getCargosExtras()).hasSize(2);
        assertThat(destino.getHonorariosMedicos()).hasSize(1);
        assertThat(destino.getTotalCuenta()).isEqualByComparingTo(anterior.getTotalCuenta());
        assertThat(mapper.readTree(payload("EM", 1003L)).get("estado").asText()).isEqualTo("DISPONIBLE");
        assertThat(mapper.readTree(payload("GM", 101L)).get("estado").asText()).isEqualTo("OCUPADA");
        verifyNoInteractions(medicamentos, enfermeria, sala, hijos, farmacia);
    }

    @Test
    void falloAlLiberarOrigenRevierteAmbasFilasYAmbosMapas() {
        String emAntes = payload("EM", 1003L), gmAntes = payload("GM", 101L);
        doThrow(new IllegalStateException("Fallo de disco simulado")).when(emStore).saveAndFlush(any());
        assertThatThrownBy(() -> traslado.trasladar(1003L,101L)).isInstanceOf(IllegalStateException.class);
        assertThat(payload("EM",1003L)).isEqualTo(emAntes);
        assertThat(payload("GM",101L)).isEqualTo(gmAntes);
        assertThat(em.getOrThrow(1003L).getEstado()).isEqualTo(EmHabitacion.Estado.OCUPADA);
        assertThat(em.getOrThrow(1003L).getGastosFarmacia()).hasSize(6);
        assertThat(gm.getOrThrow(101L).getEstado()).isEqualTo(GmHabitacion.Estado.DISPONIBLE);
        assertThat(gm.getOrThrow(101L).getGastosFarmacia()).isEmpty();
    }

    @Test
    void falloAlGuardarDestinoNoLimpiaOrigen() {
        doThrow(new IllegalStateException("Destino no guardado")).when(gmStore).save(any());
        assertThatThrownBy(() -> traslado.trasladar(1003L,101L)).isInstanceOf(RuntimeException.class);
        assertThat(em.getOrThrow(1003L).getGastosFarmacia()).hasSize(6);
        assertThat(gm.getOrThrow(101L).getPacienteNombre()).isNull();
        verify(emStore, never()).saveAndFlush(any());
    }

    @Test
    void falloEnCommitRestauraPersistenciaYMemoria() {
        DataSourceTransactionManager manager = new DataSourceTransactionManager(database) {
            @Override
            protected void doCommit(org.springframework.transaction.support.DefaultTransactionStatus status) {
                throw new org.springframework.transaction.TransactionSystemException("Commit fallido");
            }
        };
        manager.setRollbackOnCommitFailure(true);
        traslado = new EmergenciaEncamamientoService(em, gm, mapper, manager);
        String emAntes = payload("EM",1003L), gmAntes = payload("GM",101L);
        assertThatThrownBy(() -> traslado.trasladar(1003L,101L)).isInstanceOf(RuntimeException.class);
        assertThat(payload("EM",1003L)).isEqualTo(emAntes);
        assertThat(payload("GM",101L)).isEqualTo(gmAntes);
        assertThat(em.getOrThrow(1003L).getGastosFarmacia()).hasSize(6);
        assertThat(gm.getOrThrow(101L).getGastosFarmacia()).isEmpty();
    }

    @Test
    void enviosSimultaneosSoloTrasladanUnaVez() throws Exception {
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var inicio = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> accion = () -> {
                inicio.await();
                try { traslado.trasladar(1003L,101L); return true; }
                catch (IllegalStateException ex) { return false; }
            };
            var primero = executor.submit(accion);
            var segundo = executor.submit(accion);
            inicio.countDown();
            assertThat(List.of(primero.get(10,java.util.concurrent.TimeUnit.SECONDS),
                    segundo.get(10,java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder(true,false);
            assertThat(gm.getOrThrow(101L).getGastosFarmacia()).hasSize(6);
        }
    }

    @Test
    void dobleEnvioNoDuplicaLaCuenta() {
        traslado.trasladar(1003L,101L);
        assertThatThrownBy(() -> traslado.trasladar(1003L,101L)).isInstanceOf(IllegalStateException.class);
        assertThat(gm.getOrThrow(101L).getGastosFarmacia()).hasSize(6);
    }

    @Test
    void rechazaDestinoOcupadoSinCambiarOrigen() {
        gm.getOrThrow(101L).setEstado(GmHabitacion.Estado.OCUPADA);
        assertThatThrownBy(() -> traslado.trasladar(1003L,101L)).isInstanceOf(IllegalStateException.class);
        assertThat(em.getOrThrow(1003L).getGastosFarmacia()).hasSize(6);
        verify(emStore, never()).saveAndFlush(any());
    }

    @Test
    void disponiblesSeOrdenanPorCorrelativoAunqueIdsYAliasNoCoincidan() {
        gm.crear("Emergencia", false);
        gm.crear("CLINICA", false);
        gm.crear("Ocupada", false);
        gm.getOrThrow(101L).setNumeroHabitacion(10);
        gm.getOrThrow(102L).setNumeroHabitacion(2);
        gm.getOrThrow(103L).setNumeroHabitacion(4);
        gm.getOrThrow(104L).setEstado(GmHabitacion.Estado.OCUPADA);
        assertThat(gm.listarDisponibles()).extracting(GmHabitacion::getNumeroHabitacion).containsExactly(2,4,10);
    }

    private void guardar(String modulo, Long id, String json) {
        jdbc.update("merge into cuentas (modulo,id,payload) key(modulo,id) values (?,?,?)", modulo,id,json);
    }

    private String payload(String modulo, Long id) {
        return jdbc.queryForObject("select payload from cuentas where modulo=? and id=?", String.class,modulo,id);
    }
}
