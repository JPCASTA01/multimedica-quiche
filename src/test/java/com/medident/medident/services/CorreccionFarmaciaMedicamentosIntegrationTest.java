package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.dto.CorreccionCuentaCerradaDtos.*;
import com.medident.medident.model.*;
import com.medident.medident.repositories.CorreccionCuentaCerradaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.sql.init.mode=never"})
@Import({CorreccionCuentaCerradaService.class, CorreccionFarmaciaMedicamentosIntegrationTest.Config.class})
class CorreccionFarmaciaMedicamentosIntegrationTest {
    @Autowired EntityManager em;
    @Autowired CorreccionCuentaCerradaService service;
    @Autowired CorreccionCuentaCerradaRepository auditorias;
    @Autowired PasswordEncoder encoder;

    private Clinica clinica;
    private VentaFarmacia venta;
    private Medicamento nuevo;
    private Long detalleOriginalId;

    static class Config {
        @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(4); }
        @Bean ObjectMapper objectMapper() { return new ObjectMapper().findAndRegisterModules(); }
    }

    @BeforeEach
    void crearVentaCerrada() {
        clinica = new Clinica("Clínica local", "Quiché", "000");
        em.persist(clinica);
        crearUsuario("operador", "USER", clinica);
        crearUsuario("admin", "ADMIN", clinica);

        CajaFarmacia caja = new CajaFarmacia();
        caja.setClinica(clinica);
        caja.setFecha(LocalDate.now());
        caja.setTotalEfectivo(new BigDecimal("20.00"));
        em.persist(caja);
        venta = new VentaFarmacia();
        venta.setClinica(clinica);
        venta.setCaja(caja);
        venta.setFechaHora(LocalDateTime.now());
        venta.setMetodoPago(MetodoPagoFarmacia.EFECTIVO);
        venta.setTotal(new BigDecimal("20.00"));
        em.persist(venta);
        VentaFarmaciaDetalle original = new VentaFarmaciaDetalle();
        original.setVenta(venta);
        original.setNombreSnapshot("Producto original");
        original.setCantidad(2);
        original.setPrecioUnitario(new BigDecimal("10.00"));
        original.setSubtotal(venta.getTotal());
        em.persist(original);
        detalleOriginalId = original.getId();
        nuevo = medicamento("Producto adicional", clinica);
        em.flush();
        em.clear();
    }

    @Test
    void persisteLaLineaConPrecioDeCatalogoYActualizaStockCajaYAuditoria() {
        Solicitud solicitud = solicitud(2, "7.50");
        assertThat(service.corregirFarmacia(venta.getId(), solicitud, "operador").total()).isEqualByComparingTo("35.00");

        em.flush();
        em.clear();
        VentaFarmacia corregida = em.find(VentaFarmacia.class, venta.getId());
        assertThat(corregida.getDetalles()).hasSize(2);
        VentaFarmaciaDetalle agregado = corregida.getDetalles().stream()
                .filter(d -> !d.getId().equals(detalleOriginalId)).findFirst().orElseThrow();
        assertThat(agregado.getMedicamento().getId()).isEqualTo(nuevo.getId());
        assertThat(agregado.getNombreSnapshot()).isEqualTo(nuevo.getNombre());
        assertThat(agregado.getPresentacionSnapshot()).isEqualTo("Caja");
        assertThat(agregado.getCantidad()).isEqualTo(2);
        assertThat(agregado.getSubtotal()).isEqualByComparingTo("15.00");
        assertThat(agregado.getMedicamento().getStockActual()).isEqualTo(3);
        assertThat(corregida.getCaja().getTotalEfectivo()).isEqualByComparingTo("35.00");
        var auditoria = auditorias.findTopByTipoCuentaAndCuentaClaveOrderByFechaHoraDescIdDesc(
                CorreccionCuentaCerrada.TipoCuenta.FARMACIA, venta.getId().toString()).orElseThrow();
        assertThat(auditoria.getEstadoDespuesJson()).contains("\"id\":" + agregado.getId());
        assertThat(auditoria.getTotalDespues()).isEqualByComparingTo("35.00");
        assertThatThrownBy(() -> service.corregirFarmacia(venta.getId(), solicitud, "operador"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void buscaSoloMedicamentosDisponiblesDelInventarioPublicoDeLaClinica() {
        Clinica otra = new Clinica("Otra clínica", "Quiché", "001");
        em.persist(otra);
        crearUsuario("otro-operador", "USER", otra);
        medicamento("Producto de otra clínica", otra);
        medicamento("Producto retirado", clinica).setEliminado(true);
        medicamento("Producto agotado", clinica).setStockActual(0);
        medicamento("Producto interno", clinica).setTipoFarmacia(TipoFarmacia.INTERNA);
        medicamento("Producto inactivo", clinica).setActivo(false);

        assertThat(service.buscarMedicamentosFarmacia(venta.getId(), "producto", "operador"))
                .extracting(MedicamentoDisponible::id).containsExactly(nuevo.getId());
        assertThatThrownBy(() -> service.buscarMedicamentosFarmacia(venta.getId(), "producto", "otro-operador"))
                .hasMessageContaining("clinica");
    }

    @Test
    void rechazaCambiosDePrecioYStockInsuficiente() {
        assertThatThrownBy(() -> service.corregirFarmacia(venta.getId(), solicitud(1, "1.00"), "operador"))
                .hasMessageContaining("Cambió el precio");
        assertThatThrownBy(() -> service.corregirFarmacia(venta.getId(), solicitud(6, "7.50"), "operador"))
                .hasMessageContaining("Stock insuficiente");
        assertThat(em.find(Medicamento.class, nuevo.getId()).getStockActual()).isEqualTo(5);
        assertThat(em.find(VentaFarmacia.class, venta.getId()).getTotal()).isEqualByComparingTo("20.00");
        assertThat(auditorias.count()).isZero();
    }

    private Solicitud solicitud(int cantidad, String precio) {
        return new Solicitud(venta.getVersion(), List.of(new CambioLinea("detalle:" + detalleOriginalId, 2)),
                List.of(), "admin", "clave-prueba",
                List.of(new MedicamentoAgregado(nuevo.getId(), cantidad, new BigDecimal(precio))));
    }

    private void crearUsuario(String username, String rol, Clinica clinicaUsuario) {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(username);
        usuario.setUsername(username);
        usuario.setRol(rol);
        usuario.setClinica(clinicaUsuario);
        usuario.setModulosHabilitados(Set.of(ModuloSistema.FARMACIA));
        usuario.setPassword(encoder.encode("clave-prueba"));
        em.persist(usuario);
    }

    private Medicamento medicamento(String nombre, Clinica clinicaMedicamento) {
        Medicamento medicamento = new Medicamento(nombre, "Caja", 5, 0, new BigDecimal("7.50"), null, clinicaMedicamento);
        em.persist(medicamento);
        return medicamento;
    }
}
