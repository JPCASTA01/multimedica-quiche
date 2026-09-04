package com.medident.medident.config;

import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.controllers.GlobalUserModelAdvice;
import com.medident.medident.services.ApiRateLimitService;
import com.medident.medident.services.LoginRateLimitService;
import com.medident.medident.services.RegistroActividadService;
import com.medident.medident.services.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = SecurityConfigApiAuthorizationTest.TestApiController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GlobalUserModelAdvice.class)
)
@AutoConfigureMockMvc(addFilters = true)
@Import(SecurityConfig.class)
class SecurityConfigApiAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;
    @MockBean
    private UsuarioRepository usuarioRepository;
    @MockBean
    private RegistroActividadService registroActividadService;
    @MockBean
    private LoginRateLimitService loginRateLimitService;
    @MockBean
    private ApiRateLimitService apiRateLimitService;

    @BeforeEach
    void setUp() {
        when(usuarioRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(apiRateLimitService.permitido(any(), any())).thenReturn(true);
    }

    @Test
    void sondeoWordpressResponde404AntesDeCsrfSinAuditoriaPersistente() throws Exception {
        mockMvc.perform(post("/blog/wordpress/wp-json/batch/v1"))
                .andExpect(status().isNotFound());

        verify(registroActividadService, never())
                .registrarAccesoDenegado(any(), anyString(), anyString());
    }

    @Test
    void apiPacientesRequierePermisoDeModulo() throws Exception {
        mockMvc.perform(get("/api/pacientes")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_PACIENTES"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/pacientes")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CITAS"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
    }

    @Test
    void apiNoDeclaradaQuedaDenegadaPorDefecto() throws Exception {
        mockMvc.perform(get("/api/no-declarada")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
    }

    @Test
    void correccionCuentaExigeModuloCsrfYAplicaRateLimit() throws Exception {
        var historial = user("historial").authorities(new SimpleGrantedAuthority("MOD_HISTORIAL_FINANCIERO"));
        var sinPermiso = user("citas").authorities(new SimpleGrantedAuthority("MOD_CITAS"));

        mockMvc.perform(get("/api/cuentas-cerradas/hospitalaria/demo").with(historial))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/cuentas-cerradas/hospitalaria/demo").with(sinPermiso))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
        mockMvc.perform(post("/api/cuentas-cerradas/hospitalaria/demo").with(historial).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/cuentas-cerradas/hospitalaria/demo").with(historial))
                .andExpect(status().is3xxRedirection());

        when(apiRateLimitService.permitido(any(), any())).thenReturn(false);
        mockMvc.perform(post("/api/cuentas-cerradas/hospitalaria/demo").with(historial).with(csrf()))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void rateLimitApiResponde429CuandoSeSuperaLimite() throws Exception {
        when(apiRateLimitService.permitido(any(), any())).thenReturn(false);

        mockMvc.perform(get("/api/pacientes")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_PACIENTES"))))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void apiDoctoresYFarmaciaExternaRespetanPermisosPorModulo() throws Exception {
        mockMvc.perform(get("/api/doctores")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CIRUGIAS"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/doctores")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_PACIENTES"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/api/farmacia-externa/medicamentos")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_FARMACIA"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/farmacia-externa/medicamentos")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CITAS"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
    }

    @Test
    void permisosDeCuentaPermitenApisDeInventarioYPostDeAgregar() throws Exception {
        var gastosMedicos = user("enfermeria-gm")
                .authorities(new SimpleGrantedAuthority("ROLE_ENFERMERIA"),
                        new SimpleGrantedAuthority("MOD_GASTOS_MEDICOS"));
        var emergencia = user("enfermeria-em")
                .authorities(new SimpleGrantedAuthority("ROLE_ENFERMERIA"),
                        new SimpleGrantedAuthority("MOD_EMERGENCIA_247"));

        mockMvc.perform(get("/api/enfermeria/inventario").with(gastosMedicos))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/inventario-sala-operaciones").with(gastosMedicos))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/inventario-uso-paciente-interno").with(emergencia))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/inventario-carrito-rojo").with(emergencia))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/emergencia/farmacia-externa/buscar").with(emergencia))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/gastos-medicos/habitaciones/1/gastos-farmacia/agregar")
                        .with(gastosMedicos).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/1/gastos-farmacia/agregar")
                        .with(emergencia).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
    }

    @Test
    void modulosPadrePermitenPortadaPeroNoSubrutasSinSubmodulo() throws Exception {
        mockMvc.perform(get("/contabilidad")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CONTABILIDAD"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/contabilidad/nomina")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CONTABILIDAD"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/general")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_GENERAL"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/general/backup")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_GENERAL"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/certificaciones")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CERTIFICACIONES"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/recetas")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CERTIFICACIONES"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
    }

    @Test
    void submodulosAutorizanSusRutasFuncionales() throws Exception {
        mockMvc.perform(get("/contabilidad/nomina")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CONT_NOMINA"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/general/backup")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_GENERAL_BACKUP"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/certificaciones/buena-salud")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_CERT_BUENA_SALUD"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(get("/recetas")
                        .with(user("demo").authorities(new SimpleGrantedAuthority("MOD_RECETAS"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
    }

    @Test
    void cirugiaMenorTienePermisoIndependienteYApisCompartidas() throws Exception {
        var cirugiaMenor = user("cirugia-menor")
                .authorities(new SimpleGrantedAuthority("MOD_CIRUGIA_MENOR"));
        var emergencia = user("emergencia")
                .authorities(new SimpleGrantedAuthority("MOD_EMERGENCIA_247"));

        mockMvc.perform(get("/cirugia-menor").with(cirugiaMenor))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/api/pacientes").with(cirugiaMenor))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/inventario-sala-operaciones").with(cirugiaMenor))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/emergencia/farmacia-externa/buscar").with(cirugiaMenor))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/emergencia").with(cirugiaMenor))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
        mockMvc.perform(get("/cirugia-menor").with(emergencia))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
        mockMvc.perform(post("/cirugia-menor/1/eliminar-base").with(cirugiaMenor).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
    }

    @Test
    void configuracionBasePermiteModuloPeroEliminarRequiereAdmin() throws Exception {
        var usuarioEmergencia = user("emergencia")
                .authorities(new SimpleGrantedAuthority("MOD_EMERGENCIA_247"));
        var usuarioGastosMedicos = user("gastos-medicos")
                .authorities(new SimpleGrantedAuthority("MOD_GASTOS_MEDICOS"));
        var admin = user("admin")
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));

        mockMvc.perform(get("/emergencia/nueva").with(usuarioEmergencia))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/nueva").with(usuarioEmergencia).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/emergencia/1/editar").with(usuarioEmergencia))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/habitaciones").with(usuarioEmergencia).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/1/eliminar-base").with(usuarioEmergencia).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/gastos-medicos/habitaciones/nueva").with(usuarioGastosMedicos))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/gastos-medicos/habitaciones/1/editar").with(usuarioGastosMedicos))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/gastos-medicos/habitaciones").with(usuarioGastosMedicos).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/gastos-medicos/habitaciones/1/eliminar-base").with(usuarioGastosMedicos).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/emergencia/nueva").with(usuarioGastosMedicos))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));
        mockMvc.perform(get("/gastos-medicos/habitaciones/nueva").with(usuarioEmergencia))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(get("/emergencia/nueva").with(admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/nueva").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/emergencia/1/editar").with(admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/habitaciones").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/gastos-medicos/habitaciones/nueva").with(admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(get("/gastos-medicos/habitaciones/1/editar").with(admin))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/gastos-medicos/habitaciones").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/gastos-medicos/habitaciones/1/eliminar-base").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
        mockMvc.perform(post("/emergencia/1/eliminar-base").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));
    }

    @Test
    void trasladoCuentaPermiteGastosMedicosYExigeCsrf() throws Exception {
        var usuarioGastosMedicos = user("gastos-medicos")
                .authorities(new SimpleGrantedAuthority("MOD_GASTOS_MEDICOS"));
        var usuarioSinPermiso = user("citas")
                .authorities(new SimpleGrantedAuthority("MOD_CITAS"));

        mockMvc.perform(post("/gastos-medicos/habitaciones/101/trasladar")
                        .with(usuarioGastosMedicos)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inicio"));

        mockMvc.perform(post("/gastos-medicos/habitaciones/101/trasladar")
                        .with(usuarioSinPermiso)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso-denegado"));

        mockMvc.perform(post("/gastos-medicos/habitaciones/101/trasladar")
                        .with(usuarioGastosMedicos))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @RestController
    @RequestMapping
    public static class TestApiController {
        @GetMapping(value = "/pacientes", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> pacientes() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/doctores", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> doctores() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/farmacia-externa/medicamentos", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> farmaciaExterna() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/contabilidad", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> contabilidad() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/contabilidad/nomina", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> contabilidadNomina() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/general", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> general() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/general/backup", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> generalBackup() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/certificaciones", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> certificaciones() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/certificaciones/buena-salud", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> certificacionesBuenaSalud() {
            return Map.of("ok", true);
        }

        @GetMapping(value = "/recetas", produces = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, Object> recetas() {
            return Map.of("ok", true);
        }
    }
}
