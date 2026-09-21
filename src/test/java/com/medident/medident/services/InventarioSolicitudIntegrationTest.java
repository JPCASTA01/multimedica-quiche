package com.medident.medident.services;

import com.medident.medident.model.*;
import com.medident.medident.model.InventarioSolicitud.*;
import com.medident.medident.repositories.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.*;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(showSql = false, properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.open-in-view=false", "spring.sql.init.mode=never"
})
@Import({InventarioSolicitudService.class, InventarioRequerimientoService.class, InventarioPadreHijoService.class,
    InventarioFisicoHijoService.class, InventarioHistorialService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class InventarioSolicitudIntegrationTest {
    @Autowired InventarioSolicitudService service;
    @Autowired InventarioRequerimientoService envios;
    @Autowired InventarioHistorialService historial;
    @Autowired InventarioSolicitudRepository solicitudes;
    @Autowired InventarioRequerimientoRepository requerimientos;
    @Autowired MedicamentoRepository medicamentos;
    @Autowired ClinicaRepository clinicas;
    @Autowired InventarioFisicoHijoItemRepository hijos;
    @Autowired JdbcTemplate jdbc;
    Clinica clinica;
    Usuario admin;
    Long medicamento;
    @BeforeEach void setup() {
        clinica = clinicas.saveAndFlush(new Clinica("Prueba solicitudes " + UUID.randomUUID(), "Quiché", "000"));
        admin = usuario("aprobador", "ADMIN", Set.of());
        var m = new Medicamento(); m.setClinica(clinica); m.setNombre("Medicamento de prueba");
        m.setPresentacion("Unidad"); m.setTipoFarmacia(TipoFarmacia.INTERNA); m.setStockActual(100); m.setStockMinimo(0);
        medicamento = medicamentos.saveAndFlush(m).getId();
    }
    Usuario usuario(String name, String rol, Set<ModuloSistema> permisos) {
        var u = new Usuario(); u.setClinica(clinica); u.setUsername(name); u.setRol(rol); u.setModulosHabilitados(permisos); return u;
    }
    Long solicitar(String scope, int qty) {
        return service.crear(admin, scope, null, "Encargada", List.of(medicamento), List.of(qty), UUID.randomUUID().toString());
    }
    Long aceptar(String scope, int qty) {
        Long id = solicitar(scope, qty); service.aprobar(admin, id, List.of(medicamento), List.of(qty));
        return service.detalle(admin, "general", id).requerimientoId();
    }
    Long retornar(String scope, Long r, int qty) {
        return service.crear(admin, scope, r, "", List.of(medicamento), List.of(qty), UUID.randomUUID().toString());
    }
    int stock() { return medicamentos.findById(medicamento).orElseThrow().getStockActual(); }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void cicloCompletoConDevolucionUnicaYRequerimientoIntegrado(String scope) {
        Long id = solicitar(scope, 10);
        assertThat(stock()).isEqualTo(100);
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isEqualTo(1);
        assertThat(historial.listar(admin, scope, 1).getContent().getFirst().estado()).isEqualTo("PENDIENTE");
        service.aprobar(admin, id, List.of(medicamento), List.of(12));
        var s = service.detalle(admin, "general", id);
        assertThat(s.items().getFirst().solicitada()).isEqualTo(10);
        assertThat(s.items().getFirst().aprobada()).isEqualTo(12);
        assertThat(service.listar(admin, scope, 1).getContent()).extracting(InventarioSolicitudService.Detalle::estado)
                .contains(Estado.APROBADA);
        assertThat(service.listar(admin, "general", 1).getTotalElements()).isZero();
        assertThat(stock()).isEqualTo(88);
        Long r = s.requerimientoId();
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isEqualTo(1);
        assertThat(historial.listar(admin, scope, 1).getContent().getFirst().solicitudId()).isEqualTo(id);
        assertThat(service.recibido(admin, scope, r).puedeRetornar()).isTrue();
        Long devolucion = retornar(scope, r, 4);
        assertThat(service.recibido(admin, scope, r).puedeRetornar()).isFalse();
        assertThatThrownBy(() -> retornar(scope, r, 1)).hasMessageContaining("pendiente o aprobada");
        assertThat(stock()).isEqualTo(88);
        assertThat(service.recibido(admin, scope, r).items().getFirst().saldo()).isEqualTo(8);
        assertThatThrownBy(() -> retornar(scope, r, 9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> envios.editar(clinica.getId(), r, List.of(medicamento), List.of(11), admin)).hasMessageContaining("devoluciones");
        service.aprobar(admin, devolucion, List.of(medicamento), List.of(3));
        assertThat(stock()).isEqualTo(91);
        assertThatThrownBy(() -> retornar(scope, r, 2)).hasMessageContaining("pendiente o aprobada");
        assertThat(stock()).isEqualTo(91);
        assertThat(service.devoluciones(admin, scope, r)).hasSize(1);
        assertThat(service.recibido(admin, scope, r).puedeRetornar()).isFalse();
        var h = historial.listar(admin, scope, 1);
        assertThat(h.getTotalElements()).isEqualTo(2);
        var fila = h.getContent().stream().filter(InventarioHistorialService.Fila::requerimiento).findFirst().orElseThrow();
        assertThat(fila.devoluciones()).isTrue();
        assertThat(fila.usernameEnvio()).isEqualTo("aprobador");
        assertThat(service.recibido(admin, scope, r).items().getFirst().saldo()).isEqualTo(9);
        assertThatThrownBy(() -> envios.eliminar(clinica.getId(), r, admin)).hasMessageContaining("devoluciones");
    }

    @Test void rechazoLiberaSaldoYConservaMotivoSinMoverStock() {
        Long r = aceptar("carrito-rojo", 10), d = retornar("carrito-rojo", r, 8);
        assertThatThrownBy(() -> service.rechazar(admin, d, " ")).hasMessageContaining("motivo");
        service.rechazar(admin, d, "No corresponde");
        assertThat(stock()).isEqualTo(90);
        assertThat(service.recibido(admin, "carrito-rojo", r).items().getFirst().saldo()).isEqualTo(10);
        assertThat(service.listar(admin, "carrito-rojo", 1).getContent().getFirst().motivo()).isEqualTo("No corresponde");
        assertThat(historial.listar(admin, "carrito-rojo", 1).getContent().getFirst().devoluciones()).isFalse();
        assertThat(service.recibido(admin, "carrito-rojo", r).puedeRetornar()).isTrue();
        envios.editar(clinica.getId(), r, List.of(medicamento), List.of(9), admin);
        assertThat(stock()).isEqualTo(91);
        assertThat(retornar("carrito-rojo", r, 2)).isNotNull();
    }

    @Test void stockInsuficienteDejaPendienteYSinMovimiento() {
        Long id = solicitar("enfermeria", 150);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento), List.of(150))).hasMessageContaining("Stock insuficiente");
        assertThat(service.detalle(admin, "general", id).estado()).isEqualTo(Estado.PENDIENTE);
        assertThat(stock()).isEqualTo(100);
        service.aprobar(admin, id, List.of(medicamento), List.of(5));
        assertThat(stock()).isEqualTo(95);
    }

    @Test void devolucionSinStockDisponibleNoSeAprueba() {
        Long r = aceptar("carrito-rojo", 10), d = retornar("carrito-rojo", r, 8);
        var hijo = hijos.findByParentMedicamento_IdAndClinica_IdAndTipo(medicamento, clinica.getId(), TipoInventarioFisicoHijo.CARRITO_ROJO).orElseThrow();
        hijo.setStockActual(2); hijos.saveAndFlush(hijo);
        assertThatThrownBy(() -> service.aprobar(admin, d, List.of(medicamento), List.of(8))).isInstanceOf(IllegalArgumentException.class);
        assertThat(service.detalle(admin, "general", d).estado()).isEqualTo(Estado.PENDIENTE);
        assertThat(stock()).isEqualTo(90);
    }

    @Test void idempotenciaAntesYDespuesDeAprobar() {
        String key = UUID.randomUUID().toString();
        Long id = service.crear(admin,"enfermeria",null,"Encargada",List.of(medicamento),List.of(3),key);
        assertThat(service.crear(admin,"enfermeria",null,"Encargada",List.of(medicamento),List.of(3),key)).isEqualTo(id);
        service.aprobar(admin,id,List.of(medicamento),List.of(3));
        assertThat(service.crear(admin,"enfermeria",null,"Encargada",List.of(medicamento),List.of(3),key)).isEqualTo(id);
        assertThatThrownBy(() -> service.aprobar(admin,id,List.of(medicamento),List.of(3))).hasMessageContaining("respondida");
        assertThat(stock()).isEqualTo(97);
    }

    @Test void permisosClinicaDestinoYFarmaciaPublica() {
        var enf = usuario("enfermera","ENFERMERA",Set.of(ModuloSistema.INV_ENFERMERIA));
        Long id = service.crear(enf,"enfermeria",null,"Encargada",List.of(medicamento),List.of(2),UUID.randomUUID().toString());
        assertThatThrownBy(() -> service.aprobar(enf,id,List.of(medicamento),List.of(2))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listar(enf,"general",1)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listar(enf,"publico",1)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.detalle(admin,"carrito-rojo",id)).isInstanceOf(AccessDeniedException.class);
        var otro = usuario("otro","ADMIN",Set.of()); var c = clinicas.saveAndFlush(new Clinica("Otra", "", "")); otro.setClinica(c);
        assertThatThrownBy(() -> service.detalle(otro,"general",id)).isInstanceOf(IllegalArgumentException.class);
        var general = usuario("farmacia","SECRETARIA",Set.of(ModuloSistema.INV_FARMACIA_INTERNA));
        service.aprobar(general,id,List.of(medicamento),List.of(2));
        var fila = historial.listar(general,"general",1).getContent().getFirst();
        assertThat(fila.usernameEnvio()).isEqualTo("farmacia");
        assertThat(service.recibido(enf,"enfermeria",fila.requerimientoNumero()).solicitante()).isEqualTo("enfermera");
    }

    @Test void paginasDe25SinLineasAdicionalesYRegistrosAntiguos() {
        assertThat(historial.listar(admin,"general",1).getTotalElements()).isZero();
        for (int i=0;i<26;i++) {
            envios.crear(clinica.getId(),HistorialEnvioInventarioDestino.CARRITO_ROJO,"Persona",
                List.of(medicamento),List.of(1),UUID.randomUUID().toString(),admin);
            if (i==24) assertThat(historial.listar(admin,"carrito-rojo",1).hasNext()).isFalse();
        }
        assertThat(historial.listar(admin,"general",1).getContent()).hasSize(25);
        var segunda = historial.listar(admin,"carrito-rojo",2);
        assertThat(segunda.getContent()).hasSize(1);
        assertThat(historial.listar(admin,"carrito-rojo",500).getNumber()).isEqualTo(1);
        assertThat(historial.listar(admin,"enfermeria",1).getTotalElements()).isZero();
        Long r = segunda.getContent().getFirst().requerimientoNumero(), d = retornar("carrito-rojo",r,1);
        service.aprobar(admin,d,List.of(medicamento),List.of(1));
        assertThat(historial.listar(admin,"general",2).getTotalElements()).isEqualTo(27);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void ocultarRechazoSoloEnHijoSinBorrarDatos(String scope) {
        Long id = solicitar(scope, 3);
        assertThatThrownBy(() -> service.ocultar(admin, scope, id)).hasMessageContaining("rechazadas");
        service.rechazar(admin, id, "Motivo que debe conservarse");
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isEqualTo(1);
        assertThatThrownBy(() -> service.ocultar(admin, "general", id)).isInstanceOf(AccessDeniedException.class);
        String otroScope = scope.equals("enfermeria") ? "carrito-rojo" : "enfermeria";
        assertThatThrownBy(() -> service.ocultar(admin, otroScope, id)).isInstanceOf(AccessDeniedException.class);
        var sinPermiso = usuario("sin-permiso", "ENFERMERA", Set.of());
        assertThatThrownBy(() -> service.ocultar(sinPermiso, scope, id)).isInstanceOf(AccessDeniedException.class);
        var otraClinica = usuario("otro", "ADMIN", Set.of());
        otraClinica.setClinica(clinicas.saveAndFlush(new Clinica("Otra", "", "")));
        assertThatThrownBy(() -> service.ocultar(otraClinica, scope, id)).hasMessageContaining("no encontrada");
        service.ocultar(admin, scope, id);
        service.ocultar(admin, scope, id);
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isZero();
        assertThat(service.listar(admin, scope, 1).getTotalElements()).isZero();
        assertThatThrownBy(() -> service.detalle(admin, scope, id)).hasMessageContaining("no encontrada");
        assertThat(historial.listar(admin, "general", 1).getTotalElements()).isEqualTo(1);
        assertThat(service.detalle(admin, "general", id).motivo()).isEqualTo("Motivo que debe conservarse");
        assertThat(service.detalle(admin, "general", id).items()).hasSize(1);
        assertThat(stock()).isEqualTo(100);
    }

    @Test void ocultarDevolucionRechazadaConservaRequerimientoYPermiteReintentar() {
        Long r = aceptar("enfermeria", 10), d = retornar("enfermeria", r, 4);
        service.rechazar(admin, d, "Revisar cantidades");
        service.ocultar(admin, "enfermeria", d);
        assertThat(historial.listar(admin, "enfermeria", 1).getContent()).hasSize(1)
                .allMatch(InventarioHistorialService.Fila::requerimiento);
        assertThat(historial.listar(admin, "general", 1).getTotalElements()).isEqualTo(2);
        assertThat(service.recibido(admin, "enfermeria", r).puedeRetornar()).isTrue();
        Long nueva = retornar("enfermeria", r, 2);
        service.aprobar(admin, nueva, List.of(medicamento), List.of(2));
        assertThatThrownBy(() -> service.ocultar(admin, "enfermeria", nueva)).hasMessageContaining("rechazadas");
        assertThat(stock()).isEqualTo(92);
    }

    @Test void creacionesSimultaneasDeDevolucionSoloCreanUnaSolicitud() throws Exception {
        Long r = aceptar("carrito-rojo", 10);
        assertThat(carrera(() -> retornar("carrito-rojo", r, 2))).containsExactlyInAnyOrder(true, false);
        assertThat(historial.listar(admin, "carrito-rojo", 1).getTotalElements()).isEqualTo(2);
        assertThat(stock()).isEqualTo(90);
    }

    @Test void devolucionIdempotenteAntesYDespuesDeAprobacion() {
        Long r = aceptar("enfermeria", 10);
        String key = UUID.randomUUID().toString();
        Long d = service.crear(admin, "enfermeria", r, "", List.of(medicamento), List.of(3), key);
        assertThat(service.crear(admin, "enfermeria", r, "", List.of(medicamento), List.of(3), key)).isEqualTo(d);
        service.aprobar(admin, d, List.of(medicamento), List.of(3));
        assertThat(service.crear(admin, "enfermeria", r, "", List.of(medicamento), List.of(3), key)).isEqualTo(d);
        assertThat(stock()).isEqualTo(93);
    }

    @Test void pendientesAntiguasSoloPermitenUnaAprobacionYSeConservanDevolucionesHistoricas() {
        Long r = aceptar("carrito-rojo", 10), primera = retornar("carrito-rojo", r, 2);
        Long antigua = solicitar("carrito-rojo", 2);
        jdbc.update("UPDATE inventario_solicitud SET tipo='DEVOLUCION', requerimiento_id=? WHERE id=?", r, antigua);
        service.aprobar(admin, primera, List.of(medicamento), List.of(2));
        assertThatThrownBy(() -> service.aprobar(admin, antigua, List.of(medicamento), List.of(2)))
                .hasMessageContaining("ya tiene una devolución aprobada");
        assertThat(stock()).isEqualTo(92);
        service.rechazar(admin, antigua, "Ya existe una devolución aprobada");
        assertThat(service.detalle(admin, "general", antigua).estado()).isEqualTo(Estado.RECHAZADA);
        // Represent a second return approved before this rule existed; preserve it without replaying stock.
        jdbc.update("UPDATE inventario_solicitud SET estado='APROBADA' WHERE id=?", antigua);
        jdbc.update("UPDATE inventario_solicitud_item SET cantidad_aprobada=2 WHERE solicitud_id=?", antigua);
        assertThat(service.devoluciones(admin, "carrito-rojo", r)).hasSize(2);
        assertThat(service.recibido(admin, "carrito-rojo", r).items().getFirst().devuelta()).isEqualTo(4);
        assertThatThrownBy(() -> retornar("carrito-rojo", r, 1)).hasMessageContaining("pendiente o aprobada");
    }

    @Test void aprobacionesSimultaneasMuevenUnaSolaVez() throws Exception {
        Long id = solicitar("carrito-rojo",7);
        assertThat(carrera(() -> service.aprobar(admin,id,List.of(medicamento),List.of(7)))).containsExactlyInAnyOrder(true,false);
        assertThat(stock()).isEqualTo(93);
        Long r = service.detalle(admin,"general",id).requerimientoId(), d = retornar("carrito-rojo",r,3);
        assertThat(carrera(() -> service.aprobar(admin,d,List.of(medicamento),List.of(3)))).containsExactlyInAnyOrder(true,false);
        assertThat(stock()).isEqualTo(96);
    }
    List<Boolean> carrera(Runnable action) throws Exception {
        var latch = new CountDownLatch(1); var executor = Executors.newFixedThreadPool(2);
        Callable<Boolean> task = () -> { latch.await(5,TimeUnit.SECONDS); try { action.run(); return true; } catch (RuntimeException ex) { return false; } };
        try {
            var a = executor.submit(task); var b = executor.submit(task); latch.countDown();
            return List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));
        } finally { executor.shutdownNow(); }
    }
}
