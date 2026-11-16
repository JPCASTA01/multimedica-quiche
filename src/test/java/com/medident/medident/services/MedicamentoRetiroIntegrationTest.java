package com.medident.medident.services;

import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest(showSql = false, properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.sql.init.mode=never"})
@Import({InventarioPadreHijoService.class, InventarioFisicoHijoService.class, GmFarmaciaInternaService.class})
class MedicamentoRetiroIntegrationTest {
    @Autowired InventarioPadreHijoService retiro;
    @Autowired InventarioFisicoHijoService fisicos;
    @Autowired GmFarmaciaInternaService general;
    @Autowired MedicamentoRepository medicamentos;
    @Autowired InventarioEnfermeriaItemRepository enfermeria;
    @Autowired InventarioSalaOperacionesRepository sala;
    @Autowired EntityManager em;
    Clinica clinica;
    Medicamento padre;
    final PageRequest page = PageRequest.of(0, 20);

    @BeforeEach void setup() {
        clinica = new Clinica("Prueba retiro", "Quiché", "000"); em.persist(clinica);
        padre = new Medicamento("Medicamento retiro", "Unidad", 100, 3, new BigDecimal("5.00"), null, clinica);
        padre.setTipoFarmacia(TipoFarmacia.INTERNA); em.persist(padre); em.flush();
        retiro.sincronizarDesdeMaestroInterno(clinica.getId(), padre.getId());
        retiro.moverHaciaEnfermeria(clinica.getId(), padre.getId(), 10);
        retiro.moverHaciaSala(clinica.getId(), padre.getId(), 10);
        for (var tipo : TipoInventarioFisicoHijo.values())
            fisicos.moverDesdeFarmaciaGeneral(clinica.getId(), padre.getId(), tipo, 10);
        em.flush();
    }

    @Test void retiraDeTodosLosCatalogosConservandoStocksYReferencias() {
        Long id = padre.getId();
        var hijo = enfermeria.findByParentMedicamentoIdAndMedicamento_Clinica_Id(id, clinica.getId()).orElseThrow();
        Long childId = hijo.getMedicamento().getId();
        retiro.retirarMedicamento(clinica.getId(), id); em.flush(); em.clear();
        assertThat(medicamentos.findById(id).orElseThrow().isEliminado()).isTrue();
        assertThat(medicamentos.findById(childId).orElseThrow().getNombre()).isEqualTo("Medicamento retiro");
        assertThat(medicamentos.findById(childId).orElseThrow().getStockActual()).isEqualTo(10);
        for (var tipo : new TipoFarmacia[]{TipoFarmacia.INTERNA, TipoFarmacia.ENFERMERIA}) {
            assertThat(medicamentos.buscarEnInventario(clinica.getId(), tipo, "", page).getTotalElements()).isZero();
            assertThat(medicamentos.findByClinica_IdAndTipoFarmacia(clinica.getId(), tipo, page)).isEmpty();
            assertThat(medicamentos.buscarDisponiblesEnInventarioPorUso(clinica.getId(), tipo, "", page)).isEmpty();
        }
        assertThat(enfermeria.findAllConMedicamento(clinica.getId(), page)).isEmpty();
        assertThat(enfermeria.buscar(clinica.getId(), "retiro", page)).isEmpty();
        assertThat(sala.findAllByClinicaId(clinica.getId(), page)).isEmpty();
        assertThat(sala.buscarEnInventarioPorClinica(clinica.getId(), "retiro", page)).isEmpty();
        for (var tipo : TipoInventarioFisicoHijo.values()) {
            assertThat(fisicos.listar(clinica.getId(), tipo, null, page)).isEmpty();
            assertThat(fisicos.listar(clinica.getId(), tipo, "retiro", page)).isEmpty();
            assertThat(fisicos.listarDisponiblesParaCuenta(clinica.getId(), tipo, "", page)).isEmpty();
        }
    }

    @Test void conservaCuentaHistoricaConNombrePrecioCantidadYSubtotal() {
        var caja = new CajaFarmacia(); caja.setClinica(clinica); caja.setFecha(LocalDate.now()); em.persist(caja);
        var venta = new VentaFarmacia(); venta.setClinica(clinica); venta.setCaja(caja);
        venta.setFechaHora(LocalDateTime.now()); venta.setMetodoPago(MetodoPagoFarmacia.EFECTIVO);
        venta.setTotal(new BigDecimal("21.00")); em.persist(venta);
        var detalle = new VentaFarmaciaDetalle(); detalle.setVenta(venta); detalle.setMedicamento(padre);
        detalle.setNombreSnapshot("Nombre al cobrar"); detalle.setCantidad(3);
        detalle.setPrecioUnitario(new BigDecimal("7.00")); detalle.setSubtotal(new BigDecimal("21.00")); em.persist(detalle);
        em.flush(); Long id = detalle.getId();
        retiro.retirarMedicamento(clinica.getId(), padre.getId()); em.flush(); em.clear();
        var guardado = em.find(VentaFarmaciaDetalle.class, id);
        assertThat(guardado.getMedicamento()).isNotNull();
        assertThat(guardado.getNombreSnapshot()).isEqualTo("Nombre al cobrar");
        assertThat(guardado.getCantidad()).isEqualTo(3);
        assertThat(guardado.getPrecioUnitario()).isEqualByComparingTo("7.00");
        assertThat(guardado.getSubtotal()).isEqualByComparingTo("21.00");
        assertThat(guardado.getVenta().getTotal()).isEqualByComparingTo("21.00");
    }

    @Test void bloqueaIdsAntiguosYPermiteDevolverConsumosPrevios() {
        var item = fisicos.listar(clinica.getId(), TipoInventarioFisicoHijo.CARRITO_ROJO, null).getFirst();
        general.consumir(padre.getId(), 1);
        fisicos.consumirParaCuenta(clinica.getId(), item.getTipo(), item.getId(), 1);
        retiro.retirarMedicamento(clinica.getId(), padre.getId());
        assertThatThrownBy(() -> general.consumir(padre.getId(), 1)).hasMessageContaining("retirado");
        assertThatThrownBy(() -> fisicos.consumirParaCuenta(clinica.getId(), item.getTipo(), item.getId(), 1)).hasMessageContaining("retirado");
        assertThatThrownBy(() -> retiro.moverHaciaEnfermeria(clinica.getId(), padre.getId(), 1)).hasMessageContaining("retirado");
        assertThatThrownBy(() -> retiro.asegurarVinculoEnfermeria(clinica.getId(), padre.getId())).hasMessageContaining("retirado");
        assertThatThrownBy(() -> retiro.asegurarVinculoSala(clinica.getId(), padre.getId())).hasMessageContaining("retirado");
        general.devolver(padre.getId(), 1);
        fisicos.devolverDesdeCuenta(clinica.getId(), item.getTipo(), item.getId(), 1);
        assertThat(padre.isEliminado()).isTrue();
        assertThat(item.getStockActual()).isEqualTo(10);
    }

    @Test void otraClinicaNoPuedeRetirarElMedicamento() {
        assertThatThrownBy(() -> retiro.retirarMedicamento(clinica.getId() + 100, padre.getId()))
                .hasMessageContaining("clínica");
        assertThat(padre.isEliminado()).isFalse();
    }

    @Test void inactivosSinBajaSiguenVisiblesEnAdministracion() {
        padre.setActivo(false); em.flush();
        assertThat(medicamentos.findByClinica_IdAndTipoFarmacia(clinica.getId(), TipoFarmacia.INTERNA, page)).hasSize(1);
        assertThat(general.buscar(clinica.getId(), "", 15)).isEmpty();
    }

    @Test void unaEdicionObsoletaNoPuedeRevertirLaBaja() {
        Long id = padre.getId(); em.clear();
        Medicamento obsoleto = em.find(Medicamento.class, id); em.detach(obsoleto);
        retiro.retirarMedicamento(clinica.getId(), id); em.flush();
        obsoleto.setNombre("Edición abierta antes de eliminar");
        assertThatThrownBy(() -> em.merge(obsoleto)).isInstanceOf(jakarta.persistence.OptimisticLockException.class);
    }
}
