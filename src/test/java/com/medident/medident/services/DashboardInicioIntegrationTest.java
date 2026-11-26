package com.medident.medident.services;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.AlertaStockDescartada.InventarioOrigen;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.model.CajaFarmacia;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.CobroCuentaHospitalaria;
import com.medident.medident.model.CobroCuentaHospitalaria.AccionCuentaHospitalaria;
import com.medident.medident.model.CobroCuentaHospitalaria.ModuloCuentaHospitalaria;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.MetodoPagoHospitalario;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@DataJpaTest(showSql = false, properties = {
        "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@Import(DashboardInicioService.class)
class DashboardInicioIntegrationTest {
    private static final LocalDate HOY = LocalDate.of(2026, 11, 10);

    @Autowired private TestEntityManager db;
    @Autowired private AlertaStockDescartadaRepository descartes;

    @Test
    void filtraClavesDescartadasPorOrigenYReferencia() {
        for (var origen : List.of(InventarioOrigen.ENFERMERIA,
                InventarioOrigen.SALA_OPERACIONES)) {
            for (long id : List.of(10L, 20L)) {
                var alerta = new AlertaStockDescartada();
                alerta.setAlertaKey(origen.name() + ":" + id);
                alerta.setInventarioOrigen(origen);
                alerta.setReferenciaId(id);
                alerta.setStockActualSnapshot(0);
                alerta.setStockMinimoSnapshot(1);
                db.persist(alerta);
            }
        }
        assertThat(descartes.buscarClavesDescartadas(
                InventarioOrigen.ENFERMERIA, List.of(10L)))
                .containsExactly("ENFERMERIA:10");
    }
    @Autowired private DashboardInicioService dashboard;
    @Autowired private MedicamentoRepository medicamentos;
    @Autowired private InventarioEnfermeriaItemRepository enfermeria;
    @MockitoBean private GmHabitacionService habitaciones;

    @Test
    void resumeDatosPorClinicaYCuentaCadaCierreUnaSolaVez() {
        Clinica central = db.persist(new Clinica("Central", null, null));
        Clinica norte = db.persist(new Clinica("Norte", null, null));
        Paciente pacienteCentral = paciente(central, "Paciente Central");
        pacienteCentral.setDpi("1234567890123");
        Paciente pacienteSinDpi = paciente(central, "Paciente sin DPI");
        cierre(central, "credito", HOY.minusDays(1).atTime(10, 0), AccionCuentaHospitalaria.CREDITO, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "credito", HOY.atTime(8, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "anterior", HOY.minusDays(7).atTime(10, 0), AccionCuentaHospitalaria.CREDITO, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "anterior", HOY.atTime(8, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "hoy", HOY.atStartOfDay(), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA)
                .setPacienteId(pacienteCentral.getId());
        cierre(central, "hoy", HOY.atTime(8, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "otro-modulo", HOY.atTime(8, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.GASTOS_MEDICOS)
                .setPacienteDpi("1234 56789 0123");
        cierre(central, "cirugia", HOY.atTime(11, 0), AccionCuentaHospitalaria.CREDITO, ModuloCuentaHospitalaria.CIRUGIA_MENOR);
        cierre(central, "historico-sin-dpi", HOY.atTime(11, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.GASTOS_MEDICOS)
                .setPacienteId(pacienteSinDpi.getId());
        var cierreConDpiAnterior = cierre(central, "historico-con-dpi", HOY.atTime(12, 0),
                AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.CIRUGIA_MENOR);
        cierreConDpiAnterior.setPacienteId(pacienteSinDpi.getId());
        cierreConDpiAnterior.setPacienteDpi("4567890123456");
        cierre(norte, "otra-clinica", HOY.atTime(8, 0), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA);
        cierre(central, "manana", HOY.plusDays(1).atStartOfDay(), AccionCuentaHospitalaria.FINALIZAR, ModuloCuentaHospitalaria.EMERGENCIA);
        caja(central, true);
        caja(norte, false);
        when(habitaciones.listar()).thenReturn(List.of(habitacion(GmHabitacion.Estado.OCUPADA),
                habitacion(GmHabitacion.Estado.DISPONIBLE), habitacion(GmHabitacion.Estado.FINALIZADA)));
        db.flush();

        Set<String> permisos = Set.of("PACIENTES", "GASTOS_MEDICOS", "EMERGENCIA_247", "CIRUGIA_MENOR", "CITAS", "FARMACIA");
        var centralResumen = dashboard.cargar(central.getId(), HOY, permisos);
        assertThat(centralResumen.pacientesVistos()).isEqualTo(3L);
        assertThat(dashboard.cargar(central.getId(), HOY, Set.of("PACIENTES", "GASTOS_MEDICOS", "EMERGENCIA_247"))
                .pacientesVistos()).isEqualTo(2L);
        assertThat(centralResumen.ocupacion()).isEqualTo(new DashboardInicioService.Ocupacion(3, 1, 1));
        assertThat(centralResumen.emergenciasHoy()).isEqualTo(1L);
        assertThat(centralResumen.farmacia()).isEqualTo(new DashboardInicioService.Farmacia("Abierta", true, HOY.atTime(7, 30)));

        var norteResumen = dashboard.cargar(norte.getId(), HOY, permisos);
        assertThat(norteResumen.pacientesVistos()).isEqualTo(1L);
        assertThat(norteResumen.emergenciasHoy()).isEqualTo(1L);
        assertThat(norteResumen.farmacia()).isEqualTo(new DashboardInicioService.Farmacia("Cerrada", false, HOY.atTime(18, 0)));
        assertThat(dashboard.cargar(norte.getId(), HOY.plusDays(1), permisos).farmacia().estado()).isEqualTo("Sin apertura");
    }

    @Test
    void fuenteDeAlertasDeFarmaciaNoIncluyeInventarioDeOtraClinica() {
        Clinica central = db.persist(new Clinica("Central", null, null));
        Clinica norte = db.persist(new Clinica("Norte", null, null));
        db.persist(new Medicamento("Agotado central", "unidad", 0, 10, null, null, central));
        db.persist(new Medicamento("Agotado norte", "unidad", 0, 10, null, null, norte));
        db.flush();

        assertThat(medicamentos.findAlertasStockActivas(central.getId(), TipoFarmacia.PUBLICO))
                .extracting(Medicamento::getNombre).containsExactly("Agotado central");
        assertThat(medicamentos.findAlertasStockActivas(norte.getId(), TipoFarmacia.PUBLICO))
                .extracting(Medicamento::getNombre).containsExactly("Agotado norte");
        var limite = org.springframework.data.domain.PageRequest.of(0, 1);
        var origen = InventarioOrigen.FARMACIA_PUBLICO;
        var ids = medicamentos.buscarPrimeraAlertaVisible(central.getId(), TipoFarmacia.PUBLICO, origen, limite);
        assertThat(ids).hasSize(1);
        var descarte = new AlertaStockDescartada();
        descarte.setInventarioOrigen(origen);
        descarte.setReferenciaId(ids.get(0));
        descarte.setAlertaKey(origen.name() + ":" + ids.get(0));
        descarte.setStockActualSnapshot(0);
        descarte.setStockMinimoSnapshot(10);
        db.persist(descarte);
        db.flush();
        assertThat(medicamentos.buscarPrimeraAlertaVisible(central.getId(), TipoFarmacia.PUBLICO, origen, limite)).isEmpty();
        assertThat(medicamentos.buscarPrimeraAlertaVisible(norte.getId(), TipoFarmacia.PUBLICO, origen, limite)).hasSize(1);
    }

    @Test
    void alertasDeEnfermeriaConservanElUmbralInclusivoYElAislamientoPorClinica() {
        Clinica central = db.persist(new Clinica("Central", null, null));
        Clinica norte = db.persist(new Clinica("Norte", null, null));
        itemEnfermeria(central, "En el minimo", 2, 2, false);
        itemEnfermeria(central, "Agotado", 2, 0, false);
        itemEnfermeria(central, "Suficiente", 2, 3, false);
        itemEnfermeria(central, "Sin minimo", 0, 0, false);
        itemEnfermeria(central, "Retirado", 2, 0, true);
        itemEnfermeria(norte, "Otra clinica", 2, 0, false);
        db.flush();
        db.clear();
        assertThat(enfermeria.findAlertasStock(central.getId()))
                .extracting(item -> item.getMedicamento().getNombre())
                .containsExactly("Agotado", "En el minimo");
    }

    private void itemEnfermeria(Clinica clinica, String nombre, int minimo, int cantidad, boolean retirado) {
        Medicamento medicamento = new Medicamento(nombre, "unidad", 10, minimo, null, null, clinica);
        medicamento.setEliminado(retirado);
        db.persist(medicamento);
        db.persist(new InventarioEnfermeriaItem(medicamento, cantidad));
    }

    private Paciente paciente(Clinica clinica, String nombre) {
        return db.persist(new Paciente(nombre, "Prueba", null, null, null, null, clinica));
    }

    private CobroCuentaHospitalaria cierre(Clinica clinica, String cuenta, LocalDateTime fecha,
                        AccionCuentaHospitalaria accion, ModuloCuentaHospitalaria modulo) {
        CobroCuentaHospitalaria cobro = new CobroCuentaHospitalaria();
        cobro.setClinica(clinica);
        cobro.setResumenUuid(cuenta);
        cobro.setFechaHora(fecha);
        cobro.setAccion(accion);
        cobro.setModulo(modulo);
        cobro.setHabitacionId(1L);
        cobro.setMetodoPago(MetodoPagoHospitalario.EFECTIVO);
        return db.persist(cobro);
    }

    private void caja(Clinica clinica, boolean abierta) {
        CajaFarmacia caja = new CajaFarmacia();
        caja.setClinica(clinica);
        caja.setFecha(HOY);
        caja.setAbierta(abierta);
        caja.setAbiertaAt(HOY.atTime(7, 30));
        if (!abierta) caja.setCerradaAt(HOY.atTime(18, 0));
        db.persist(caja);
    }

    private static GmHabitacion habitacion(GmHabitacion.Estado estado) {
        GmHabitacion habitacion = new GmHabitacion();
        habitacion.setEstado(estado);
        return habitacion;
    }
}
