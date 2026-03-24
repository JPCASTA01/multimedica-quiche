package com.medident.medident.services;

import com.medident.medident.model.RegistroActividad;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.RegistroActividadRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RegistroActividadService {

    public static final String RESULTADO_OK = "OK";
    public static final String RESULTADO_ERROR = "ERROR";

    public static final String MODULO_SEGURIDAD = "SEGURIDAD";
    public static final String MODULO_USUARIOS = "USUARIOS";
    public static final String MODULO_PROVEEDORES = "PROVEEDORES";

    public static final String ACCION_LOGIN = "LOGIN";
    public static final String ACCION_LOGIN_FALLIDO = "LOGIN_FALLIDO";
    public static final String ACCION_LOGOUT = "LOGOUT";
    public static final String ACCION_ACCESO_DENEGADO = "ACCESO_DENEGADO";
    public static final String ACCION_SESION_INVALIDA = "SESION_INVALIDA";

    public static final String ACCION_CREAR = "CREAR";
    public static final String ACCION_EDITAR = "EDITAR";
    public static final String ACCION_ELIMINAR = "ELIMINAR";

    private final RegistroActividadRepository registroActividadRepository;

    public RegistroActividadService(RegistroActividadRepository registroActividadRepository) {
        this.registroActividadRepository = registroActividadRepository;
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

    public long eliminarRegistrosAnterioresA(LocalDateTime fechaHora) {
        return registroActividadRepository.deleteByFechaHoraBefore(fechaHora);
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
}