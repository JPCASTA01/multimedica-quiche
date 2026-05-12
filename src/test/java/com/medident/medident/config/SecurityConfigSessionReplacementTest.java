package com.medident.medident.config;

import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.ApiRateLimitService;
import com.medident.medident.services.LoginRateLimitService;
import com.medident.medident.services.RegistroActividadService;
import com.medident.medident.services.UserDetailsServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SecurityConfigSessionReplacementTest {

    @Test
    void expiraLaSesionMasAntiguaCuandoElUsuarioSuperaSuLimite() throws InterruptedException {
        SecurityConfig config = new SecurityConfig(
                mock(UserDetailsServiceImpl.class),
                mock(UsuarioRepository.class),
                mock(RegistroActividadService.class),
                mock(LoginRateLimitService.class),
                mock(ApiRateLimitService.class)
        );

        SessionRegistry sessionRegistry = config.sessionRegistry();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "demo-user",
                "secret"
        );

        sessionRegistry.registerNewSession("s1", authentication.getPrincipal());
        Thread.sleep(5);
        sessionRegistry.registerNewSession("s2", authentication.getPrincipal());
        Thread.sleep(5);
        sessionRegistry.registerNewSession("s3", authentication.getPrincipal());
        Thread.sleep(5);
        sessionRegistry.registerNewSession("s4", authentication.getPrincipal());

        Usuario usuario = new Usuario();
        usuario.setRol("USER");

        boolean reemplazo = config.expirarSesionMasAntiguaSiExcedeLimite(authentication, usuario, "s4");

        assertThat(reemplazo).isTrue();

        List<SessionInformation> sesionesActivas = sessionRegistry.getAllSessions(authentication.getPrincipal(), false);
        assertThat(sesionesActivas)
                .extracting(SessionInformation::getSessionId)
                .containsExactly("s2", "s3", "s4");

        List<SessionInformation> sesionesTotales = sessionRegistry.getAllSessions(authentication.getPrincipal(), true);
        assertThat(sesionesTotales)
                .filteredOn(session -> "s1".equals(session.getSessionId()))
                .singleElement()
                .matches(SessionInformation::isExpired);
    }
}
