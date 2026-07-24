package com.medident.medident.services;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.HistorialEnvioInventarioDestino;
import com.medident.medident.model.InventarioRequerimiento;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InventarioRequerimientoRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioRequerimientoServiceTest {

    private final InventarioRequerimientoRepository requerimientoRepository =
            mock(InventarioRequerimientoRepository.class);
    private final MedicamentoRepository medicamentoRepository = mock(MedicamentoRepository.class);
    private final InventarioPadreHijoService inventarioPadreHijoService =
            mock(InventarioPadreHijoService.class);

    private InventarioRequerimientoService service;

    @BeforeEach
    void setUp() {
        when(requerimientoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(requerimientoRepository.save(any(InventarioRequerimiento.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new InventarioRequerimientoService(
                requerimientoRepository,
                medicamentoRepository,
                inventarioPadreHijoService
        );
    }

    @Test
    void consolidaDuplicadosBloqueaEnOrdenYGuardaUnSoloRequerimiento() {
        Clinica clinica = clinica(8L);
        Usuario usuario = usuario("inventarios", clinica);
        Medicamento primero = medicamento(10L, clinica, "Acetaminofén", "Tableta", 20);
        Medicamento segundo = medicamento(25L, clinica, "Amoxicilina", "Cápsula", 15);
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(10L, 8L))
                .thenReturn(Optional.of(primero));
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(25L, 8L))
                .thenReturn(Optional.of(segundo));

        InventarioRequerimiento creado = service.crear(
                8L,
                HistorialEnvioInventarioDestino.ENFERMERIA,
                " Lic. Andrea ",
                List.of(25L, 10L, 25L),
                List.of(2, 3, 4),
                UUID.randomUUID().toString(),
                usuario
        );

        assertThat(creado.getCantidadTotal()).isEqualTo(9);
        assertThat(creado.getPersonaRecibe()).isEqualTo("Lic. Andrea");
        assertThat(creado.getItems()).hasSize(2);
        assertThat(creado.getItems())
                .extracting(item -> item.getMedicamentoPadreId() + ":" + item.getCantidad())
                .containsExactly("10:3", "25:6");

        var orden = inOrder(medicamentoRepository, inventarioPadreHijoService);
        orden.verify(medicamentoRepository).findForUpdateByIdAndClinicaId(10L, 8L);
        orden.verify(medicamentoRepository).findForUpdateByIdAndClinicaId(25L, 8L);
        orden.verify(inventarioPadreHijoService).moverDesdeInternaSinHistorial(
                8L, 10L, 3, HistorialEnvioInventarioDestino.ENFERMERIA);
        orden.verify(inventarioPadreHijoService).moverDesdeInternaSinHistorial(
                8L, 25L, 6, HistorialEnvioInventarioDestino.ENFERMERIA);
        verify(requerimientoRepository).save(creado);
    }

    @ParameterizedTest
    @EnumSource(HistorialEnvioInventarioDestino.class)
    void admiteTodosLosInventariosDestino(HistorialEnvioInventarioDestino destino) {
        Clinica clinica = clinica(8L);
        Medicamento medicamento = medicamento(10L, clinica, "Medicamento", "Unidad", 5);
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(10L, 8L))
                .thenReturn(Optional.of(medicamento));

        service.crear(
                8L,
                destino,
                "Encargado",
                List.of(10L),
                List.of(2),
                UUID.randomUUID().toString(),
                usuario("inventarios", clinica)
        );

        verify(inventarioPadreHijoService)
                .moverDesdeInternaSinHistorial(8L, 10L, 2, destino);
    }

    @Test
    void stockInsuficienteNoMueveNiGuardaNingunaLinea() {
        Clinica clinica = clinica(8L);
        Medicamento primero = medicamento(10L, clinica, "Disponible", "Unidad", 10);
        Medicamento segundo = medicamento(25L, clinica, "Insuficiente", "Unidad", 1);
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(10L, 8L))
                .thenReturn(Optional.of(primero));
        when(medicamentoRepository.findForUpdateByIdAndClinicaId(25L, 8L))
                .thenReturn(Optional.of(segundo));

        assertThatThrownBy(() -> service.crear(
                8L,
                HistorialEnvioInventarioDestino.CARRITO_ROJO,
                "Encargado",
                List.of(10L, 25L),
                List.of(2, 3),
                UUID.randomUUID().toString(),
                usuario("inventarios", clinica)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insuficiente")
                .hasMessageContaining("disponible: 1");

        verify(inventarioPadreHijoService, never())
                .moverDesdeInternaSinHistorial(any(), any(), org.mockito.ArgumentMatchers.anyInt(), any());
        verify(requerimientoRepository, never()).save(any());
    }

    @Test
    void reintentoConMismaLlaveDevuelveElRequerimientoSinMoverStock() {
        Clinica clinica = clinica(8L);
        InventarioRequerimiento existente = new InventarioRequerimiento();
        existente.setClinica(clinica);
        String key = UUID.randomUUID().toString();
        existente.setIdempotencyKey(key);
        when(requerimientoRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(existente));

        InventarioRequerimiento resultado = service.crear(
                8L,
                HistorialEnvioInventarioDestino.SALA_OPERACIONES,
                "Encargado",
                List.of(10L),
                List.of(2),
                key,
                usuario("inventarios", clinica)
        );

        assertThat(resultado).isSameAs(existente);
        verify(medicamentoRepository, never()).findForUpdateByIdAndClinicaId(any(), any());
        verify(inventarioPadreHijoService, never())
                .moverDesdeInternaSinHistorial(any(), any(), org.mockito.ArgumentMatchers.anyInt(), any());
        verify(requerimientoRepository, never()).save(any());
    }

    private Medicamento medicamento(Long id,
                                    Clinica clinica,
                                    String nombre,
                                    String presentacion,
                                    int stock) {
        Medicamento medicamento = new Medicamento();
        setId(medicamento, id);
        medicamento.setClinica(clinica);
        medicamento.setTipoFarmacia(TipoFarmacia.INTERNA);
        medicamento.setNombre(nombre);
        medicamento.setPresentacion(presentacion);
        medicamento.setStockActual(stock);
        medicamento.setActivo(true);
        return medicamento;
    }

    private Clinica clinica(Long id) {
        Clinica clinica = new Clinica();
        setId(clinica, id);
        clinica.setNombre("Multimedica");
        return clinica;
    }

    private Usuario usuario(String username, Clinica clinica) {
        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setClinica(clinica);
        usuario.setRol("ADMIN");
        return usuario;
    }

    private void setId(Object target, Long id) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
