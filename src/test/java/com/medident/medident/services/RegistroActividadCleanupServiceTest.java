package com.medident.medident.services;

import com.medident.medident.repositories.RegistroActividadRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistroActividadCleanupServiceTest {

    @Test
    void delegaLimpiezaConLimiteDeQuinceDias() {
        RegistroActividadService service = mock(RegistroActividadService.class);
        when(service.eliminarRegistrosAnterioresA(any())).thenReturn(4L);
        LocalDateTime before = LocalDateTime.now().minusDays(15).minusSeconds(1);

        new RegistroActividadCleanupService(service).limpiarRegistrosAntiguos();

        LocalDateTime after = LocalDateTime.now().minusDays(15).plusSeconds(1);
        verify(service).eliminarRegistrosAnterioresA(
                org.mockito.ArgumentMatchers.argThat(cutoff -> !cutoff.isBefore(before) && !cutoff.isAfter(after))
        );
    }

    @Test
    void eliminacionEstaMarcadaComoTransaccionalYDelegaAlRepositorio() throws Exception {
        RegistroActividadRepository repository = mock(RegistroActividadRepository.class);
        LocalDateTime cutoff = LocalDateTime.of(2026, 9, 1, 2, 20);
        when(repository.deleteByFechaHoraBefore(cutoff)).thenReturn(3L);

        @SuppressWarnings("unchecked")
        ObjectProvider<SessionRegistry> sessionRegistryProvider = mock(ObjectProvider.class);
        RegistroActividadService service = new RegistroActividadService(
                repository,
                mock(UsuarioRepository.class),
                sessionRegistryProvider,
                10
        );

        assertThat(RegistroActividadService.class
                .getMethod("eliminarRegistrosAnterioresA", LocalDateTime.class)
                .isAnnotationPresent(Transactional.class)).isTrue();
        assertThat(service.eliminarRegistrosAnterioresA(cutoff)).isEqualTo(3L);
        verify(repository).deleteByFechaHoraBefore(cutoff);
    }

    @Test
    void repositorioUsaUnDeleteMasivoSinCargarEntidades() throws Exception {
        var method = RegistroActividadRepository.class
                .getMethod("deleteByFechaHoraBefore", LocalDateTime.class);

        assertThat(method.isAnnotationPresent(Modifying.class)).isTrue();
        assertThat(method.getAnnotation(Query.class).value())
                .isEqualTo("delete from RegistroActividad r where r.fechaHora < :fechaHora");
    }
}
