package com.medident.medident.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.web.multipart.support.MultipartFilter;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;

import static org.assertj.core.api.Assertions.assertThat;

class UsuarioMultipartSecurityConfigTest {

    private final UsuarioMultipartSecurityConfig config = new UsuarioMultipartSecurityConfig();

    @Test
    void procesaMultipartDeUsuariosAntesDeLaCadenaDeSeguridad() {
        FilterRegistrationBean<MultipartFilter> registration = config.usuarioMultipartFilter();

        assertThat(registration.getFilter()).isInstanceOf(MultipartFilter.class);
        assertThat(registration.getUrlPatterns()).containsExactly("/usuarios/*");
        assertThat(registration.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 10);
        assertThat(config.filterMultipartResolver())
                .isInstanceOf(StandardServletMultipartResolver.class);
    }
}
