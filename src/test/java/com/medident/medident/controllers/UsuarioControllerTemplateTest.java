package com.medident.medident.controllers;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import com.medident.medident.services.RegistroActividadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = UsuarioController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = GlobalUserModelAdvice.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
@org.springframework.context.annotation.Import(com.medident.medident.config.PublicAssetCacheHeaders.class)
class UsuarioControllerTemplateTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsuarioRepository usuarioRepository;
    @MockBean
    private ClinicaRepository clinicaRepository;
    @MockBean
    private UsuarioTurno24HorasRepository usuarioTurno24HorasRepository;
    @MockBean
    private PasswordEncoder passwordEncoder;
    @MockBean
    private RegistroActividadService registroActividadService;
    @MockBean
    private SessionRegistry sessionRegistry;

    @Test
    void editarRenderizaUnSoloFormularioPostAsociadoAlBotonGuardar() throws Exception {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 6L);
        usuario.setNombreCompleto("JOCASTAN");
        usuario.setUsername("JOCASTAN");
        usuario.setRol("FARMACIA");
        usuario.setActivo(true);
        usuario.setModuloInicial(ModuloSistema.FARMACIA);
        usuario.setModulosHabilitados(new LinkedHashSet<>(List.of(ModuloSistema.FARMACIA)));

        when(usuarioRepository.findById(6L)).thenReturn(Optional.of(usuario));
        when(clinicaRepository.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/usuarios/6/editar")
                        .requestAttr(
                                "_csrf",
                                new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "token-prueba")
                        ))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "<form id=\"usuarioForm\""
                )))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "action=\"/usuarios/6\""
                )))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "form=\"usuarioForm\""
                )))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "id=\"guardarUsuarioBtn\""
                )))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "formnovalidate=\"formnovalidate\""
                )))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("usuariosValidationModal")
                )));
    }

    @Test
    void urlDeActualizacionAbiertaPorGetRegresaAlFormularioDeEdicion() throws Exception {
        mockMvc.perform(get("/usuarios/6"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/6/editar"));
    }
}
