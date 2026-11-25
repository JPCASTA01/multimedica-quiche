package com.medident.medident.services;

import com.medident.medident.dto.RegistroActividadAccesoRow;
import com.medident.medident.dto.UsuarioSesionActivaRow;
import com.medident.medident.model.RegistroActividad;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.RegistroActividadRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class RegistroActividadService {

    public static final String RESULTADO_OK = "OK";
    public static final String RESULTADO_ERROR = "ERROR";

    public static final String MODULO_SEGURIDAD = "SEGURIDAD";
    public static final String MODULO_USUARIOS = "USUARIOS";
    public static final String MODULO_PROVEEDORES = "PROVEEDORES";

    public static final String ACCION_LOGIN = "LOGIN";
    public static final String ACCION_LOGIN_FALLIDO = "LOGIN_FALLIDO";
    public static final String ACCION_API_RATE_LIMIT = "API_RATE_LIMIT";
    public static final String ACCION_LOGOUT = "LOGOUT";
    public static final String ACCION_ACCESO_DENEGADO = "ACCESO_DENEGADO";
    public static final String ACCION_SESION_INVALIDA = "SESION_INVALIDA";

    public static final String ACCION_CREAR = "CREAR";
    public static final String ACCION_EDITAR = "EDITAR";
    public static final String ACCION_ELIMINAR = "ELIMINAR";

    private final RegistroActividadRepository registroActividadRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectProvider<SessionRegistry> sessionRegistryProvider;
    private final int apiRateLimitAuditWindowMinutes;
    private final Map<String, LocalDateTime> apiRateLimitAuditLastLog = new ConcurrentHashMap<>();

    public RegistroActividadService(RegistroActividadRepository registroActividadRepository,
                                    UsuarioRepository usuarioRepository,
                                    ObjectProvider<SessionRegistry> sessionRegistryProvider,
                                    @Value("${security.api-rate-limit.audit.window-minutes:10}") int apiRateLimitAuditWindowMinutes) {
        this.registroActividadRepository = registroActividadRepository;
        this.usuarioRepository = usuarioRepository;
        this.sessionRegistryProvider = sessionRegistryProvider;
        this.apiRateLimitAuditWindowMinutes = Math.max(1, apiRateLimitAuditWindowMinutes);
    }

    public void registrar(Usuario usuario,
                          String modulo,
                          String accion,
                          String entidad,
                          Long entidadId,
                          String descripcion,
                          String resultado,
                          String ip) {

        RegistroActividad r = new RegistroActividad();
        r.setFechaHora(LocalDateTime.now());

        if (usuario != null) {
            r.setUsuarioId(usuario.getId());
            r.setUsuarioNombre(recortar(usuario.getNombreCompleto(), 120));
            r.setRol(recortar(usuario.getRol(), 40));
        }

        r.setModulo(recortar(valorO(modulo, "GENERAL"), 60));
        r.setAccion(recortar(valorO(accion, "ACCION"), 50));
        r.setEntidad(recortar(entidad, 80));
        r.setEntidadId(entidadId);
        r.setDescripcion(recortar(valorO(descripcion, "Sin descripción."), 500));
        r.setResultado(recortar(valorO(resultado, RESULTADO_OK), 20));
        r.setIp(recortar(ip, 80));

        registroActividadRepository.save(r);
    }

    public void registrarLoginExitoso(Usuario usuario, String ip) {
        registrar(
                usuario,
                MODULO_SEGURIDAD,
                ACCION_LOGIN,
                "USUARIO",
                usuario != null ? usuario.getId() : null,
                usuario != null
                        ? "Inicio de sesión exitoso de " + valorO(usuario.getUsername(), "usuario")
                        : "Inicio de sesión exitoso.",
                RESULTADO_OK,
                ip
        );
    }

    public void registrarLoginFallido(String usernameIntentado, String motivo, String ip) {
        RegistroActividad r = new RegistroActividad();
        r.setFechaHora(LocalDateTime.now());
        r.setUsuarioNombre(recortar(valorO(usernameIntentado, "DESCONOCIDO"), 120));
        r.setModulo(MODULO_SEGURIDAD);
        r.setAccion(ACCION_LOGIN_FALLIDO);
        r.setEntidad("USUARIO");
        r.setDescripcion(recortar("Intento de inicio de sesión fallido. " + valorO(motivo, ""), 500));
        r.setResultado(RESULTADO_ERROR);
        r.setIp(recortar(ip, 80));
        registroActividadRepository.save(r);
    }

    public void registrarLogout(Usuario usuario, String ip) {
        registrar(
                usuario,
                MODULO_SEGURIDAD,
                ACCION_LOGOUT,
                "USUARIO",
                usuario != null ? usuario.getId() : null,
                usuario != null
                        ? "Cierre de sesión de " + valorO(usuario.getUsername(), "usuario")
                        : "Cierre de sesión.",
                RESULTADO_OK,
                ip
        );
    }

    public void registrarAccesoDenegado(Usuario usuario, String path, String ip) {
        registrar(
                usuario,
                MODULO_SEGURIDAD,
                ACCION_ACCESO_DENEGADO,
                "RUTA",
                null,
                "Acceso denegado a la ruta: " + valorO(path, "desconocida"),
                RESULTADO_ERROR,
                ip
        );
    }

    public void registrarSesionInvalida(String path, String ip) {
        registrar(
                null,
                MODULO_SEGURIDAD,
                ACCION_SESION_INVALIDA,
                "SESION",
                null,
                "Sesión inválida detectada al acceder a la ruta: " + valorO(path, "desconocida"),
                RESULTADO_ERROR,
                ip
        );
    }

    public void registrarApiRateLimitBloqueo(String path, String ip) {
        if (!debeAuditarApiRateLimit(path, ip)) {
            return;
        }
        registrar(
                null,
                MODULO_SEGURIDAD,
                ACCION_API_RATE_LIMIT,
                "API",
                null,
                "Rate limit excedido en endpoint API: " + valorO(path, "desconocido"),
                RESULTADO_ERROR,
                ip
        );
    }

    public long contarApiRateLimitDesde(LocalDateTime desdeInclusive) {
        if (desdeInclusive == null) {
            return 0L;
        }
        return registroActividadRepository.countByAccionAndFechaHoraGreaterThanEqual(
                ACCION_API_RATE_LIMIT,
                desdeInclusive
        );
    }

    private boolean debeAuditarApiRateLimit(String path, String ip) {
        String endpoint = valorO(path, "desconocido").trim();
        String sourceIp = valorO(ip, "desconocida").trim();
        String key = sourceIp + "|" + endpoint;

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime ultimo = apiRateLimitAuditLastLog.get(key);
        if (ultimo != null) {
            long minutos = Duration.between(ultimo, ahora).toMinutes();
            if (minutos < apiRateLimitAuditWindowMinutes) {
                return false;
            }
        }

        apiRateLimitAuditLastLog.put(key, ahora);
        limpiarCacheRateLimitAudit(ahora);
        return true;
    }

    private void limpiarCacheRateLimitAudit(LocalDateTime ahora) {
        LocalDateTime limite = ahora.minusMinutes(Math.max(30, apiRateLimitAuditWindowMinutes * 6L));
        apiRateLimitAuditLastLog.entrySet().removeIf(e -> e.getValue() == null || e.getValue().isBefore(limite));
    }

    public List<RegistroActividad> buscar(Long usuarioId,
                                          String modulo,
                                          String accion,
                                          String texto,
                                          LocalDate desde,
                                          LocalDate hasta) {

        Specification<RegistroActividad> spec = Specification.where(null);

        if (usuarioId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("usuarioId"), usuarioId));
        }

        if (StringUtils.hasText(modulo)) {
            String v = modulo.trim().toUpperCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("modulo")), v));
        }

        if (StringUtils.hasText(accion)) {
            String v = accion.trim().toUpperCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("accion")), v));
        }

        if (StringUtils.hasText(texto)) {
            String like = "%" + texto.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("usuarioNombre")), like),
                    cb.like(cb.lower(root.get("descripcion")), like),
                    cb.like(cb.lower(root.get("modulo")), like),
                    cb.like(cb.lower(root.get("accion")), like),
                    cb.like(cb.lower(root.get("entidad")), like),
                    cb.like(cb.lower(root.get("resultado")), like)
            ));
        }

        if (desde != null) {
            LocalDateTime inicio = desde.atStartOfDay();
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaHora"), inicio));
        }

        if (hasta != null) {
            LocalDateTime fin = hasta.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaHora"), fin));
        }

        return registroActividadRepository.findAll(
                spec,
                Sort.by(Sort.Direction.DESC, "fechaHora")
        );
    }

    public List<String> modulosDisponibles() {
        return List.of(
                MODULO_SEGURIDAD,
                MODULO_USUARIOS,
                MODULO_PROVEEDORES
        );
    }

    public List<String> accionesDisponibles() {
        return List.of(
                ACCION_LOGIN,
                ACCION_LOGIN_FALLIDO,
                ACCION_LOGOUT,
                ACCION_ACCESO_DENEGADO,
                ACCION_SESION_INVALIDA,
                ACCION_CREAR,
                ACCION_EDITAR,
                ACCION_ELIMINAR
        );
    }

    public List<RegistroActividadAccesoRow> obtenerActividadAcceso() {
        return obtenerActividadAcceso(null);
    }

    public List<RegistroActividadAccesoRow> obtenerActividadAcceso(LocalDate fecha) {
        Specification<RegistroActividad> spec = Specification.where((root, query, cb) ->
                root.get("accion").in(
                        ACCION_LOGIN,
                        ACCION_LOGOUT,
                        ACCION_ACCESO_DENEGADO,
                        ACCION_LOGIN_FALLIDO
                )
        );

        if (fecha != null) {
            LocalDateTime inicio = fecha.atStartOfDay();
            LocalDateTime fin = fecha.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.between(root.get("fechaHora"), inicio, fin));
        }

        List<RegistroActividad> registros = registroActividadRepository.findAll(
                spec,
                Sort.by(Sort.Direction.DESC, "fechaHora")
        );

        List<RegistroActividadAccesoRow> rows = new ArrayList<>();
        for (RegistroActividad registro : registros) {
            RegistroActividadAccesoRow row = toAccesoRow(registro);
            if (row != null) {
                rows.add(row);
            }
        }
        return rows;
    }

    public Page<RegistroActividadAccesoRow> obtenerActividadAccesoPaginada(LocalDate fecha,
                                                                            List<String> columnFilters,
                                                                            Pageable pageable) {
        List<String> filters = normalizarColumnFilters(columnFilters);
        String fechaFilter = filters.size() > 0 ? safeTrim(filters.get(0)) : "";
        LocalDate targetDate = fecha;
        if (!fechaFilter.isBlank()) {
            try {
                targetDate = LocalDate.parse(fechaFilter);
            } catch (Exception ignored) {
            }
        }

        Specification<RegistroActividad> spec = Specification.where((root, query, cb) ->
                root.get("accion").in(ACCION_LOGIN, ACCION_LOGOUT, ACCION_ACCESO_DENEGADO, ACCION_LOGIN_FALLIDO)
        );

        if (targetDate != null) {
            LocalDateTime inicio = targetDate.atStartOfDay();
            LocalDateTime fin = targetDate.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.between(root.get("fechaHora"), inicio, fin));
        }

        if (filters.size() > 1 && !safeTrim(filters.get(1)).isBlank()) {
            String like = "%" + safeTrim(filters.get(1)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("usuarioNombre"), "")), like));
        }

        if (filters.size() > 2 && !safeTrim(filters.get(2)).isBlank()) {
            String like = "%" + safeTrim(filters.get(2)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("rol"), "")), like));
        }

        if (filters.size() > 3 && !safeTrim(filters.get(3)).isBlank()) {
            String like = "%" + safeTrim(filters.get(3)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(cb.coalesce(root.get("modulo"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), like)
            ));
        }

        if (filters.size() > 4 && !safeTrim(filters.get(4)).isBlank()) {
            String evento = safeTrim(filters.get(4)).toUpperCase(Locale.ROOT);
            if ("BLOQUEO".equals(evento)) {
                spec = spec.and((root, query, cb) -> cb.and(
                        cb.equal(root.get("accion"), ACCION_LOGIN_FALLIDO),
                        cb.or(
                                cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), "%bloqueo%"),
                                cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), "%limite de sesiones%"),
                                cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), "%sesiones excedido%")
                        )
                ));
            } else {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("accion"), evento));
            }
        }

        if (filters.size() > 5 && !safeTrim(filters.get(5)).isBlank()) {
            String like = "%" + safeTrim(filters.get(5)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), like));
        }

        if (filters.size() > 6 && !safeTrim(filters.get(6)).isBlank()) {
            String like = "%" + safeTrim(filters.get(6)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("resultado"), "")), like));
        }

        if (filters.size() > 7 && !safeTrim(filters.get(7)).isBlank()) {
            String like = "%" + safeTrim(filters.get(7)).toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("ip"), "")), like));
        }

        Page<RegistroActividad> page = registroActividadRepository.findAll(spec, pageable);
        List<RegistroActividadAccesoRow> rows = page.getContent().stream()
                .map(this::toAccesoRow)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());

        return new PageImpl<>(rows, pageable, page.getTotalElements());
    }

    public List<RegistroActividadAccesoRow> filtrarActividadAcceso(List<RegistroActividadAccesoRow> source,
                                                                   List<String> columnFilters) {
        List<String> filters = normalizarColumnFilters(columnFilters);
        List<RegistroActividadAccesoRow> out = new ArrayList<>();

        for (RegistroActividadAccesoRow row : source) {
            if (!matchesColumnFilters(row, filters)) {
                continue;
            }
            out.add(row);
        }

        return out;
    }

    public List<String> normalizarColumnFilters(String... values) {
        List<String> out = new ArrayList<>();
        for (String value : values) {
            out.add(safeTrim(value));
        }
        return out;
    }

    public List<String> normalizarColumnFilters(List<String> values) {
        List<String> out = new ArrayList<>();
        if (values == null) {
            return out;
        }
        for (String value : values) {
            out.add(safeTrim(value));
        }
        return out;
    }

    public List<String> modulosAccesoDelDia(LocalDate fecha) {
        var modulos = new LinkedHashSet<String>();
        var acciones = List.of(ACCION_LOGIN, ACCION_LOGOUT, ACCION_ACCESO_DENEGADO, ACCION_LOGIN_FALLIDO);
        for (var grupo : registroActividadRepository.gruposAcceso(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), acciones)) {
            String modulo = moduloDeAcceso(grupo.getAccion(), safeText(grupo.getDescripcion()));
            if (StringUtils.hasText(modulo)) modulos.add(modulo);
        }
        return new ArrayList<>(modulos);
    }

    public List<RegistroActividadRepository.Frecuencia> frecuenciaApiIp(LocalDate fecha) {
        return registroActividadRepository.frecuenciaIp(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), ACCION_API_RATE_LIMIT);
    }

    public List<RegistroActividadRepository.Frecuencia> frecuenciaApiDetalle(LocalDate fecha) {
        return registroActividadRepository.frecuenciaDetalle(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), ACCION_API_RATE_LIMIT);
    }

    public List<String> eventosAccesoDisponibles() {
        return List.of(ACCION_LOGIN, ACCION_LOGOUT, ACCION_ACCESO_DENEGADO, "BLOQUEO");
    }

    public List<String> estadosAccesoDisponibles() {
        return List.of(RESULTADO_OK, RESULTADO_ERROR);
    }

    public List<UsuarioSesionActivaRow> obtenerUsuariosActivos() {
        SessionRegistry sessionRegistry = sessionRegistryProvider.getIfAvailable();
        if (sessionRegistry == null) {
            return List.of();
        }

        Map<String, Integer> sesionesPorUsuario = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            String username = extraerUsernamePrincipal(principal);
            if (!StringUtils.hasText(username)) {
                continue;
            }

            int sesionesActivas = 0;
            for (SessionInformation sessionInformation : sessionRegistry.getAllSessions(principal, false)) {
                if (sessionInformation != null && !sessionInformation.isExpired()) {
                    sesionesActivas++;
                }
            }

            if (sesionesActivas > 0) {
                sesionesPorUsuario.merge(username, sesionesActivas, Integer::sum);
            }
        }

        List<UsuarioSesionActivaRow> rows = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : sesionesPorUsuario.entrySet()) {
            String username = entry.getKey();
            int sesiones = entry.getValue();

            Optional<Usuario> usuarioOpt = usuarioRepository.findByUsername(username);
            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();
                rows.add(new UsuarioSesionActivaRow(
                        safeText(usuario.getNombreCompleto()),
                        safeText(usuario.getUsername()),
                        safeText(usuario.getRol()),
                        sesiones
                ));
            } else {
                rows.add(new UsuarioSesionActivaRow(
                        safeText(username),
                        safeText(username),
                        "-",
                        sesiones
                ));
            }
        }

        rows.sort(Comparator
                .comparingInt(UsuarioSesionActivaRow::getSesionesAbiertas).reversed()
                .thenComparing(UsuarioSesionActivaRow::getNombreCompleto, String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    public int contarSesionesAbiertas(List<UsuarioSesionActivaRow> usuariosActivos) {
        return usuariosActivos.stream()
                .mapToInt(UsuarioSesionActivaRow::getSesionesAbiertas)
                .sum();
    }

    @Transactional
    public long eliminarRegistrosAnterioresA(LocalDateTime fechaHora) {
        return registroActividadRepository.deleteByFechaHoraBefore(fechaHora);
    }

    private RegistroActividadAccesoRow toAccesoRow(RegistroActividad registro) {
        if (registro == null || !StringUtils.hasText(registro.getAccion())) {
            return null;
        }

        String accion = safeUpper(registro.getAccion());
        String detalle = safeText(registro.getDescripcion());
        String moduloSubmodulo = moduloDeAcceso(accion, detalle);
        if (moduloSubmodulo == null) return null;
        String tipoEvento = ACCION_LOGIN_FALLIDO.equals(accion) ? "BLOQUEO" : accion;

        return new RegistroActividadAccesoRow(
                registro.getFechaHora(),
                safeText(registro.getUsuarioNombre()),
                safeText(registro.getRol()),
                moduloSubmodulo,
                tipoEvento,
                detalle,
                safeText(registro.getResultado()),
                safeText(registro.getIp())
        );
    }

    private String moduloDeAcceso(String accion, String detalle) {
        return switch (accion) {
            case ACCION_LOGIN -> "Seguridad | Login";
            case ACCION_LOGOUT -> "Seguridad | Logout";
            case ACCION_ACCESO_DENEGADO -> resolverModuloSubmodulo(extraerRutaDesdeDescripcion(detalle));
            case ACCION_LOGIN_FALLIDO -> esBloqueoDeLogin(detalle) ? "Seguridad | Login" : null;
            default -> null;
        };
    }

    private boolean matchesColumnFilters(RegistroActividadAccesoRow row, List<String> filters) {
        if (filters.size() < 8) {
            return true;
        }
        if (!matchesDate(row.getFechaHora(), filters.get(0))) return false;
        if (!matchesNormalized(row.getUsuarioNombre(), filters.get(1))) return false;
        if (!matchesNormalized(row.getRol(), filters.get(2))) return false;
        if (!matchesNormalized(row.getModuloSubmodulo(), filters.get(3))) return false;
        if (!matchesNormalized(row.getTipoEvento(), filters.get(4))) return false;
        if (!matchesNormalized(row.getDetalle(), filters.get(5))) return false;
        if (!matchesNormalized(row.getEstado(), filters.get(6))) return false;
        return matchesNormalized(row.getIp(), filters.get(7));
    }

    private boolean matchesDate(LocalDateTime fechaHora, String filter) {
        String normalizedFilter = safeTrim(filter);
        if (normalizedFilter.isBlank()) {
            return true;
        }
        if (fechaHora == null) {
            return false;
        }
        return fechaHora.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE).equals(normalizedFilter);
    }

    private boolean matchesNormalized(String value, String filter) {
        String normalizedFilter = normalizeFilterValue(filter);
        if (normalizedFilter.isBlank()) {
            return true;
        }
        return normalizeFilterValue(value).contains(normalizedFilter);
    }

    private String normalizeFilterValue(String value) {
        String normalized = safeTrim(value);
        if (normalized.isBlank()) {
            return "";
        }
        return Normalizer.normalize(normalized, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean esBloqueoDeLogin(String detalle) {
        String normalized = normalizeFilterValue(detalle);
        return normalized.contains("bloqueo activo de login")
                || normalized.contains("limite de sesiones")
                || normalized.contains("sesiones excedido");
    }

    private String extraerRutaDesdeDescripcion(String detalle) {
        String texto = safeTrim(detalle);
        if (texto.isBlank()) {
            return "";
        }

        String marker = "ruta:";
        int index = texto.toLowerCase(Locale.ROOT).indexOf(marker);
        if (index < 0) {
            return "";
        }

        return safeTrim(texto.substring(index + marker.length()));
    }

    public String resolverModuloSubmodulo(String path) {
        String ruta = safeTrim(path);
        if (ruta.isBlank()) {
            return "Seguridad | Acceso";
        }
        if ("/".equals(ruta)) {
            return "Inicio | Panel";
        }

        String cleanPath = ruta.startsWith("/") ? ruta.substring(1) : ruta;
        int queryIdx = cleanPath.indexOf('?');
        if (queryIdx >= 0) {
            cleanPath = cleanPath.substring(0, queryIdx);
        }
        String[] parts = cleanPath.split("/");
        if (parts.length == 0 || !StringUtils.hasText(parts[0])) {
            return "Seguridad | Acceso";
        }

        String modulo = switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "inicio" -> "Inicio";
            case "general" -> "General";
            case "usuarios" -> "Usuarios";
            case "proveedores" -> "Proveedores";
            case "doctores" -> "Doctores";
            case "personal" -> "Personal";
            case "clinicas" -> "Clinicas";
            case "citas" -> "Citas";
            case "pacientes" -> "Pacientes";
            case "farmacia" -> "Farmacia";
            case "contabilidad" -> "Contabilidad";
            case "inventario-general" -> "Inventario General";
            case "inventario-enfermeria" -> "Inventario Enfermeria";
            case "inventario-sala-operaciones" -> "Inventario Sala Operaciones";
            case "laboratorio" -> "Laboratorio";
            case "certificaciones" -> "Certificaciones";
            case "recetas" -> "Recetas";
            case "gastos-medicos" -> "Gastos Medicos";
            case "emergencia" -> "Emergencia";
            case "cirugia-menor" -> "Cirugía Menor";
            case "historial-financiero" -> "Historial Financiero";
            case "agenda-hospital" -> "Agenda Hospital";
            case "perfil" -> "Perfil";
            default -> titleizeSegment(parts[0]);
        };

        if (parts.length < 2 || !StringUtils.hasText(parts[1])) {
            return modulo;
        }

        String submodulo = titleizeSegment(parts[1]);
        return modulo + " | " + submodulo;
    }

    private String titleizeSegment(String raw) {
        String cleaned = safeTrim(raw).replace('-', ' ').replace('_', ' ');
        if (cleaned.isBlank()) {
            return "";
        }

        String[] parts = cleaned.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                out.append(part.substring(1));
            }
        }
        return out.toString();
    }

    private String extraerUsernamePrincipal(Object principal) {
        if (principal == null) {
            return "";
        }
        if (principal instanceof UserDetails userDetails) {
            return safeTrim(userDetails.getUsername());
        }
        if (principal instanceof String value) {
            return safeTrim(value);
        }
        return safeTrim(principal.toString());
    }

    private String valorO(String valor, String defecto) {
        return StringUtils.hasText(valor) ? valor.trim() : defecto;
    }

    private String recortar(String valor, int max) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.length() <= max ? limpio : limpio.substring(0, max);
    }

    private String safeText(String value) {
        String trimmed = safeTrim(value);
        return trimmed.isBlank() ? "-" : trimmed;
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private String safeUpper(String value) {
        return safeTrim(value).toUpperCase(Locale.ROOT);
    }
}
