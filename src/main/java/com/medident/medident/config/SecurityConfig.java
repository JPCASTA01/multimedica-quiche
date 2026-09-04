package com.medident.medident.config;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.LoginRateLimitService;
import com.medident.medident.services.ApiRateLimitService;
import com.medident.medident.services.RegistroActividadService;
import com.medident.medident.services.UserDetailsServiceImpl;
import com.medident.medident.security.BlockedProbePathFilter;
import com.medident.medident.security.ClientIpResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String LOGIN_ERROR_MSG = "Usuario o contrase\u00f1a incorrectos.";
    private static final String LOGIN_ACCESS_DENIED_MSG = "Acceso no permitido. Contacta a tu administrador.";
    private static final String LOGIN_USER_INACTIVE_MSG = "Acceso denegado: usuario inactivo. Contacta al administrador.";
    private static final String LOGIN_NO_ACTIVE_SHIFT_MSG = "Acceso denegado: no tiene turno activo.";
    private static final String LOGIN_OUT_OF_HOURS_MSG = "Acceso denegado: fuera del horario permitido.";
    private static final String LOGIN_DAY_NOT_ALLOWED_MSG = "Acceso denegado: d\u00eda no permitido.";
    private static final String LOGIN_TEMPORARY_LOCK_MSG = "Bloqueo temporal de seguridad por intentos fallidos. Intenta nuevamente en 5 minutos.";
    private static final String LOGIN_CSRF_MSG = "La p\u00e1gina venci\u00f3 o cambi\u00f3 la sesi\u00f3n. Vuelve a intentarlo.";

    private static final int MAX_SESIONES_ADMIN = 5;
    private static final int MAX_SESIONES_USUARIO = 3;

    private static final String STATIC_CACHE_CONTROL = "public, max-age=31536000, immutable";

    private final UserDetailsServiceImpl userDetailsService;
    private final UsuarioRepository usuarioRepository;
    private final RegistroActividadService registroActividadService;
    private final LoginRateLimitService loginRateLimitService;
    private final ApiRateLimitService apiRateLimitService;
    private final ClientIpResolver clientIpResolver;
    private final boolean blockedProbePathsEnabled;

    private final SessionRegistry sessionRegistry = new SessionRegistryImpl();

    @Autowired
    public SecurityConfig(UserDetailsServiceImpl userDetailsService,
                          UsuarioRepository usuarioRepository,
                          RegistroActividadService registroActividadService,
                          LoginRateLimitService loginRateLimitService,
                          ApiRateLimitService apiRateLimitService,
                          @Value("${medident.security.client-ip.mode:shadow}") String clientIpMode,
                          @Value("${medident.security.blocked-probe-paths.enabled:true}") boolean blockedProbePathsEnabled) {
        this.userDetailsService = userDetailsService;
        this.usuarioRepository = usuarioRepository;
        this.registroActividadService = registroActividadService;
        this.loginRateLimitService = loginRateLimitService;
        this.apiRateLimitService = apiRateLimitService;
        this.clientIpResolver = new ClientIpResolver(clientIpMode);
        this.blockedProbePathsEnabled = blockedProbePathsEnabled;
    }

    public SecurityConfig(UserDetailsServiceImpl userDetailsService,
                          UsuarioRepository usuarioRepository,
                          RegistroActividadService registroActividadService,
                          LoginRateLimitService loginRateLimitService,
                          ApiRateLimitService apiRateLimitService) {
        this(userDetailsService, usuarioRepository, registroActividadService, loginRateLimitService,
                apiRateLimitService, "shadow", true);
    }

    @Bean
    public ClientIpResolver clientIpResolver() {
        return clientIpResolver;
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
    public SessionRegistry sessionRegistry() {
        return sessionRegistry;
    }

    @Bean
    public ServletListenerRegistrationBean<HttpSessionEventPublisher> httpSessionEventPublisher() {
        return new ServletListenerRegistrationBean<>(new HttpSessionEventPublisher());
    }

    @Bean
    public OncePerRequestFilter loginRateLimitPreAuthFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                return !esPostLogin(request);
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {

                String username = request.getParameter("username");
                String ip = extraerIp(request);

                LoginRateLimitService.EstadoLogin estado = loginRateLimitService.evaluarEstado(username, ip);
                if (!estado.bloqueado()) {
                    filterChain.doFilter(request, response);
                    return;
                }

                registroActividadService.registrarLoginFallido(
                        username,
                        estado.motivoAuditoria(),
                        ip
                );

                redirigirLoginConMensaje(
                        request,
                        response,
                        loginRateLimitService.mensajeVisibleBloqueo(estado)
                );
            }
        };
    }

    @Bean
    public OncePerRequestFilter staticResourcesCacheFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                if (!HttpMethod.GET.matches(request.getMethod())) {
                    return true;
                }

                String path = request.getRequestURI();
                String contextPath = request.getContextPath();

                if (contextPath != null && !contextPath.isBlank() && path.startsWith(contextPath)) {
                    path = path.substring(contextPath.length());
                }

                return !esRecursoEstaticoCacheable(path);
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {

                filterChain.doFilter(request, response);

                if (response.isCommitted()) {
                    return;
                }

                response.setHeader(HttpHeaders.CACHE_CONTROL, STATIC_CACHE_CONTROL);
                response.setHeader(HttpHeaders.PRAGMA, "");
                response.setDateHeader(HttpHeaders.EXPIRES, System.currentTimeMillis() + 31536000000L);
            }
        };
    }

    @Bean
    public OncePerRequestFilter apiRateLimitFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                String path = request.getRequestURI();
                if (path != null && path.startsWith("/api/cuentas-cerradas/")
                        && HttpMethod.POST.matches(request.getMethod())) {
                    return false;
                }
                if (!HttpMethod.GET.matches(request.getMethod())) {
                    return true;
                }
                return path == null || !(path.startsWith("/api/pacientes")
                        || path.startsWith("/api/doctores")
                        || path.startsWith("/api/honorarios/coincidencia-doctor")
                        || path.startsWith("/api/farmacia-externa/medicamentos"));
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                    throws ServletException, IOException {
                String ip = extraerIp(request);
                String path = request.getRequestURI();

                if (!apiRateLimitService.permitido(ip, path)) {
                    registroActividadService.registrarApiRateLimitBloqueo(path, ip);
                    response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Demasiadas solicitudes. Intenta nuevamente en un minuto.\"}");
                    return;
                }

                filterChain.doFilter(request, response);
            }
        };
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String username = authentication.getName();
            String ip = extraerIp(request);

            Optional<Usuario> opt = usuarioRepository.findByUsername(username);
            if (opt.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/inicio");
                return;
            }

            Usuario usuario = opt.get();

            expirarSesionMasAntiguaSiExcedeLimite(authentication, usuario, obtenerSesionActualId(request));

            loginRateLimitService.registrarLoginExitoso(username, ip);

            ModuloSistema moduloInicial = usuario.getModuloInicial();

            String target = "/inicio";
            if (moduloInicial != null && puedeEntrarAlModuloInicial(usuario, moduloInicial)) {
                target = mapModuloToPath(moduloInicial);
            }

            HttpSession session = request.getSession(false);
            if (session != null) {
                session.removeAttribute("LOGIN_ERROR_MSG");
            }

            registroActividadService.registrarLoginExitoso(usuario, ip);
            response.sendRedirect(request.getContextPath() + target);
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            String usernameIntentado = request.getParameter("username");
            String ip = extraerIp(request);

            String motivoReal = resolverMotivoRealDeFallo(exception);
            String mensajeVisible = resolverMensajeVisibleDeFallo(exception);

            LoginRateLimitService.EstadoLogin estado = loginRateLimitService.registrarIntentoFallido(
                    usernameIntentado,
                    ip
            );

            String motivoAuditoria = motivoReal;

            if (estado.bloqueado()) {
                motivoAuditoria = motivoReal + " | " + estado.motivoAuditoria();
                mensajeVisible = loginRateLimitService.mensajeVisibleBloqueo(estado);
            }

            registroActividadService.registrarLoginFallido(
                    usernameIntentado,
                    motivoAuditoria,
                    ip
            );

            redirigirLoginConMensaje(request, response, mensajeVisible);
        };
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            HttpSession session = request.getSession(true);
            String requestUri = request.getRequestURI();

            Usuario usuario = obtenerUsuarioAutenticado(
                    request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : null
            );

            if (accessDeniedException instanceof CsrfException) {
                registroActividadService.registrarAccesoDenegado(
                        usuario,
                        requestUri + " [CSRF]",
                        extraerIp(request)
                );

                String referer = request.getHeader("Referer");
                String loginPath = request.getContextPath() + "/login";

                if (requestUri != null && requestUri.equals(loginPath)) {
                session.setAttribute("LOGIN_ERROR_MSG", LOGIN_CSRF_MSG);
                    response.sendRedirect(loginPath + "?error");
                    return;
                }

                String safeBackPath = safeInternalRedirectFromReferer(request, referer);
                if (safeBackPath != null) {
                    response.sendRedirect(safeBackPath);
                    return;
                }

                session.setAttribute("LOGIN_ERROR_MSG", LOGIN_CSRF_MSG);
                response.sendRedirect(loginPath + "?error");
                return;
            }

            session.setAttribute("DENIED_PATH", requestUri);

            registroActividadService.registrarAccesoDenegado(
                    usuario,
                    requestUri,
                    extraerIp(request)
            );

            response.sendRedirect(request.getContextPath() + "/acceso-denegado");
        };
    }

    @Bean
    public LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) -> {
            Usuario usuario = null;

            if (authentication != null) {
                usuario = obtenerUsuarioAutenticado(authentication.getName());
            }

            registroActividadService.registrarLogout(usuario, extraerIp(request));
            limpiarCookiesSesion(request, response);
            response.sendRedirect(request.getContextPath() + "/login?logout");
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        HttpSessionCsrfTokenRepository csrfRepository = new HttpSessionCsrfTokenRepository();
        csrfRepository.setSessionAttributeName("_csrf");

        http
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(
                        new BlockedProbePathFilter(clientIpResolver, blockedProbePathsEnabled),
                        CsrfFilter.class
                )
                .addFilterBefore(staticResourcesCacheFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(loginRateLimitPreAuthFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(apiRateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
                .sessionManagement(session -> session
                        .sessionFixation(sessionFixation -> sessionFixation.migrateSession())
                        .maximumSessions(-1)
                        .maxSessionsPreventsLogin(false)
                        .expiredUrl("/login")
                        .sessionRegistry(sessionRegistry)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/img/**",
                                "/images/**",
                                "/webjars/**",
                                "/favicon.ico"
                        ).permitAll()

                        .requestMatchers("/login", "/error", "/acceso-denegado").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/farmacia-interna/medicamentos")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_FARMACIA",
                                "MOD_INVENTARIO_GENERAL",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/enfermeria/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_INV_ENFERMERIA",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/emergencia/farmacia-externa/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_FARMACIA",
                                "MOD_INV_FARMACIA_PUBLICA",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/insumos/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_INV_HOSPITALIZACION_INSUMOS",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/laboratorios/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_INV_LABORATORIOS",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/inventario-sala-operaciones/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_INV_SALA_OPERACIONES",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/inventario-uso-paciente-interno/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_USO_PACIENTE_INTERNO", "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR", "MOD_GASTOS_MEDICOS")

                        .requestMatchers("/api/inventario-carrito-rojo/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_CARRITO_ROJO", "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR", "MOD_GASTOS_MEDICOS")

                        .requestMatchers("/api/pacientes")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_PACIENTES",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/doctores", "/api/doctores/roles", "/api/honorarios/coincidencia-doctor")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_CITAS",
                                "MOD_CIRUGIAS",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/farmacia-externa/medicamentos")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_FARMACIA",
                                "MOD_INV_FARMACIA_PUBLICA",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )

                        .requestMatchers("/api/cuentas-cerradas/farmacia/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_HISTORIAL_FINANCIERO",
                                "MOD_FARMACIA"
                        )

                        .requestMatchers("/api/cuentas-cerradas/hospitalaria/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_HISTORIAL_FINANCIERO",
                                "MOD_GASTOS_MEDICOS",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR"
                        )

                        .requestMatchers("/api/**").denyAll()

                        .requestMatchers("/inicio").authenticated()

                        .requestMatchers("/usuarios/**").hasAuthority("ROLE_ADMIN")

                        .requestMatchers("/pacientes/**").hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_PACIENTES",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR",
                                "MOD_GASTOS_MEDICOS"
                        )
                        .requestMatchers("/citas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")
                        .requestMatchers("/cirugias/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CIRUGIAS")
                        .requestMatchers(HttpMethod.GET, "/farmacia/transferencia/cuentas")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_FARMACIA",
                                "MOD_GASTOS_MEDICOS",
                                "MOD_EMERGENCIA_247",
                                "MOD_CIRUGIA_MENOR"
                        )
                        .requestMatchers("/farmacia/**").hasAnyAuthority("ROLE_ADMIN", "MOD_FARMACIA")

                        .requestMatchers("/medicamentos")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INVENTARIO_GENERAL")

                        .requestMatchers("/medicamentos/interna/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_FARMACIA_INTERNA")

                        .requestMatchers("/medicamentos/publico/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_FARMACIA_PUBLICA")

                        .requestMatchers("/medicamentos/enfermeria/**", "/inventario/enfermeria/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_ENFERMERIA")

                        .requestMatchers("/medicamentos/insumos/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_HOSPITALIZACION_INSUMOS")

                        .requestMatchers("/inventario/laboratorios/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_LABORATORIOS")

                        .requestMatchers("/inventario/sala-operaciones/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_SALA_OPERACIONES")

                        .requestMatchers("/inventario/uso-paciente-interno/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_USO_PACIENTE_INTERNO")

                        .requestMatchers("/inventario/carrito-rojo/**")
                        .hasAnyAuthority("ROLE_ADMIN", "MOD_INV_CARRITO_ROJO")

                        .requestMatchers("/medicamentos/**")
                        .hasAnyAuthority(
                                "ROLE_ADMIN",
                                "MOD_INV_FARMACIA_INTERNA",
                                "MOD_INV_FARMACIA_PUBLICA",
                                "MOD_INVENTARIO_GENERAL"
                        )

                        .requestMatchers("/historial-financiero/**").hasAnyAuthority("ROLE_ADMIN", "MOD_HISTORIAL_FINANCIERO")
                        .requestMatchers("/contabilidad").hasAnyAuthority("ROLE_ADMIN", "MOD_CONTABILIDAD")
                        .requestMatchers("/contabilidad/honorarios-medicos/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CONT_HONORARIOS_MEDICOS")
                        .requestMatchers("/contabilidad/nomina/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CONT_NOMINA")
                        .requestMatchers("/contabilidad/reporte-mensual/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CONT_REPORTE_MENSUAL")
                        .requestMatchers("/contabilidad/reporte-gastos-internos/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CONT_REPORTE_GASTOS_INTERNOS")
                        .requestMatchers("/contabilidad/reporte-insumos-farmacia/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CONT_REPORTE_INSUMOS_FARMACIA")
                        .requestMatchers("/contabilidad/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/gastos-medicos/habitaciones/nueva",
                                "/gastos-medicos/habitaciones/*/editar"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_GASTOS_MEDICOS")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/emergencia/nueva",
                                "/emergencia/*/editar"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_EMERGENCIA_247")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/cirugia-menor/nueva",
                                "/cirugia-menor/*/editar"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_CIRUGIA_MENOR")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/gastos-medicos/habitaciones/*/eliminar",
                                "/gastos-medicos/habitaciones/*/eliminar-base",
                                "/emergencia/*/eliminar",
                                "/emergencia/*/eliminar-base",
                                "/cirugia-menor/*/eliminar",
                                "/cirugia-menor/*/eliminar-base"
                        ).hasAuthority("ROLE_ADMIN")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/gastos-medicos/habitaciones",
                                "/gastos-medicos/habitaciones/"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_GASTOS_MEDICOS")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/emergencia",
                                "/emergencia/",
                                "/emergencia/nueva",
                                "/emergencia/habitaciones"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_EMERGENCIA_247")
                        .requestMatchers("/emergencia/**").hasAnyAuthority("ROLE_ADMIN", "MOD_EMERGENCIA_247")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/cirugia-menor",
                                "/cirugia-menor/",
                                "/cirugia-menor/nueva",
                                "/cirugia-menor/habitaciones"
                        ).hasAnyAuthority("ROLE_ADMIN", "MOD_CIRUGIA_MENOR")
                        .requestMatchers("/cirugia-menor/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CIRUGIA_MENOR")
                        .requestMatchers("/gastos-medicos/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GASTOS_MEDICOS")
                        .requestMatchers("/general").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL")
                        .requestMatchers("/general/actividad/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL_REGISTRO_ACTIVIDAD")
                        .requestMatchers("/general/auditoria/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL_AUDITORIA")
                        .requestMatchers("/general/backup/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL_BACKUP")
                        .requestMatchers("/general/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/certificaciones").hasAnyAuthority("ROLE_ADMIN", "MOD_CERTIFICACIONES")
                        .requestMatchers("/certificaciones/receta").hasAnyAuthority("ROLE_ADMIN", "MOD_RECETAS")
                        .requestMatchers("/certificaciones/buena-salud/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CERT_BUENA_SALUD")
                        .requestMatchers("/certificaciones/visita-medica/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CERT_VISITA_MEDICA")
                        .requestMatchers("/certificaciones/consentimientos/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CERT_CONSENTIMIENTOS")
                        .requestMatchers("/certificaciones/**").hasAuthority("ROLE_ADMIN")

                        .requestMatchers("/agenda-hospital/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")
                        .requestMatchers("/agenda/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CITAS")

                        .requestMatchers("/proveedores/**").hasAnyAuthority("ROLE_ADMIN", "MOD_PROVEEDORES")
                        .requestMatchers("/clinicas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_CLINICAS")
                        .requestMatchers("/doctores/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL_DOCTORES")
                        .requestMatchers("/personal/**").hasAnyAuthority("ROLE_ADMIN", "MOD_GENERAL_PERSONAL")
                        .requestMatchers("/recetas/**").hasAnyAuthority("ROLE_ADMIN", "MOD_RECETAS")

                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex.accessDeniedHandler(accessDeniedHandler()))
                .headers(headers -> headers
                        .cacheControl(cache -> cache.disable())
                        .contentTypeOptions(contentType -> {})
                        .xssProtection(xss -> {})
                        .frameOptions(frameOptions -> frameOptions.sameOrigin())
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .preload(true)
                                .maxAgeInSeconds(31536000)
                        )
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)
                        )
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
                        .logoutSuccessHandler(logoutSuccessHandler())
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                        .permitAll()
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                );

        return http.build();
    }

    private boolean esPostLogin(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod())
                && "/login".equals(request.getServletPath());
    }

    private boolean esRecursoEstaticoCacheable(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }

        return path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/img/")
                || path.startsWith("/images/")
                || path.startsWith("/webjars/")
                || "/favicon.ico".equals(path);
    }

    private boolean excedeLimiteSesiones(Authentication authentication, Usuario usuario) {
        if (authentication == null || usuario == null) {
            return false;
        }

        int maxSesiones = usuario.esAdmin() ? MAX_SESIONES_ADMIN : MAX_SESIONES_USUARIO;
        long sesionesVigentes = contarSesionesVigentes(authentication);

        return sesionesVigentes > maxSesiones;
    }

    private long contarSesionesVigentes(Authentication authentication) {
        List<SessionInformation> sesionesActivas = sessionRegistry
                .getAllSessions(authentication.getPrincipal(), false);

        return sesionesActivas.stream()
                .filter(sessionInfo -> sessionInfo != null && !sessionInfo.isExpired())
                .count();
    }

    boolean expirarSesionMasAntiguaSiExcedeLimite(Authentication authentication,
                                                  Usuario usuario,
                                                  String currentSessionId) {
        if (!excedeLimiteSesiones(authentication, usuario)) {
            return false;
        }

        List<SessionInformation> sesionesActivas = sessionRegistry
                .getAllSessions(authentication.getPrincipal(), false)
                .stream()
                .filter(sessionInfo -> sessionInfo != null && !sessionInfo.isExpired())
                .sorted((a, b) -> a.getLastRequest().compareTo(b.getLastRequest()))
                .toList();

        for (SessionInformation sessionInfo : sesionesActivas) {
            if (currentSessionId != null && currentSessionId.equals(sessionInfo.getSessionId())) {
                continue;
            }
            sessionInfo.expireNow();
            return true;
        }

        return false;
    }

    private void invalidarSesionActual(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        limpiarCookiesSesion(request, response);
    }

    private String obtenerSesionActualId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null ? session.getId() : null;
    }

    private boolean puedeEntrarAlModuloInicial(Usuario usuario, ModuloSistema moduloInicial) {
        if (usuario == null || moduloInicial == null) {
            return false;
        }

        if (usuario.esAdmin()) {
            return true;
        }

        if (moduloInicial == ModuloSistema.USUARIOS) {
            return false;
        }

        return usuario.tieneModulo(moduloInicial);
    }

    private String mapModuloToPath(ModuloSistema modulo) {
        return switch (modulo) {
            case PACIENTES -> "/pacientes";
            case CITAS -> "/citas";
            case CIRUGIAS -> "/cirugias";
            case FARMACIA -> "/farmacia/atencion";

            case INVENTARIO_GENERAL -> "/medicamentos";
            case INV_FARMACIA_INTERNA -> "/medicamentos/interna";
            case INV_ENFERMERIA -> "/medicamentos/enfermeria";
            case INV_FARMACIA_PUBLICA -> "/medicamentos/publico";
            case INV_SALA_OPERACIONES -> "/inventario/sala-operaciones";
            case INV_USO_PACIENTE_INTERNO -> "/inventario/uso-paciente-interno";
            case INV_CARRITO_ROJO -> "/inventario/carrito-rojo";
            case INV_HOSPITALIZACION_INSUMOS -> "/medicamentos/insumos";
            case INV_LABORATORIOS -> "/inventario/laboratorios";

            case HISTORIAL_FINANCIERO -> "/historial-financiero";
            case CIRUGIA_MENOR -> "/cirugia-menor";
            case EMERGENCIA_247 -> "/emergencia";
            case GASTOS_MEDICOS -> "/gastos-medicos/habitaciones";
            case GENERAL -> "/general";
            case GENERAL_DOCTORES -> "/doctores";
            case GENERAL_PERSONAL -> "/personal";
            case GENERAL_REGISTRO_ACTIVIDAD -> "/general/actividad";
            case GENERAL_AUDITORIA -> "/general/auditoria";
            case GENERAL_BACKUP -> "/general/backup";
            case CONTABILIDAD -> "/contabilidad";
            case CONT_HONORARIOS_MEDICOS -> "/contabilidad/honorarios-medicos";
            case CONT_NOMINA -> "/contabilidad/nomina";
            case CONT_REPORTE_MENSUAL -> "/contabilidad/reporte-mensual";
            case CONT_REPORTE_GASTOS_INTERNOS -> "/contabilidad/reporte-gastos-internos";
            case CONT_REPORTE_INSUMOS_FARMACIA -> "/contabilidad/reporte-insumos-farmacia";
            case CERTIFICACIONES -> "/certificaciones";
            case CERT_BUENA_SALUD -> "/certificaciones/buena-salud";
            case CERT_VISITA_MEDICA -> "/certificaciones/visita-medica";
            case CERT_CONSENTIMIENTOS -> "/certificaciones/consentimientos";
            case AGENDA -> "/citas";
            case USUARIOS -> "/usuarios";
            case PROVEEDORES -> "/proveedores";
            case CLINICAS -> "/clinicas";
            case RECETAS -> "/recetas";
        };
    }

    private Usuario obtenerUsuarioAutenticado(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return usuarioRepository.findByUsername(username).orElse(null);
    }

    private String extraerIp(HttpServletRequest request) {
        return clientIpResolver.resolve(request);
    }

    private String safeInternalRedirectFromReferer(HttpServletRequest request, String referer) {
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(referer.trim());

            String contextPath = request.getContextPath() == null ? "" : request.getContextPath();
            Set<String> allowedHosts = new HashSet<>();
            String serverName = normalizarHost(request.getServerName());
            String hostHeader = normalizarHost(firstHeaderHost(request.getHeader("Host")));
            String forwardedHost = normalizarHost(firstHeaderHost(request.getHeader("X-Forwarded-Host")));
            if (serverName != null) allowedHosts.add(serverName);
            if (hostHeader != null) allowedHosts.add(hostHeader);
            if (forwardedHost != null) allowedHosts.add(forwardedHost);

            if (uri.isAbsolute()) {
                String host = normalizarHost(uri.getHost());
                if (host == null || !allowedHosts.contains(host)) {
                    return null;
                }
            }

            String path = uri.getPath();
            if (path == null || path.isBlank()) {
                return null;
            }

            boolean pathPermitido = contextPath.isBlank()
                    ? path.startsWith("/")
                    : (path.equals(contextPath) || path.startsWith(contextPath + "/"));
            if (!pathPermitido) {
                return null;
            }

            String query = uri.getRawQuery();
            return (query == null || query.isBlank()) ? path : (path + "?" + query);
        } catch (Exception ex) {
            return null;
        }
    }

    private String firstHeaderHost(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        String first = headerValue.split(",")[0].trim();
        int colon = first.indexOf(':');
        if (colon > -1) {
            return first.substring(0, colon);
        }
        return first;
    }

    private String normalizarHost(String host) {
        if (host == null || host.isBlank()) {
            return null;
        }
        return host.trim().toLowerCase(Locale.ROOT);
    }

    private void limpiarCookiesSesion(HttpServletRequest request, HttpServletResponse response) {
        String contextPath = request.getContextPath();
        String cookiePath = (contextPath == null || contextPath.isBlank()) ? "/" : contextPath;

        Cookie jsession = new Cookie("JSESSIONID", "");
        jsession.setPath(cookiePath);
        jsession.setMaxAge(0);
        response.addCookie(jsession);

        Cookie xsrf = new Cookie("XSRF-TOKEN", "");
        xsrf.setPath(cookiePath);
        xsrf.setMaxAge(0);
        response.addCookie(xsrf);
    }

    private void redirigirLoginConMensaje(HttpServletRequest request,
                                          HttpServletResponse response,
                                          String mensajeVisible) throws IOException {
        String loginErrorUrl = request.getContextPath() + "/login?error";
        if (mensajeVisible == null || mensajeVisible.isBlank()) {
            response.sendRedirect(loginErrorUrl);
            return;
        }

        String mensajeCodificado = URLEncoder.encode(mensajeVisible, StandardCharsets.UTF_8);
        response.sendRedirect(loginErrorUrl + "&msg=" + mensajeCodificado);
    }

    private String resolverMotivoRealDeFallo(AuthenticationException exception) {
        if (exception == null) {
            return "Fallo de autenticaci\u00f3n sin detalle.";
        }

        if (exception instanceof DisabledException) {
            String msg = exception.getMessage();
            return (msg == null || msg.isBlank()) ? LOGIN_ACCESS_DENIED_MSG : msg;
        }

        if (exception instanceof LockedException) {
            String msg = exception.getMessage();
            return (msg == null || msg.isBlank()) ? LOGIN_TEMPORARY_LOCK_MSG : msg;
        }

        if (exception instanceof UsernameNotFoundException) {
            return "Usuario no encontrado.";
        }

        String msg = exception.getMessage();
        if (msg == null || msg.isBlank()) {
            return "Usuario o contrase\u00f1a incorrectos.";
        }

        return msg;
    }

    private String resolverMensajeVisibleDeFallo(AuthenticationException exception) {
        if (exception == null) {
            return "Usuario o contraseña incorrectos.";
        }

        String msg = mensajesCadenaNormalizados(exception);

        if (exception instanceof LockedException) {
            return "Bloqueo temporal de seguridad por intentos fallidos. Intenta nuevamente en 5 minutos.";
        }

        if (msg.contains("turno activo")
                || msg.contains("sin turno")
                || msg.contains("solo turnos")) {
            return LOGIN_NO_ACTIVE_SHIFT_MSG;
        }

        if (msg.contains("horario")) {
            return "Acceso denegado: fuera del horario permitido.";
        }

        if (msg.contains("dia no permitido")
                || msg.contains("día no permitido")
                || msg.contains("dias no permitidos")
                || msg.contains("días no permitidos")) {
            return "Acceso denegado: día no permitido.";
        }

        if (msg.contains("inactivo")
                || msg.contains("desactivado")
                || msg.contains("deshabilitado")) {
            return "Acceso denegado: usuario inactivo. Contacta al administrador.";
        }

        if (exception instanceof DisabledException) {
            return "Acceso no permitido. Contacta a tu administrador.";
        }

        return "Usuario o contraseña incorrectos.";
    }

    private String mensajesCadenaNormalizados(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        Throwable actual = throwable;
        int depth = 0;
        while (actual != null && depth < 6) {
            String msg = normalizarTexto(actual.getMessage());
            if (!msg.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append(msg);
            }
            actual = actual.getCause();
            depth++;
        }
        return sb.toString();
    }

    private String normalizarTexto(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().toLowerCase(Locale.ROOT);
    }
}

