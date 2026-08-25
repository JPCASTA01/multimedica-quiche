package com.medident.medident.repositories;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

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
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MedicamentoRepositoryConcurrencyTest {

    @Autowired
    private MedicamentoRepository medicamentoRepository;
    @Autowired
    private ClinicaRepository clinicaRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long medicamentoId;

    @BeforeEach
    void setUp() {
        medicamentoRepository.deleteAll();
        clinicaRepository.deleteAll();

        Clinica clinica = clinicaRepository.saveAndFlush(
                new Clinica("Multimedica concurrencia", "Quiche", "0000"));

        Medicamento medicamento = new Medicamento();
        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(TipoFarmacia.PUBLICO);
        medicamento.setNombre("Medicamento publico concurrente");
        medicamento.setPresentacion("Unidad");
        medicamento.setStockActual(10);
        medicamento.setStockMinimo(0);
        medicamento.setActivo(true);
        medicamentoId = medicamentoRepository.saveAndFlush(medicamento).getId();
    }

    @Test
    void dosCierresSimultaneosNoPierdenElDescuentoDeFarmaciaPublico() throws Exception {
        CountDownLatch inicio = new CountDownLatch(1);
        Callable<Boolean> descontarSiete = () -> {
            if (!inicio.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("No se pudo iniciar la prueba concurrente.");
            }
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            return tx.execute(status -> {
                Medicamento medicamento = medicamentoRepository
                        .findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.PUBLICO)
                        .orElseThrow();
                int stock = medicamento.getStockActual() == null ? 0 : medicamento.getStockActual();
                if (stock < 7) return false;
                medicamento.setStockActual(stock - 7);
                medicamentoRepository.save(medicamento);
                return true;
            });
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> primero = executor.submit(descontarSiete);
            Future<Boolean> segundo = executor.submit(descontarSiete);
            inicio.countDown();

            assertThat(List.of(
                    primero.get(10, TimeUnit.SECONDS),
                    segundo.get(10, TimeUnit.SECONDS)
            )).containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }

        Medicamento actual = medicamentoRepository.findById(medicamentoId).orElseThrow();
        assertThat(actual.getStockActual()).isEqualTo(3);
    }
}
