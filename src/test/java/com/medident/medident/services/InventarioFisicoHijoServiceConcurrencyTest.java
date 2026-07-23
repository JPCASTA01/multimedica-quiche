package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.InventarioFisicoHijoItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.open-in-view=false",
        "spring.jpa.show-sql=false",
        "spring.sql.init.mode=never"
})
@Import(InventarioFisicoHijoService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class InventarioFisicoHijoServiceConcurrencyTest {

    @Autowired
    private InventarioFisicoHijoService service;
    @Autowired
    private InventarioFisicoHijoItemRepository itemRepository;
    @Autowired
    private MedicamentoRepository medicamentoRepository;
    @Autowired
    private ClinicaRepository clinicaRepository;

    private Long clinicaId;
    private Long parentId;

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll();
        medicamentoRepository.deleteAll();
        clinicaRepository.deleteAll();

        Clinica clinica = clinicaRepository.saveAndFlush(
                new Clinica("Multimedica concurrencia", "Quiche", "0000"));
        clinicaId = clinica.getId();

        Medicamento parent = new Medicamento();
        parent.setClinica(clinica);
        parent.setTipoFarmacia(TipoFarmacia.INTERNA);
        parent.setNombre("Prueba de concurrencia");
        parent.setPresentacion("Unidad");
        parent.setStockActual(10);
        parent.setStockMinimo(0);
        parent.setActivo(true);
        parent = medicamentoRepository.saveAndFlush(parent);
        parentId = parent.getId();

        InventarioFisicoHijoItem item = new InventarioFisicoHijoItem();
        item.setClinica(clinica);
        item.setParentMedicamento(parent);
        item.setTipo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO);
        item.setStockActual(0);
        item.setStockMinimo(0);
        item.setAlertasActivas(false);
        itemRepository.saveAndFlush(item);
    }

    @Test
    void dosMovimientosSimultaneosNoSobregiranNiPierdenStock() throws Exception {
        CountDownLatch inicio = new CountDownLatch(1);
        Callable<Boolean> moverSiete = () -> {
            if (!inicio.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("No se pudo iniciar la prueba concurrente.");
            }
            try {
                service.moverDesdeFarmaciaGeneral(
                        clinicaId,
                        parentId,
                        TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO,
                        7
                );
                return true;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> primero = executor.submit(moverSiete);
            Future<Boolean> segundo = executor.submit(moverSiete);
            inicio.countDown();

            assertThat(List.of(
                    primero.get(10, TimeUnit.SECONDS),
                    segundo.get(10, TimeUnit.SECONDS)
            )).containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }

        Medicamento parentActual = medicamentoRepository.findById(parentId).orElseThrow();
        InventarioFisicoHijoItem hijoActual = itemRepository
                .findByParentMedicamento_IdAndClinica_IdAndTipo(
                        parentId,
                        clinicaId,
                        TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                )
                .orElseThrow();

        assertThat(parentActual.getStockActual()).isEqualTo(3);
        assertThat(hijoActual.getStockActual()).isEqualTo(7);
        assertThat(parentActual.getStockActual() + hijoActual.getStockActual()).isEqualTo(10);
    }
}
