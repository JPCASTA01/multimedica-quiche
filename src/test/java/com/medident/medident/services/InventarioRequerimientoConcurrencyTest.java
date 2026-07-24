package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.InventarioFisicoHijoItemRepository;
import com.medident.medident.repositories.InventarioRequerimientoRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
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
@Import({
        InventarioRequerimientoService.class,
        InventarioPadreHijoService.class,
        InventarioFisicoHijoService.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class InventarioRequerimientoConcurrencyTest {

    @Autowired
    private InventarioRequerimientoService requerimientoService;
    @Autowired
    private InventarioFisicoHijoItemRepository itemRepository;
    @Autowired
    private InventarioRequerimientoRepository requerimientoRepository;
    @Autowired
    private MedicamentoRepository medicamentoRepository;
    @Autowired
    private ClinicaRepository clinicaRepository;

    private Long clinicaId;
    private Long parentId;
    private Clinica clinica;

    @BeforeEach
    void setUp() {
        requerimientoRepository.deleteAll();
        itemRepository.deleteAll();
        medicamentoRepository.deleteAll();
        clinicaRepository.deleteAll();

        clinica = clinicaRepository.saveAndFlush(
                new Clinica("Multimedica requerimientos", "Quiche", "0000"));
        clinicaId = clinica.getId();

        Medicamento parent = new Medicamento();
        parent.setClinica(clinica);
        parent.setTipoFarmacia(TipoFarmacia.INTERNA);
        parent.setNombre("Medicamento concurrente");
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
    void dosRequerimientosSimultaneosNoGeneranEnvioParcialNiSobregiro() throws Exception {
        CountDownLatch inicio = new CountDownLatch(1);
        Callable<Boolean> enviarSiete = () -> {
            if (!inicio.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("No se pudo iniciar la prueba concurrente.");
            }
            try {
                requerimientoService.crear(
                        clinicaId,
                        HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                        "Encargado",
                        List.of(parentId),
                        List.of(7),
                        UUID.randomUUID().toString(),
                        usuario()
                );
                return true;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> primero = executor.submit(enviarSiete);
            Future<Boolean> segundo = executor.submit(enviarSiete);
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
        assertThat(requerimientoRepository.count()).isEqualTo(1);
    }

    @Test
    void numeracionEsGlobalYElResumenQuedaAisladoPorClinica() {
        var primero = requerimientoService.crear(
                clinicaId,
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Encargado uno",
                List.of(parentId),
                List.of(1),
                UUID.randomUUID().toString(),
                usuario()
        );

        Clinica otraClinica = clinicaRepository.saveAndFlush(
                new Clinica("Otra clínica", "Quiche", "1111"));
        Medicamento otroParent = new Medicamento();
        otroParent.setClinica(otraClinica);
        otroParent.setTipoFarmacia(TipoFarmacia.INTERNA);
        otroParent.setNombre("Medicamento otra clínica");
        otroParent.setPresentacion("Unidad");
        otroParent.setStockActual(5);
        otroParent.setStockMinimo(0);
        otroParent.setActivo(true);
        otroParent = medicamentoRepository.saveAndFlush(otroParent);

        InventarioFisicoHijoItem otroHijo = new InventarioFisicoHijoItem();
        otroHijo.setClinica(otraClinica);
        otroHijo.setParentMedicamento(otroParent);
        otroHijo.setTipo(TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO);
        otroHijo.setStockActual(0);
        otroHijo.setStockMinimo(0);
        otroHijo.setAlertasActivas(false);
        itemRepository.saveAndFlush(otroHijo);

        Usuario otroUsuario = new Usuario();
        otroUsuario.setUsername("inventarios-otra");
        otroUsuario.setClinica(otraClinica);
        otroUsuario.setRol("ADMIN");
        var segundo = requerimientoService.crear(
                otraClinica.getId(),
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Encargado dos",
                List.of(otroParent.getId()),
                List.of(1),
                UUID.randomUUID().toString(),
                otroUsuario
        );

        assertThat(segundo.getId()).isGreaterThan(primero.getId());
        assertThat(requerimientoService.obtenerResumen(clinicaId, primero.getId())).isPresent();
        assertThat(requerimientoService.obtenerResumen(otraClinica.getId(), primero.getId())).isEmpty();
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setUsername("inventarios");
        usuario.setClinica(clinica);
        usuario.setRol("ADMIN");
        return usuario;
    }
}
