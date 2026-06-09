package com.medident.medident.controllers;

import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import com.medident.medident.services.RegistroActividadService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsuarioControllerDesactivacionTest {

    @Test
    void eliminarUsuarioLoDesactivaEnLugarDeBorrarlo() {
        Usuario usuario = new Usuario();
        setId(usuario, 15L);
        usuario.setNombreCompleto("Usuario Baja");
        usuario.setUsername("usuario.baja");
        usuario.setRol("RECEPCION");
        usuario.setActivo(true);

        Usuario actor = new Usuario();
        setId(actor, 1L);
        actor.setUsername("admin");
        actor.setNombreCompleto("Administrador");
        actor.setRol("ADMIN");
        actor.setActivo(true);

        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        when(usuarioRepository.findById(15L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByUsername("admin")).thenReturn(Optional.of(actor));

        UsuarioController controller = new UsuarioController(
                usuarioRepository,
                mock(ClinicaRepository.class),
                mock(UsuarioTurno24HorasRepository.class),
                mock(PasswordEncoder.class),
                mock(RegistroActividadService.class),
                mock(SessionRegistry.class)
        );

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("admin");

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        String view = controller.eliminar(15L, authentication, ra);

        assertThat(view).isEqualTo("redirect:/usuarios");
        assertThat(usuario.isActivo()).isFalse();
        assertThat(ra.getFlashAttributes().get("ok")).isEqualTo("Usuario desactivado correctamente.");
        verify(usuarioRepository).save(usuario);
        verify(usuarioRepository, never()).deleteById(any());
    }

    private static void setId(Usuario usuario, Long id) {
        try {
            Field field = Usuario.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(usuario, id);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
