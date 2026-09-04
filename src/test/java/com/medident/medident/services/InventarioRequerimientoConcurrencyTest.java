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
    void editarYEliminarRequerimientoMantieneConservacionDeStock() {
        var requerimiento = requerimientoService.crear(
                clinicaId,
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Encargado",
                List.of(parentId),
                List.of(4),
                UUID.randomUUID().toString(),
                usuario()
        );

        requerimientoService.editar(
                clinicaId, requerimiento.getId(), List.of(parentId), List.of(7), usuario());
        assertStocks(3, 7, 10);

        requerimientoService.editar(
                clinicaId, requerimiento.getId(), List.of(parentId), List.of(2), usuario());
        assertStocks(8, 2, 10);

        var resultado = requerimientoService.editar(
                clinicaId, requerimiento.getId(), null, null, usuario());

        assertThat(resultado.eliminado()).isTrue();
        assertStocks(10, 0, 10);
        assertThat(requerimientoRepository.findById(requerimiento.getId())).isEmpty();
    }

    @Test
    void stockConsumidoEnDestinoBloqueaEliminacionSinAlterarRequerimiento() {
        var requerimiento = requerimientoService.crear(
                clinicaId,
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Encargado",
                List.of(parentId),
                List.of(4),
                UUID.randomUUID().toString(),
                usuario()
        );
        InventarioFisicoHijoItem hijo = itemRepository
                .findByParentMedicamento_IdAndClinica_IdAndTipo(
                        parentId, clinicaId, TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO)
                .orElseThrow();
        hijo.setStockActual(1);
        itemRepository.saveAndFlush(hijo);

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> requerimientoService.eliminar(clinicaId, requerimiento.getId(), usuario()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Medicamento concurrente")
                .hasMessageContaining("disponible: 1");

        assertStocks(6, 1, 7);
        assertThat(requerimientoRepository.findById(requerimiento.getId())).isPresent();
        assertThat(requerimientoRepository.findById(requerimiento.getId()).orElseThrow().getCantidadTotal())
                .isEqualTo(4);
    }

    @Test
    void dosEdicionesConElMismoEstadoFinalNoDuplicanMovimientos() throws Exception {
        var requerimiento = requerimientoService.crear(
                clinicaId,
                HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO,
                "Encargado",
                List.of(parentId),
                List.of(2),
                UUID.randomUUID().toString(),
                usuario()
        );

        CountDownLatch inicio = new CountDownLatch(1);
        Callable<Boolean> editarASeis = () -> {
            if (!inicio.await(5, TimeUnit.SECONDS)) return false;
            requerimientoService.editar(
                    clinicaId, requerimiento.getId(), List.of(parentId), List.of(6), usuario());
            return true;
        };
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> primero = executor.submit(editarASeis);
            Future<Boolean> segundo = executor.submit(editarASeis);
            inicio.countDown();
            assertThat(primero.get(10, TimeUnit.SECONDS)).isTrue();
            assertThat(segundo.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }

        assertStocks(4, 6, 10);
        assertThat(requerimientoRepository.findById(requerimiento.getId()).orElseThrow().getCantidadTotal())
                .isEqualTo(6);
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

    private void assertStocks(int parentEsperado, int hijoEsperado, int totalEsperado) {
        Medicamento parentActual = medicamentoRepository.findById(parentId).orElseThrow();
        InventarioFisicoHijoItem hijoActual = itemRepository
                .findByParentMedicamento_IdAndClinica_IdAndTipo(
                        parentId,
                        clinicaId,
                        TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                )
                .orElseThrow();
        assertThat(parentActual.getStockActual()).isEqualTo(parentEsperado);
        assertThat(hijoActual.getStockActual()).isEqualTo(hijoEsperado);
        assertThat(parentActual.getStockActual() + hijoActual.getStockActual()).isEqualTo(totalEsperado);
    }
}
