package com.medident.medident.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class BlockedProbePathFilterTest {

    private final ClientIpResolver clientIpResolver = new ClientIpResolver("shadow");

    @Test
    void bloqueaFamiliasWordpressSinCrearSesionNiContinuarLaCadena() throws Exception {
        String[] paths = {
                "/wp-json/batch/v1", "/WP/admin", "/wordpress/wp-login.php",
                "/blog/wordpress/wp-json/batch/v1", "/wp-admin/install.php",
                "/wp-login.php", "/xmlrpc.php"
        };

        for (String path : paths) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
            request.setRemoteAddr("203.0.113.10");
            MockHttpServletResponse response = new MockHttpServletResponse();
            FilterChain chain = mock(FilterChain.class);

            new BlockedProbePathFilter(clientIpResolver, true).doFilter(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(request.getSession(false)).isNull();
            verify(chain, never()).doFilter(request, response);
        }
    }

    @Test
    void noBloqueaRutasParecidasNiCuandoElInterruptorEstaApagado() throws Exception {
        MockHttpServletRequest legitimate = new MockHttpServletRequest("GET", "/wp-content-legitimo");
        MockHttpServletResponse legitimateResponse = new MockHttpServletResponse();
        FilterChain legitimateChain = mock(FilterChain.class);
        new BlockedProbePathFilter(clientIpResolver, true)
                .doFilter(legitimate, legitimateResponse, legitimateChain);

        MockHttpServletRequest disabled = new MockHttpServletRequest("POST", "/wp-json/batch/v1");
        MockHttpServletResponse disabledResponse = new MockHttpServletResponse();
        FilterChain disabledChain = mock(FilterChain.class);
        new BlockedProbePathFilter(clientIpResolver, false)
                .doFilter(disabled, disabledResponse, disabledChain);

        verify(legitimateChain).doFilter(legitimate, legitimateResponse);
        verify(disabledChain).doFilter(disabled, disabledResponse);
    }
}
