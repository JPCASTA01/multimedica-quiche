package com.medident.medident.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.dto.AuditoriaCambioItem;
import com.medident.medident.dto.AuditoriaEventoRow;
import com.medident.medident.model.AuditoriaEvento;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AuditoriaEventoRepository;
import com.medident.medident.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AuditTrailService {

    public static final String RESULTADO_OK = "OK";
    public static final String RESULTADO_ERROR = "ERROR";

    private static final TypeReference<List<AuditoriaCambioItem>> CAMBIOS_TYPE = new TypeReference<>() {};

    private final AuditoriaEventoRepository auditoriaEventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public AuditTrailService(AuditoriaEventoRepository auditoriaEventoRepository,
                             UsuarioRepository usuarioRepository,
                             ObjectMapper objectMapper) {
        this.auditoriaEventoRepository = auditoriaEventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    public void registrarCreacion(String modulo,
                                  String submodulo,
                                  String accion,
                                  String entidad,
                                  Object entidadId,
                                  String entidadEtiqueta,
                                  String resumen,
                                  List<AuditoriaCambioItem> cambios) {
        registrarEvento(modulo, submodulo, accion, entidad, entidadId, entidadEtiqueta, resumen, RESULTADO_OK, cambios);
    }

    public void registrarCambio(String modulo,
                                String submodulo,
                                String accion,
                                String entidad,
                                Object entidadId,
                                String entidadEtiqueta,
                                String resumen,
                                List<AuditoriaCambioItem> cambios) {
        registrarEvento(modulo, submodulo, accion, entidad, entidadId, entidadEtiqueta, resumen, RESULTADO_OK, cambios);
    }

    public void registrarEliminacion(String modulo,
                                     String submodulo,
                                     String accion,
                                     String entidad,
                                     Object entidadId,
                                     String entidadEtiqueta,
                                     String resumen,
                                     List<AuditoriaCambioItem> cambios) {
        registrarEvento(modulo, submodulo, accion, entidad, entidadId, entidadEtiqueta, resumen, RESULTADO_OK, cambios);
    }

    public void registrarError(String modulo,
                               String submodulo,
                               String accion,
                               String entidad,
                               Object entidadId,
                               String entidadEtiqueta,
                               String resumen,
                               List<AuditoriaCambioItem> cambios) {
        registrarEvento(modulo, submodulo, accion, entidad, entidadId, entidadEtiqueta, resumen, RESULTADO_ERROR, cambios);
    }

    public void registrarEvento(String modulo,
                                String submodulo,
                                String accion,
                                String entidad,
                                Object entidadId,
                                String entidadEtiqueta,
                                String resumen,
                                String resultado,
                                List<AuditoriaCambioItem> cambios) {
        AuditoriaEvento evento = new AuditoriaEvento();
        evento.setFechaHora(LocalDateTime.now());
        evento.setModulo(recortar(valorO(modulo, "GENERAL"), 80));
        evento.setSubmodulo(recortar(trimOrNull(submodulo), 120));
        evento.setRuta(recortar(rutaActual(), 180));
        evento.setAccion(recortar(valorO(accion, "CAMBIO"), 60));
        evento.setEntidad(recortar(valorO(entidad, "REGISTRO"), 80));
        evento.setEntidadId(recortar(toSafeText(entidadId), 80));
        evento.setEntidadEtiqueta(recortar(trimOrNull(entidadEtiqueta), 180));
        evento.setResultado(recortar(valorO(resultado, RESULTADO_OK), 20));
        evento.setIp(recortar(extraerIpActual(), 80));
        evento.setResumen(recortar(valorO(resumen, "Sin resumen."), 500));
        evento.setDetalleJson(serializarCambios(cambios));

        Optional<Usuario> usuarioOpt = usuarioActual();
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            evento.setUsuarioId(usuario.getId());
            evento.setUsuarioNombre(recortar(valorO(usuario.getNombreCompleto(), usuario.getUsername()), 140));
            evento.setRol(recortar(valorO(usuario.getRol(), "-"), 80));
        } else {
            String username = usernameActual();
            if (StringUtils.hasText(username)) {
                evento.setUsuarioNombre(recortar(username.trim(), 140));
            }
        }

        auditoriaEventoRepository.save(evento);
    }

    public List<AuditoriaEventoRow> buscar(String usuario,
                                           String modulo,
                                           String accion,
                                           String entidad,
                                           LocalDate fecha,
                                           String resultado) {
        Specification<AuditoriaEvento> spec = Specification.where(null);

        if (StringUtils.hasText(usuario)) {
            String like = "%" + usuario.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("usuarioNombre")), like));
        }
        if (StringUtils.hasText(modulo)) {
            String v = modulo.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("modulo")), v));
        }
        if (StringUtils.hasText(accion)) {
            String v = accion.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("accion")), v));
        }
        if (StringUtils.hasText(entidad)) {
            String v = entidad.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("entidad")), v));
        }
        if (fecha != null) {
            LocalDateTime inicio = fecha.atStartOfDay();
            LocalDateTime fin = fecha.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.between(root.get("fechaHora"), inicio, fin));
        }
        if (StringUtils.hasText(resultado)) {
            String v = resultado.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("resultado")), v));
        }

        return auditoriaEventoRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "fechaHora", "id"))
                .stream()
                .map(this::toRow)
                .toList();
    }

    public Page<AuditoriaEventoRow> buscarPaginado(String usuario,
                                                   String modulo,
                                                   String accion,
                                                   String entidad,
                                                   LocalDate fecha,
                                                   String resultado,
                                                   Pageable pageable) {
        Specification<AuditoriaEvento> spec = Specification.where(null);

        if (StringUtils.hasText(usuario)) {
            String like = "%" + usuario.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("usuarioNombre")), like));
        }
        if (StringUtils.hasText(modulo)) {
            String v = modulo.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("modulo")), v));
        }
        if (StringUtils.hasText(accion)) {
            String v = accion.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("accion")), v));
        }
        if (StringUtils.hasText(entidad)) {
            String v = entidad.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("entidad")), v));
        }
        if (fecha != null) {
            LocalDateTime inicio = fecha.atStartOfDay();
            LocalDateTime fin = fecha.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.between(root.get("fechaHora"), inicio, fin));
        }
        if (StringUtils.hasText(resultado)) {
            String v = resultado.trim().toUpperCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.upper(root.get("resultado")), v));
        }

        Page<AuditoriaEvento> page = auditoriaEventoRepository.findAll(spec, pageable);
        return new PageImpl<>(
                page.getContent().stream().map(this::toRow).collect(Collectors.toList()),
                pageable,
                page.getTotalElements()
        );
    }

    public List<String> modulosDisponibles() {
        return List.of("GASTOS MEDICOS", "EMERGENCIA", "CIRUGIA_MENOR", "FARMACIA");
    }

    public List<String> accionesDisponibles() {
        return List.of(
                "CREAR_HABITACION",
                "EDITAR_HABITACION",
                "ASIGNAR_PACIENTE",
                "ACTUALIZAR_PACIENTE",
                "AGREGAR_INSUMO",
                "ELIMINAR_INSUMO",
                "AGREGAR_LABORATORIO",
                "ELIMINAR_LABORATORIO",
                "AGREGAR_FARMACIA",
                "ELIMINAR_FARMACIA",
                "AGREGAR_HONORARIO",
                "ACTUALIZAR_HONORARIO",
                "ELIMINAR_HONORARIO",
                "REGISTRAR_PAGO_PARCIAL",
                "ELIMINAR_PAGO_PARCIAL",
                "GENERAR_CIERRE",
                "COBRAR_CUENTA",
                "ENVIAR_A_CREDITO",
                "ENCAMAMIENTO",
                "LIMPIAR_CUENTA",
                "ABRIR_CAJA",
                "CERRAR_CAJA",
                "COBRAR_VENTA",
                "ANULAR_VENTA",
                "CREAR_CUENTA_TRANSFERENCIA",
                "EDITAR_CUENTA_TRANSFERENCIA",
                "ELIMINAR_CUENTA_TRANSFERENCIA"
        );
    }

    public List<String> entidadesDisponibles() {
        return List.of("GM_HABITACION", "EM_HABITACION", "CM_HABITACION", "CAJA_FARMACIA", "VENTA_FARMACIA", "CUENTA_BANCARIA");
    }

    public List<String> resultadosDisponibles() {
        return List.of(RESULTADO_OK, RESULTADO_ERROR);
    }

    public List<AuditoriaCambioItem> diffCampos(Map<String, String> etiquetas,
                                                Map<String, ?> anterior,
                                                Map<String, ?> nuevo) {
        List<AuditoriaCambioItem> cambios = new ArrayList<>();
        if (etiquetas == null || etiquetas.isEmpty()) {
            return cambios;
        }

        for (Map.Entry<String, String> entry : etiquetas.entrySet()) {
            String campo = entry.getKey();
            Object valorAnterior = anterior == null ? null : anterior.get(campo);
            Object valorNuevo = nuevo == null ? null : nuevo.get(campo);
            if (Objects.equals(normalizarComparacion(valorAnterior), normalizarComparacion(valorNuevo))) {
                continue;
            }
            cambios.add(new AuditoriaCambioItem(
                    campo,
                    entry.getValue(),
                    presentarValor(campo, valorAnterior),
                    presentarValor(campo, valorNuevo),
                    "ACTUALIZACION"
            ));
        }

        return cambios;
    }

    public AuditoriaCambioItem cambioSimple(String campo, String etiqueta, Object anterior, Object nuevo, String tipoCambio) {
        return new AuditoriaCambioItem(
                campo,
                etiqueta,
                presentarValor(campo, anterior),
                presentarValor(campo, nuevo),
                valorO(tipoCambio, "ACTUALIZACION")
        );
    }

    public List<AuditoriaCambioItem> cambiosDeCreacion(Map<String, String> etiquetas, Map<String, ?> valores) {
        List<AuditoriaCambioItem> cambios = new ArrayList<>();
        if (etiquetas == null) {
            return cambios;
        }
        for (Map.Entry<String, String> entry : etiquetas.entrySet()) {
            Object valor = valores == null ? null : valores.get(entry.getKey());
            if (!StringUtils.hasText(toSafeText(valor))) {
                continue;
            }
            cambios.add(cambioSimple(entry.getKey(), entry.getValue(), null, valor, "CREACION"));
        }
        return cambios;
    }

    public String resumirTextoClinico(Object value) {
        String text = trimOrNull(toSafeText(value));
        if (text == null) {
            return "-";
        }
        if (text.length() <= 60) {
            return text;
        }
        return text.substring(0, 57) + "...";
    }

    public String enmascararNumeroTransaccion(String numero) {
        String value = trimOrNull(numero);
        if (value == null) {
            return "-";
        }
        if (value.length() <= 4) {
            return value;
        }
        return "*".repeat(Math.max(0, value.length() - 4)) + value.substring(value.length() - 4);
    }

    public String enmascararCuenta(String numeroCuenta) {
        String value = trimOrNull(numeroCuenta);
        if (value == null) {
            return "-";
        }
        String soloDigitos = value.replaceAll("\\s+", "");
        if (soloDigitos.length() <= 4) {
            return soloDigitos;
        }
        return "*".repeat(Math.max(0, soloDigitos.length() - 4)) + soloDigitos.substring(soloDigitos.length() - 4);
    }

    public String presentarValor(String campo, Object valor) {
        if (valor == null) {
            return "-";
        }

        String field = campo == null ? "" : campo.trim().toLowerCase(Locale.ROOT);
        if (field.contains("pin") || field.contains("password") || field.contains("token") || field.contains("voucher")) {
            return "CAMPO PROTEGIDO";
        }
        if (field.contains("numerotransaccion") || field.contains("transaccion")) {
            return enmascararNumeroTransaccion(toSafeText(valor));
        }
        if (field.contains("numerocuenta") || field.contains("cuenta")) {
            return enmascararCuenta(toSafeText(valor));
        }
        if (field.contains("diagnostico") || field.contains("plantratamiento")) {
            return resumirTextoClinico(valor);
        }

        String text = toSafeText(valor);
        if (!StringUtils.hasText(text)) {
            return "-";
        }
        return text.trim();
    }

    public Map<String, Object> orderedMap() {
        return new LinkedHashMap<>();
    }

    private AuditoriaEventoRow toRow(AuditoriaEvento evento) {
        AuditoriaEventoRow row = new AuditoriaEventoRow();
        row.setId(evento.getId());
        row.setFechaHora(evento.getFechaHora());
        row.setUsuarioNombre(valorO(evento.getUsuarioNombre(), "-"));
        row.setRol(valorO(evento.getRol(), "-"));
        row.setModulo(valorO(evento.getModulo(), "-"));
        row.setSubmodulo(valorO(evento.getSubmodulo(), "-"));
        row.setModuloSubmodulo(buildModuloSubmodulo(evento.getModulo(), evento.getSubmodulo()));
        row.setAccion(valorO(evento.getAccion(), "-"));
        row.setEntidad(valorO(evento.getEntidad(), "-"));
        row.setEntidadId(valorO(evento.getEntidadId(), "-"));
        row.setEntidadEtiqueta(valorO(evento.getEntidadEtiqueta(), "-"));
        row.setResultado(valorO(evento.getResultado(), "-"));
        row.setIp(valorO(evento.getIp(), "-"));
        row.setResumen(valorO(evento.getResumen(), "-"));
        row.setRuta(valorO(evento.getRuta(), "-"));
        row.setCambios(deserializarCambios(evento.getDetalleJson()));
        return row;
    }

    private String buildModuloSubmodulo(String modulo, String submodulo) {
        String m = valorO(modulo, "-");
        String s = trimOrNull(submodulo);
        return s == null ? m : m + " | " + s;
    }

    private String serializarCambios(List<AuditoriaCambioItem> cambios) {
        try {
            return objectMapper.writeValueAsString(cambios == null ? List.of() : cambios);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private List<AuditoriaCambioItem> deserializarCambios(String detalleJson) {
        try {
            String source = StringUtils.hasText(detalleJson) ? detalleJson : "[]";
            return objectMapper.readValue(source, CAMBIOS_TYPE);
        } catch (Exception ex) {
            return new ArrayList<>();
        }
    }

    private Optional<Usuario> usuarioActual() {
        String username = usernameActual();
        if (!StringUtils.hasText(username)) {
            return Optional.empty();
        }
        return usuarioRepository.findByUsername(username);
    }

    private String usernameActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String username = authentication.getName();
        if (!StringUtils.hasText(username) || "anonymousUser".equalsIgnoreCase(username)) {
            return null;
        }
        return username.trim();
    }

    private String rutaActual() {
        HttpServletRequest request = requestActual();
        return request == null ? null : request.getRequestURI();
    }

    private String extraerIpActual() {
        HttpServletRequest request = requestActual();
        if (request == null) {
            return null;
        }

        String remoteAddr = request.getRemoteAddr();
        if (!esProxyConfiable(remoteAddr)) {
            return remoteAddr;
        }

        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            String candidate = forwarded.split(",")[0].trim();
            if (esIpValida(candidate)) {
                return candidate;
            }
        }

        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp) && esIpValida(realIp.trim())) {
            return realIp.trim();
        }
        return remoteAddr;
    }

    private HttpServletRequest requestActual() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    private boolean esProxyConfiable(String remoteAddr) {
        if (!StringUtils.hasText(remoteAddr)) {
            return false;
        }
        try {
            InetAddress ip = InetAddress.getByName(remoteAddr.trim());
            return ip.isLoopbackAddress()
                    || ip.isSiteLocalAddress()
                    || ip.isLinkLocalAddress()
                    || ip.isAnyLocalAddress();
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean esIpValida(String raw) {
        if (!StringUtils.hasText(raw)) {
            return false;
        }
        try {
            InetAddress.getByName(raw.trim());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String normalizarComparacion(Object value) {
        String text = trimOrNull(toSafeText(value));
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private String toSafeText(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toString();
        }
        if (value instanceof LocalDate localDate) {
            return localDate.toString();
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Map<?, ?> map) {
            List<String> values = new ArrayList<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                values.add(String.valueOf(entry.getKey()) + "=" + toSafeText(entry.getValue()));
            }
            return String.join(" | ", values);
        }
        if (value instanceof Iterable<?> iterable) {
            List<String> values = new ArrayList<>();
            for (Object item : iterable) {
                values.add(toSafeText(item));
            }
            return String.join(" | ", values);
        }
        return String.valueOf(value);
    }

    private String valorO(String valor, String defecto) {
        return StringUtils.hasText(valor) ? valor.trim() : defecto;
    }

    private String trimOrNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private String recortar(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
