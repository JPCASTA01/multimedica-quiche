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
    @Autowired InventarioPadreHijoService movimientos;
    @Autowired HistorialEnvioInventarioRepository enviosIndividuales;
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
    void enviarIndividualDosVecesMueveAmbasUnidadesYGuardaAmbosHistoriales(String scope) {
        var parent = medicamentos.findById(medicamento).orElseThrow();
        parent.setStockActual(2); medicamentos.saveAndFlush(parent);
        var destino = InventarioSolicitudAccess.destino(scope);
        for (int n = 1; n <= 2; n++) {
            var envio = movimientos.enviarDesdeInterna(clinica.getId(), medicamento, 1, destino, "Encargada", admin);
            assertThat(enviosIndividuales.findById(envio.getId())).isPresent();
            assertThat(stock()).isEqualTo(2 - n);
            assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(n);
        }
        assertThatThrownBy(() -> movimientos.enviarDesdeInterna(clinica.getId(), medicamento, 1, destino, "Encargada", admin))
                .hasMessageContaining("Stock insuficiente");
        assertThat(enviosIndividuales.findByClinica_IdOrderByFechaEnvioDescIdDesc(clinica.getId())).hasSize(2);
        assertThat(stock()).isZero();
    }

    Long devolverLibre(String scope, int cantidad, String key) {
        return service.crear(admin, scope, null, "Encargada", List.of(medicamento), List.of(cantidad), key, Tipo.DEVOLUCION);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void nuevoRequerimientoValidaStockSinReservarYDescuentaSoloAlAprobar(String scope) {
        String key = UUID.randomUUID().toString();
        assertThatThrownBy(() -> service.crear(admin, scope, null, "Encargada", List.of(medicamento),
                List.of(101), key)).hasMessageContaining("Stock insuficiente").hasMessageContaining("disponible: 100");
        assertThat(solicitudes.findByIdempotencyKey(key)).isEmpty();
        assertThat(stock()).isEqualTo(100);
        Long id = solicitar(scope, 10);
        assertThat(stock()).isEqualTo(100);
        service.aprobar(admin, id, List.of(medicamento), List.of(10));
        assertThat(stock()).isEqualTo(90);
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(10);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento), List.of(10))).hasMessageContaining("respondida");
        assertThat(stock()).isEqualTo(90);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void nuevoRequerimientoRevalidaStockAlAprobarSinMovimientoParcial(String scope) {
        Long id = solicitar(scope, 10);
        aceptar(scope, 95);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento), List.of(10)))
                .hasMessageContaining("Stock insuficiente");
        assertThat(stock()).isEqualTo(5);
        assertThat(service.detalle(admin, scope, id).estado()).isEqualTo(Estado.PENDIENTE);
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(95);
        assertThatThrownBy(() -> solicitar(scope, 6)).hasMessageContaining("Stock insuficiente");
        aceptar(scope, 5);
        assertThatThrownBy(() -> solicitar(scope, 1)).hasMessageContaining("disponible: 0");
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void articuloAgotadoCancelaTodoElEnvioYPermiteAprobarQuitandoLaLinea(String scope) {
        var segundo = new Medicamento(); segundo.setClinica(clinica); segundo.setNombre("Segundo articulo");
        segundo.setPresentacion("Unidad"); segundo.setTipoFarmacia(TipoFarmacia.INTERNA);
        segundo.setStockActual(7); segundo.setStockMinimo(0);
        Long segundoId = medicamentos.saveAndFlush(segundo).getId();
        Long id = service.crear(admin, scope, null, "Encargada", List.of(medicamento, segundoId),
                List.of(3, 7), UUID.randomUUID().toString());
        segundo.setStockActual(0); medicamentos.saveAndFlush(segundo);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento, segundoId), List.of(3, 7)))
                .hasMessageContaining("Stock insuficiente").hasMessageContaining("Segundo articulo");
        assertThat(stock()).isEqualTo(100);
        assertThat(service.detalle(admin, scope, id).estado()).isEqualTo(Estado.PENDIENTE);
        assertThat(service.detalle(admin, scope, id).requerimientoId()).isNull();
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION)).isEmpty();
        service.aprobar(admin, id, List.of(medicamento), List.of(3));
        assertThat(stock()).isEqualTo(97);
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(3);
        assertThat(service.detalle(admin, scope, id).items()).filteredOn(i -> i.medicamentoId().equals(segundoId))
                .allMatch(i -> i.aprobada() == 0);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void devolucionIndependienteUsaStockHijoYConservaHistorial(String scope) {
        Long r = aceptar(scope, 10);
        var catalogo = service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION);
        assertThat(catalogo).hasSize(1);
        assertThat(catalogo.getFirst().id()).isEqualTo(medicamento);
        assertThat(catalogo.getFirst().stockActual()).isEqualTo(10);
        assertThat(service.catalogo(admin, scope, "Medicamento").getFirst().stockActual()).isEqualTo(90);
        assertThatThrownBy(() -> devolverLibre(scope, 11, UUID.randomUUID().toString())).isInstanceOf(IllegalArgumentException.class);
        String key = UUID.randomUUID().toString();
        Long id = devolverLibre(scope, 8, key);
        assertThat(devolverLibre(scope, 8, key)).isEqualTo(id);
        assertThat(stock()).isEqualTo(90);
        assertThat(service.detalle(admin, scope, id).requerimientoId()).isNull();
        assertThat(service.listar(admin, "general", 1).getContent()).extracting(InventarioSolicitudService.Detalle::id).contains(id);
        service.aprobar(admin, id, List.of(medicamento), List.of(6));
        assertThat(stock()).isEqualTo(96);
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(4);
        assertThat(devolverLibre(scope, 8, key)).isEqualTo(id);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento), List.of(6))).hasMessageContaining("respondida");
        assertThat(service.recibido(admin, scope, r).puedeRetornar()).isTrue();
        for (String vista : List.of(scope, "general")) {
            var fila = historial.listar(admin, vista, 1).getContent().stream().filter(f -> Objects.equals(f.solicitudId(), id)).findFirst().orElseThrow();
            assertThat(fila.requerimiento()).isFalse(); assertThat(fila.devoluciones()).isFalse();
            assertThat(fila.requerimientoNumero()).isNull(); assertThat(fila.estado()).isEqualTo("APROBADA");
        }
        Long rechazo = devolverLibre(scope, 2, UUID.randomUUID().toString());
        service.rechazar(admin, rechazo, "Revisar existencias");
        assertThat(stock()).isEqualTo(96);
        assertThat(service.detalle(admin, scope, rechazo).estado()).isEqualTo(Estado.RECHAZADA);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void devolucionesPendientesNoReservanYRevalidanStock(String scope) throws Exception {
        aceptar(scope, 10);
        Long a = devolverLibre(scope, 8, UUID.randomUUID().toString());
        Long b = devolverLibre(scope, 8, UUID.randomUUID().toString());
        service.aprobar(admin, a, List.of(medicamento), List.of(8));
        assertThatThrownBy(() -> service.aprobar(admin, b, List.of(medicamento), List.of(8))).hasMessageContaining("Stock insuficiente");
        assertThat(service.detalle(admin, scope, b).estado()).isEqualTo(Estado.PENDIENTE);
        assertThat(stock()).isEqualTo(98);
        assertThat(carrera(() -> service.aprobar(admin, b, List.of(medicamento), List.of(2)))).containsExactlyInAnyOrder(true, false);
        assertThat(stock()).isEqualTo(100);
    }

    @Test void devolucionLibreValidaPermisosClinicaYOrigen() {
        aceptar("carrito-rojo", 10);
        var sinPermiso = usuario("enfermera", "ENFERMERA", Set.of(ModuloSistema.INV_ENFERMERIA));
        assertThatThrownBy(() -> service.catalogo(sinPermiso, "carrito-rojo", "Medicamento", Tipo.DEVOLUCION)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> devolverLibre("enfermeria", 1, UUID.randomUUID().toString())).isInstanceOf(IllegalArgumentException.class);
        Long id = devolverLibre("carrito-rojo", 2, UUID.randomUUID().toString());
        assertThatThrownBy(() -> service.aprobar(sinPermiso, id, List.of(medicamento), List.of(2))).isInstanceOf(AccessDeniedException.class);
        var otro = usuario("otro", "ADMIN", Set.of());
        otro.setClinica(clinicas.saveAndFlush(new Clinica("Otra clínica", "", "")));
        assertThat(service.catalogo(otro, "carrito-rojo", "Medicamento", Tipo.DEVOLUCION)).isEmpty();
        assertThatThrownBy(() -> service.crear(otro, "carrito-rojo", null, "Persona", List.of(medicamento), List.of(1), UUID.randomUUID().toString(), Tipo.DEVOLUCION)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.detalle(admin, "enfermeria", id)).isInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void devolucionesLibresConcurrentesNoDuplicanNiSobregiranStock(String scope) throws Exception {
        aceptar(scope, 10);
        String key = UUID.randomUUID().toString();
        assertThat(carrera(() -> devolverLibre(scope, 8, key))).contains(true);
        Long primera = solicitudes.findByIdempotencyKey(key).orElseThrow().getId();
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isEqualTo(2);
        Long segunda = devolverLibre(scope, 8, UUID.randomUUID().toString());
        var ids = List.of(primera, segunda);
        var indice = new java.util.concurrent.atomic.AtomicInteger();
        assertThat(carrera(() -> service.aprobar(admin, ids.get(indice.getAndIncrement()), List.of(medicamento), List.of(8))))
                .containsExactlyInAnyOrder(true, false);
        assertThat(stock()).isEqualTo(98);
        assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(2);
    }

    @Test void devolucionLibreMultilineaFallaSinMoverNingunArticulo() {
        aceptar("carrito-rojo", 10);
        var m = new Medicamento(); m.setClinica(clinica); m.setNombre("Segundo medicamento");
        m.setTipoFarmacia(TipoFarmacia.INTERNA); m.setStockActual(30); m.setStockMinimo(0);
        Long segundo = medicamentos.saveAndFlush(m).getId();
        Long envio = service.crear(admin, "carrito-rojo", null, "Persona", List.of(segundo), List.of(5), UUID.randomUUID().toString());
        service.aprobar(admin, envio, List.of(segundo), List.of(5));
        Long id = service.crear(admin, "carrito-rojo", null, "Persona", List.of(medicamento, segundo), List.of(3, 5), UUID.randomUUID().toString(), Tipo.DEVOLUCION);
        var hijo = hijos.findByParentMedicamento_IdAndClinica_IdAndTipo(segundo, clinica.getId(), TipoInventarioFisicoHijo.CARRITO_ROJO).orElseThrow();
        hijo.setStockActual(1); hijos.saveAndFlush(hijo);
        assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento, segundo), List.of(3, 5))).hasMessageContaining("Stock insuficiente");
        assertThat(stock()).isEqualTo(90);
        assertThat(medicamentos.findById(segundo).orElseThrow().getStockActual()).isEqualTo(25);
        assertThat(service.detalle(admin, "general", id).estado()).isEqualTo(Estado.PENDIENTE);
        service.aprobar(admin, id, List.of(medicamento), List.of(3));
        assertThat(stock()).isEqualTo(93);
        assertThat(service.detalle(admin, "general", id).items()).anyMatch(i -> i.medicamentoId().equals(segundo) && i.aprobada() == 0);
    }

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

    @ParameterizedTest @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void rechazarSinMotivoPersisteSoloEnHistorialGeneralSinMoverStock(String scope) {
        Long r = aceptar(scope, 10);
        List<Long> ids = List.of(solicitar(scope, 3), retornar(scope, r, 2),
                devolverLibre(scope, 2, UUID.randomUUID().toString()));
        String[] motivos = {null, "", "   "};
        for (int n = 0; n < ids.size(); n++) {
            Long id = ids.get(n);
            service.rechazar(admin, id, motivos[n]);
            var persistida = service.detalle(admin, "general", id);
            assertThat(persistida.estado()).isEqualTo(Estado.RECHAZADA);
            assertThat(persistida.motivo()).isEmpty();
            assertThat(persistida.aprobador()).isEqualTo(admin.getUsername());
            assertThat(persistida.fechaResolucion()).isNotNull();
            assertThat(persistida.items()).allMatch(i -> i.aprobada() == null);
            assertThat(historial.listar(admin, scope, 1).getContent()).noneMatch(f -> id.equals(f.solicitudId()));
            assertThat(historial.listar(admin, "general", 1).getContent())
                    .anyMatch(f -> id.equals(f.solicitudId()) && "RECHAZADA".equals(f.estado()));
            assertThat(service.listar(admin, "general", 1).getContent()).noneMatch(s -> id.equals(s.id()));
            assertThat(service.listar(admin, scope, 1).getContent()).noneMatch(s -> id.equals(s.id()));
            assertThatThrownBy(() -> service.aprobar(admin, id, List.of(medicamento), List.of(1)))
                    .hasMessageContaining("ya fue respondida");
            assertThatThrownBy(() -> service.rechazar(admin, id, ""))
                    .hasMessageContaining("ya fue respondida");
            assertThat(stock()).isEqualTo(90);
            assertThat(service.catalogo(admin, scope, "Medicamento", Tipo.DEVOLUCION).getFirst().stockActual()).isEqualTo(10);
        }
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isEqualTo(1);
        assertThat(historial.listar(admin, "general", 1).getTotalElements()).isEqualTo(4);
        assertThat(service.recibido(admin, scope, r).puedeRetornar()).isTrue();
        assertThat(service.recibido(admin, scope, r).items().getFirst().saldo()).isEqualTo(10);
    }

    @Test void rechazoLiberaSaldoYConservaMotivoSinMoverStock() {
        Long r = aceptar("carrito-rojo", 10), d = retornar("carrito-rojo", r, 8);
        assertThatThrownBy(() -> service.rechazar(admin, d, "x".repeat(501))).hasMessageContaining("motivo");
        service.rechazar(admin, d, "No corresponde");
        assertThat(stock()).isEqualTo(90);
        assertThat(service.recibido(admin, "carrito-rojo", r).items().getFirst().saldo()).isEqualTo(10);
        assertThat(service.detalle(admin, "general", d).motivo()).isEqualTo("No corresponde");
        assertThat(historial.listar(admin, "carrito-rojo", 1).getContent().getFirst().devoluciones()).isFalse();
        assertThat(service.recibido(admin, "carrito-rojo", r).puedeRetornar()).isTrue();
        envios.editar(clinica.getId(), r, List.of(medicamento), List.of(9), admin);
        assertThat(stock()).isEqualTo(91);
        assertThat(retornar("carrito-rojo", r, 2)).isNotNull();
    }

    @Test void stockInsuficienteDejaPendienteYSinMovimiento() {
        Long id = solicitar("enfermeria", 100);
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
        assertThat(historial.listar(admin, scope, 1).getTotalElements()).isZero();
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
