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

            // ✅ FIX #11:
            // Si el usuario NO tiene el módulo inicial (o no es ADMIN), caer a /inicio.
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
                        // ✅ Recursos estáticos públicos
                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/img/**",
                                "/images/**",
                                "/webjars/**",
                                "/favicon.ico",
                                "/uploads/**"
                        ).permitAll()

                        // ✅ Públicas
                        .requestMatchers("/login", "/error", "/acceso-denegado").permitAll()

                        // ✅ API (autocomplete farmacia interna) - NO PUBLICO
                        .requestMatchers(HttpMethod.GET, "/api/farmacia-interna/medicamentos")
                        .hasAnyAuthority("MOD_FARMACIA", "MOD_INVENTARIO_GENERAL")

                        // ✅ Inicio (dashboard)
                        .requestMatchers("/inicio").authenticated()

                        // ✅ ADMIN ONLY (configuración de usuarios)
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")

                        // === Permisos por módulo ===
                        .requestMatchers("/pacientes/**").hasAuthority("MOD_PACIENTES")
                        .requestMatchers("/citas/**").hasAuthority("MOD_CITAS")
                        .requestMatchers("/cirugias/**").hasAuthority("MOD_CIRUGIAS")

                        // Farmacia Atención
                        .requestMatchers("/farmacia/**").hasAuthority("MOD_FARMACIA")

                        // Inventario General
                        .requestMatchers("/medicamentos/**").hasAuthority("MOD_INVENTARIO_GENERAL")

                        .requestMatchers("/historial-financiero/**").hasAuthority("MOD_HISTORIAL_FINANCIERO")
                        .requestMatchers("/emergencia/**").hasAuthority("MOD_EMERGENCIA_247")
                        .requestMatchers("/gastos-medicos/**").hasAuthority("MOD_GASTOS_MEDICOS")
                        .requestMatchers("/general/**").hasAuthority("MOD_GENERAL")
                        .requestMatchers("/certificaciones/**").hasAuthority("MOD_CERTIFICACIONES")

                        // ✅ Agenda
                        .requestMatchers("/agenda-hospital/**").hasAuthority("MOD_AGENDA")
                        .requestMatchers("/agenda/**").hasAuthority("MOD_AGENDA")

                        // Legacy
                        .requestMatchers("/proveedores/**").hasAuthority("MOD_PROVEEDORES")
                        .requestMatchers("/clinicas/**").hasAuthority("MOD_CLINICAS")
                        .requestMatchers("/recetas/**").hasAuthority("MOD_RECETAS")

                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler(accessDeniedHandler())
                )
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
                );

        return http.build();
    }

    private String mapModuloToPath(ModuloSistema modulo) {
        return switch (modulo) {
            case PACIENTES -> "/pacientes";
            case CITAS -> "/citas";
            case CIRUGIAS -> "/cirugias";
            case FARMACIA -> "/farmacia/atencion";
            case INVENTARIO_GENERAL -> "/medicamentos";
            case HISTORIAL_FINANCIERO -> "/historial-financiero";
            case EMERGENCIA_247 -> "/emergencia";
            case GASTOS_MEDICOS -> "/gastos-medicos/habitaciones";
            case GENERAL -> "/general";
            case CERTIFICACIONES -> "/certificaciones";
            case AGENDA -> "/agenda-hospital";
            case USUARIOS -> "/usuarios";
            case PROVEEDORES -> "/proveedores";
            case CLINICAS -> "/clinicas";
            case RECETAS -> "/recetas";
        };
    }
}
