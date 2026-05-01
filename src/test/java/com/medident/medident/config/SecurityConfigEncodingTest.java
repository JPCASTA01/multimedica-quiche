package com.medident.medident.config;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigEncodingTest {

    @Test
    void mantieneMensajesDeLoginConTildesYEnieCorrectas() throws Exception {
        assertThat(privateStaticString("LOGIN_ERROR_MSG"))
                .isEqualTo("Usuario o contraseña incorrectos.");
        assertThat(privateStaticString("LOGIN_DAY_NOT_ALLOWED_MSG"))
                .isEqualTo("Acceso denegado: día no permitido.");
        assertThat(privateStaticString("LOGIN_CSRF_MSG"))
                .isEqualTo("La página venció o cambió la sesión. Vuelve a intentarlo.");
    }

    private String privateStaticString(String fieldName) throws Exception {
        Field field = SecurityConfig.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (String) field.get(null);
    }
}
