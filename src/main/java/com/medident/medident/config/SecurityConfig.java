package com.medident.medident.config;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.UserDetailsServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;
import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;
    private final UsuarioRepository usuarioRepository;

    public SecurityConfig(UserDetailsServiceImpl userDetailsService, UsuarioRepository usuarioRepository) {
        this.userDetailsService = userDetailsService;
        this.usuarioRepository = usuarioRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String username = authentication.getName();

            Optional<Usuario> opt = usuarioRepository.findByUsername(username);
            if (opt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/inicio");
                return;
            }

            Usuario u = opt.get();
            ModuloSistema moduloInicial = u.getModuloInicial();

            String target = "/inicio";
            if (moduloInicial != null) {
                if (u.esAdmin() || u.tieneModulo(moduloInicial)) {
                    target = mapModuloToPath(moduloInicial);
                }
            }

            HttpSession session = request.getSession(false);
            if (session != null) {
                session.removeAttribute("LOGIN_ERROR_MSG");
            }

            response.sendRedirect(request.getContextPath() + target);
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return new AuthenticationFailureHandler() {
            @Override
            public void onAuthenticationFailure(HttpServletRequest request,
                                                HttpServletResponse response,
                                                AuthenticationException exception) throws IOException, ServletException {

                String msg = "Usuario o contraseña incorrectos.";

                if (exception instanceof DisabledException) {
                    msg = exception.getMessage();
                    if (msg == null || msg.isBlank()) {
                        msg = "Acceso no permitido. Contacta a tu administrador.";
                    }
                }

                request.getSession(true).setAttribute("LOGIN_ERROR_MSG", msg);
                response.sendRedirect(request.getContextPath() + "/login?error");
            }
        };
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            HttpSession session = request.getSession(true);
            session.setAttribute("DENIED_PATH", request.getRequestURI());
            response.sendRedirect(request.getContextPath() + "/acceso-denegado");
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/img/**",
                                "/images/**",
                                "/webjars/**",
                                "/favicon.ico",
                                "/uploads/**"
                        ).permitAll()

                        .requestMatchers("/login", "/error", "/acceso-denegado").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/farmacia-interna/medicamentos")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_FARMACIA", "MOD_INVENTARIO_GENERAL")

                        .requestMatchers(HttpMethod.GET, "/api/enfermeria/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_FARMACIA", "MOD_INVENTARIO_GENERAL")

                        .requestMatchers("/inicio").authenticated()

                        .requestMatchers("/usuarios/**").hasAuthority("ROLE_ADMIN")

                        .requestMatchers("/pacientes/**").hasAnyAuthority("ROLE_ADMIN", "MOD_PACIENTES")

                        // TODO lo relacionado con Agenda/Calendario/Consultas sigue viviendo en /citas/**
                        .requestMatchers("/citas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")

                        .requestMatchers("/cirugias/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CIRUGIAS")
                        .requestMatchers("/farmacia/**").hasAnyAuthority("ROLE_ADMIN", "MOD_FARMACIA")

                        .requestMatchers(
                                "/medicamentos/**",
                                "/inventario/sala-operaciones/**",
                                "/api/inventario-sala-operaciones/**"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_INVENTARIO_GENERAL")

                        .requestMatchers("/historial-financiero/**").hasAnyAuthority("ROLE_ADMIN", "MOD_HISTORIAL_FINANCIERO")
                        .requestMatchers("/emergencia/**").hasAnyAuthority("ROLE_ADMIN", "MOD_EMERGENCIA_247")
                        .requestMatchers("/gastos-medicos/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GASTOS_MEDICOS")
                        .requestMatchers("/general/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL")
                        .requestMatchers("/certificaciones/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CERTIFICACIONES")

                        .requestMatchers("/agenda-hospital/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")
                        .requestMatchers("/agenda/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")

                        .requestMatchers("/proveedores/**").hasAnyAuthority("ROLE_ADMIN", "MOD_PROVEEDORES")
                        .requestMatchers("/clinicas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CLINICAS")
                        .requestMatchers("/recetas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_RECETAS")

                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex.accessDeniedHandler(accessDeniedHandler()))
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler(authenticationSuccessHandler())
                        .failureHandler(authenticationFailureHandler())
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/imagenes-paciente/**")
                        .ignoringRequestMatchers("/api/**")
                        .ignoringRequestMatchers("/pacientes/*/laboratorios")
                        .ignoringRequestMatchers("/pacientes/*/imagenes-varias")
                );

        return http.build();
    }

    private String mapModuloToPath(ModuloSistema modulo) {
        return switch (modulo) {
            case PACIENTES -> "/pacientes";
            case CITAS -> "/citas";
            case CONSULTAS -> "/citas/consultas"; // por compatibilidad actual
            case CIRUGIAS -> "/cirugias";
            case FARMACIA -> "/farmacia/atencion";
            case INVENTARIO_GENERAL -> "/medicamentos";
            case HISTORIAL_FINANCIERO -> "/historial-financiero";
            case EMERGENCIA_247 -> "/emergencia";
            case GASTOS_MEDICOS -> "/gastos-medicos/habitaciones";
            case GENERAL -> "/general";
            case CERTIFICACIONES -> "/certificaciones";
            case AGENDA -> "/citas"; // legacy
            case USUARIOS -> "/usuarios";
            case PROVEEDORES -> "/proveedores";
            case CLINICAS -> "/clinicas";
            case RECETAS -> "/recetas";
        };
    }
}