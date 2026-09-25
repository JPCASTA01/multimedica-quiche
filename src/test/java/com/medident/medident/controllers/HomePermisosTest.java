package com.medident.medident.controllers;

import com.medident.medident.config.SecurityModelAdvice;
import com.medident.medident.controller.HomeController;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.GmHabitacionService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HomePermisosTest {
    @ParameterizedTest
    @ValueSource(strings = {"/", "/inicio"})
    void inicioConservaPermisosDelAdvice(String ruta) throws Exception {
        var usuarios = mock(UsuarioRepository.class);
        var usuario = mock(Usuario.class);
        var clinica = mock(Clinica.class);
        when(usuario.getClinica()).thenReturn(clinica);
        when(clinica.getId()).thenReturn(1L);
        when(usuarios.findByUsername("operador")).thenReturn(Optional.of(usuario));
        var controller = new HomeController(mock(CitaRepository.class),
                mock(CalProcedimientoRepository.class), usuarios, mock(GmHabitacionService.class));
        var advice = new SecurityModelAdvice();
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(advice).build();

        for (String[] roles : new String[][] {
                {"ROLE_USER"}, {"ROLE_USER", "MOD_PACIENTES"}, {"ROLE_ADMIN"}}) {
            var auth = new UsernamePasswordAuthenticationToken("operador", "unused",
                    AuthorityUtils.createAuthorityList(roles));
            Set<String> permisos = advice.modulosPermitidos(auth);
            var resultado = mvc.perform(get(ruta).principal(auth))
                    .andExpect(status().isOk())
                    .andExpect(view().name("index"))
                    .andExpect(model().attribute("esAdmin", advice.esAdmin(auth)))
                    .andExpect(model().attribute("modulosPermitidos", permisos))
                    .andReturn();
            try (var fixture = new TemplateAssetRenderingTest.Fixture()) {
                fixture.context.setVariables(resultado.getModelAndView().getModel());
                fixture.context.setVariable("alertasStockCount", 0);
                fixture.context.setVariable("alertasStock", java.util.List.of());
                fixture.context.setVariable("alertasStockAccionesMasivas", java.util.List.of());
                String sidebar = fixture.engine.process("layout/sidebar", fixture.context);
                String topbar = fixture.engine.process("layout/topbar", fixture.context);
                assertThat(sidebar).contains("href=\"/inicio\"");
                if (advice.esAdmin(auth)) {
                    assertThat(sidebar).contains("href=\"/emergencia\"");
                    assertThat(topbar).contains("href=\"/pacientes\"", "href=\"/solicitudes-inventario/general\"");
                } else {
                    assertThat(sidebar).doesNotContain("href=\"/emergencia\"");
                    assertThat(topbar).doesNotContain("href=\"/solicitudes-inventario/general\"");
                    assertThat(topbar.contains("href=\"/pacientes\""))
                            .isEqualTo(permisos.contains("PACIENTES"));
                }
            }
        }
    }
}
