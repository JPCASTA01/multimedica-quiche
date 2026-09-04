package com.medident.medident.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    @Test
    void shadowConservaIpLegacyCuandoElProxyEsPrivado() {
        MockHttpServletRequest request = request("10.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.17, 10.0.0.1");

        ClientIpResolver resolver = new ClientIpResolver("shadow");

        assertThat(resolver.resolve(request)).isEqualTo("203.0.113.17");
        assertThat(resolver.resolveCanonical(request)).isEqualTo("10.0.0.1");
    }

    @Test
    void canonicalIgnoraEncabezadosQueNoProcesoElFramework() {
        MockHttpServletRequest request = request("198.51.100.9");
        request.addHeader("X-Forwarded-For", "192.0.2.99");
        request.addHeader("X-Real-IP", "192.0.2.98");

        ClientIpResolver resolver = new ClientIpResolver("canonical");

        assertThat(resolver.resolve(request)).isEqualTo("198.51.100.9");
        assertThat(resolver.isCanonicalMode()).isTrue();
    }

    @Test
    void shadowAceptaIpv6YDescartaEncabezadoMalformado() {
        MockHttpServletRequest ipv6 = request("10.0.0.1");
        ipv6.addHeader("X-Forwarded-For", "2001:db8::7, 10.0.0.1");

        MockHttpServletRequest malformed = request("127.0.0.1");
        malformed.addHeader("X-Forwarded-For", "attacker.example");

        ClientIpResolver resolver = new ClientIpResolver("shadow");

        assertThat(resolver.resolve(ipv6)).isEqualTo("2001:db8:0:0:0:0:0:7");
        assertThat(resolver.resolve(malformed)).isEqualTo("127.0.0.1");
    }

    private MockHttpServletRequest request(String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remoteAddr);
        return request;
    }
}
