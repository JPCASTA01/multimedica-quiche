package com.medident.medident.config;

import com.medident.medident.controllers.InventarioSolicitudController;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(InventarioSolicitudSecurityMvcTest.Config.class)
@WebAppConfiguration
class InventarioSolicitudSecurityMvcTest {
    @Autowired WebApplicationContext context;
    @Autowired InventarioSolicitudService service;
    @Autowired UsuarioRepository usuarios;
    MockMvc mvc;
    Usuario usuario;
    @BeforeEach void setup() {
        reset(service, usuarios);
        usuario = new Usuario(); usuario.setUsername("enfermera");
        when(usuarios.findByUsername("enfermera")).thenReturn(Optional.of(usuario));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void ocultarSinCsrfOConTokenInvalidoEsRechazado() throws Exception {
        mvc.perform(post("/solicitudes-inventario/enfermeria/4/ocultar").with(user("enfermera")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/solicitudes-inventario/enfermeria/4/ocultar").with(user("enfermera")).with(csrf().useInvalidToken()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?error"));
        verifyNoInteractions(service);
    }
    @Test void ocultarRequiereSesion() throws Exception {
        mvc.perform(post("/solicitudes-inventario/enfermeria/4/ocultar").with(csrf()))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(service);
    }
    @Test void ocultarConSesionYCsrfLlegaAlServicioConElUsuarioAutenticado() throws Exception {
        mvc.perform(post("/solicitudes-inventario/enfermeria/4/ocultar").with(user("enfermera")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ok").value(true));
        verify(service).ocultar(usuario, "enfermeria", 4L);
    }
    @Test void nuevaDevolucionRequiereCsrfYConservaTipo() throws Exception {
        var tipo = com.medident.medident.model.InventarioSolicitud.Tipo.DEVOLUCION;
        mvc.perform(post("/solicitudes-inventario/enfermeria").with(user("enfermera"))
                .param("tipo", "DEVOLUCION").param("personaRecibe", "Persona")
                .param("medicamentoIds", "1").param("cantidades", "3").param("idempotencyKey", "key"))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(service);
        when(service.crear(eq(usuario), eq("enfermeria"), isNull(), eq("Persona"),
                eq(java.util.List.of(1L)), eq(java.util.List.of(3)), eq("key"), eq(tipo))).thenReturn(9L);
        mvc.perform(post("/solicitudes-inventario/enfermeria").with(user("enfermera")).with(csrf())
                .param("tipo", "DEVOLUCION").param("personaRecibe", "Persona")
                .param("medicamentoIds", "1").param("cantidades", "3").param("idempotencyKey", "key"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(9));
        verify(service).crear(usuario, "enfermeria", null, "Persona", java.util.List.of(1L), java.util.List.of(3), "key", tipo);
    }

    @Test void rechazarSinMotivoConSesionYCsrf() throws Exception {
        mvc.perform(post("/solicitudes-inventario/general/4/rechazar").with(user("enfermera")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ok").value(true));
        verify(service).rechazar(usuario, 4L, "");
    }

    @Test void rechazarSinCsrfNoLlegaAlServicio() throws Exception {
        mvc.perform(post("/solicitudes-inventario/general/4/rechazar").with(user("enfermera")))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(service);
    }

    @Test void tipoInvalidoNoLlegaAlServicio() throws Exception {
        mvc.perform(post("/solicitudes-inventario/enfermeria").with(user("enfermera")).with(csrf())
                .param("tipo", "OTRO").param("personaRecibe", "Persona")
                .param("medicamentoIds", "1").param("cantidades", "3").param("idempotencyKey", "key"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Configuration @EnableWebMvc @EnableWebSecurity
    @Import({SecurityConfig.class, InventarioSolicitudController.class})
    static class Config {
        @Bean InventarioSolicitudService solicitudes() { return mock(InventarioSolicitudService.class); }
        @Bean InventarioHistorialService historial() { return mock(InventarioHistorialService.class); }
        @Bean UsuarioRepository usuarios() { return mock(UsuarioRepository.class); }
        @Bean UserDetailsServiceImpl users() { return mock(UserDetailsServiceImpl.class); }
        @Bean RegistroActividadService activity() { return mock(RegistroActividadService.class); }
        @Bean LoginRateLimitService loginLimits() { return mock(LoginRateLimitService.class); }
        @Bean ApiRateLimitService apiLimits() { return mock(ApiRateLimitService.class); }
    }
}
