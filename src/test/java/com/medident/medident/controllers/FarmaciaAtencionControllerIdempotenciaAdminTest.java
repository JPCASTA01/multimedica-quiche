package com.medident.medident.controllers;

import com.medident.medident.model.Usuario;
import com.medident.medident.model.VentaFarmacia;
import com.medident.medident.repositories.CajaFarmaciaRepository;
import com.medident.medident.repositories.CuentaBancariaFarmaciaRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.VentaFarmaciaRepository;
import com.medident.medident.services.AuditTrailService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FarmaciaAtencionControllerIdempotenciaAdminTest {

    @Test
    void cobroRequestYVentaFarmaciaExponenLlaveDeIdempotencia() throws Exception {
        Field requestField = FarmaciaAtencionController.CobroRequest.class.getDeclaredField("idempotencyKey");
        assertThat(requestField.getType()).isEqualTo(String.class);

        VentaFarmacia venta = new VentaFarmacia();
        Method setter = VentaFarmacia.class.getDeclaredMethod("setIdempotencyKey", String.class);
        Method getter = VentaFarmacia.class.getDeclaredMethod("getIdempotencyKey");

        setter.invoke(venta, "farmacia-test-key");

        assertThat(getter.invoke(venta)).isEqualTo("farmacia-test-key");
    }

    @Test
    void contrasenaAdminDebePertenecerAlUsuarioAutenticado() throws Exception {
        Usuario adminActual = new Usuario();
        adminActual.setUsername("admin.sucursal");
        adminActual.setRol("ADMIN");
        adminActual.setPassword("hash-admin-sucursal");
        adminActual.setActivo(true);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(usuarioRepository.findByUsername("admin.sucursal")).thenReturn(Optional.of(adminActual));
        when(passwordEncoder.matches("clave-otro-admin", "hash-admin-sucursal")).thenReturn(false);

        FarmaciaAtencionController controller = new FarmaciaAtencionController(
                mock(MedicamentoRepository.class),
                usuarioRepository,
                mock(CajaFarmaciaRepository.class),
                mock(VentaFarmaciaRepository.class),
                mock(CuentaBancariaFarmaciaRepository.class),
                passwordEncoder,
                mock(AuditTrailService.class)
        );

        Method method = FarmaciaAtencionController.class
                .getDeclaredMethod("validarPasswordAdminActual", String.class, String.class);
        method.setAccessible(true);

        assertThatThrownBy(() -> invoke(method, controller, "admin.sucursal", "clave-otro-admin"))
                .hasMessageContaining("no es correcta");
    }

    private static Object invoke(Method method, Object target, Object... args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }
}
