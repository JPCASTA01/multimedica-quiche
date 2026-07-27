package com.medident.medident.controllers;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import com.medident.medident.services.RegistroActividadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.LinkedHashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UsuarioControllerPermisosJerarquicosTest {

    private UsuarioRepository usuarioRepository;
    private UsuarioController controller;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        when(usuarioRepository.countByActivoTrue()).thenReturn(0L);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var passwordEncoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        when(passwordEncoder.encode(any())).thenReturn("hash");

        controller = new UsuarioController(
                usuarioRepository,
                mock(ClinicaRepository.class),
                mock(UsuarioTurno24HorasRepository.class),
                passwordEncoder,
                mock(RegistroActividadService.class),
                mock(org.springframework.security.core.session.SessionRegistry.class)
        );
    }

    @Test
    void rechazaInventarioPadreSinSubmodulos() {
        Usuario usuario = baseUsuario();
        usuario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.INVENTARIO_GENERAL)));

        Model model = new ExtendedModelMap();
        String view = controller.crear(usuario, null, null, new RedirectAttributesModelMap(), model, null);

        assertThat(view).isEqualTo("usuarios/form");
        assertThat(model.getAttribute("error"))
                .isEqualTo("Si habilitas Inventario General, debes seleccionar al menos 1 submódulo de inventario para ese usuario.");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void permitePadreContabilidadSinSubmodulos() {
        Usuario usuario = baseUsuario();
        usuario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.CONTABILIDAD)));

        String view = controller.crear(usuario, null, null, new RedirectAttributesModelMap(), new ExtendedModelMap(), null);

        assertThat(view).isEqualTo("redirect:/usuarios");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getModulosHabilitados()).containsExactly(ModuloSistema.CONTABILIDAD);
    }

    @Test
    void agregarSubmoduloTambienAgregaPadre() {
        Usuario usuario = baseUsuario();
        usuario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.CONT_NOMINA)));

        String view = controller.crear(usuario, null, null, new RedirectAttributesModelMap(), new ExtendedModelMap(), null);

        assertThat(view).isEqualTo("redirect:/usuarios");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getModulosHabilitados())
                .contains(ModuloSistema.CONTABILIDAD, ModuloSistema.CONT_NOMINA);
    }

    @Test
    void rechazaSubmoduloComoModuloInicial() {
        Usuario usuario = baseUsuario();
        usuario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.CONTABILIDAD, ModuloSistema.CONT_NOMINA)));
        usuario.setModuloInicial(ModuloSistema.CONT_NOMINA);

        Model model = new ExtendedModelMap();
        String view = controller.crear(usuario, null, null, new RedirectAttributesModelMap(), model, null);

        assertThat(view).isEqualTo("usuarios/form");
        assertThat(model.getAttribute("error"))
                .isEqualTo("El módulo inicial no puede ser un submódulo. Debe ser un módulo principal habilitado para este usuario.");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void alEditarRestableceModuloInicialSiFueDeshabilitado() {
        Usuario persistido = baseUsuario();
        persistido.setModuloInicial(ModuloSistema.INVENTARIO_GENERAL);
        persistido.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(
                ModuloSistema.INVENTARIO_GENERAL,
                ModuloSistema.INV_ENFERMERIA
        )));
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(persistido));

        Usuario formulario = baseUsuario();
        formulario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.PACIENTES)));
        formulario.setModuloInicial(ModuloSistema.INVENTARIO_GENERAL);

        String view = controller.actualizar(
                7L,
                formulario,
                null,
                null,
                new RedirectAttributesModelMap(),
                new ExtendedModelMap(),
                null
        );

        assertThat(view).isEqualTo("redirect:/usuarios");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getModulosHabilitados()).containsExactly(ModuloSistema.PACIENTES);
        assertThat(captor.getValue().getModuloInicial()).isNull();
    }

    @Test
    void alEditarPermiteCambiarDeAdminASecretariaConAccesos() {
        Usuario persistido = baseUsuario();
        persistido.setRol("ADMIN");
        persistido.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(
                ModuloSistema.PACIENTES,
                ModuloSistema.CITAS
        )));
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(persistido));

        Usuario formulario = baseUsuario();
        formulario.setRol("SECRETARIA");
        formulario.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(
                ModuloSistema.PACIENTES,
                ModuloSistema.CITAS
        )));
        formulario.setModuloInicial(ModuloSistema.PACIENTES);

        String view = controller.actualizar(
                8L,
                formulario,
                null,
                null,
                new RedirectAttributesModelMap(),
                new ExtendedModelMap(),
                null
        );

        assertThat(view).isEqualTo("redirect:/usuarios");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getRol()).isEqualTo("SECRETARIA");
        assertThat(captor.getValue().getModulosHabilitados())
                .containsExactlyInAnyOrder(ModuloSistema.PACIENTES, ModuloSistema.CITAS);
        assertThat(captor.getValue().getModuloInicial()).isEqualTo(ModuloSistema.PACIENTES);
    }

    @Test
    void formularioHttpGuardaPermisosExactosDeJocastan() throws Exception {
        Usuario persistido = baseUsuario();
        persistido.setUsername("JOCASTAN");
        persistido.setRol("FARMACIA");
        persistido.setModuloInicial(ModuloSistema.FARMACIA);
        persistido.setModulosHabilitados(new LinkedHashSet<>(java.util.Set.of(ModuloSistema.FARMACIA)));
        when(usuarioRepository.findById(6L)).thenReturn(Optional.of(persistido));

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(multipart("/usuarios/{id}", 6L)
                        .param("nombreCompleto", "JOCASTAN")
                        .param("username", "JOCASTAN")
                        .param("rol", "FARMACIA")
                        .param("activo", "true")
                        .param("moduloInicial", "FARMACIA")
                        .param(
                                "modulosHabilitados",
                                "PACIENTES",
                                "INVENTARIO_GENERAL",
                                "INV_FARMACIA_INTERNA"
                        ))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getModulosHabilitados())
                .containsExactlyInAnyOrder(
                        ModuloSistema.PACIENTES,
                        ModuloSistema.INVENTARIO_GENERAL,
                        ModuloSistema.INV_FARMACIA_INTERNA
                );
    }

    private Usuario baseUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto("Usuario Demo");
        usuario.setUsername("demo");
        usuario.setRol("RECEPCION");
        usuario.setActivo(true);
        usuario.setPasswordPlain("123456");
        return usuario;
    }
}
