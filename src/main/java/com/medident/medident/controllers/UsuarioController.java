package com.medident.medident.controllers;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.model.UsuarioTurno24Horas;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import com.medident.medident.services.RegistroActividadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.*;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private static final Logger log = LoggerFactory.getLogger(UsuarioController.class);
    private static final long MAX_USUARIOS = 20L;
    private static final Path UPLOAD_DIR = Paths.get("uploads", "perfiles");

    private final UsuarioRepository usuarioRepository;
    private final ClinicaRepository clinicaRepository;
    private final UsuarioTurno24HorasRepository usuarioTurno24HorasRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistroActividadService registroActividadService;
    private final SessionRegistry sessionRegistry;

    public UsuarioController(UsuarioRepository usuarioRepository,
                             ClinicaRepository clinicaRepository,
                             UsuarioTurno24HorasRepository usuarioTurno24HorasRepository,
                             PasswordEncoder passwordEncoder,
                             RegistroActividadService registroActividadService,
                             SessionRegistry sessionRegistry) {
        this.usuarioRepository = usuarioRepository;
        this.clinicaRepository = clinicaRepository;
        this.usuarioTurno24HorasRepository = usuarioTurno24HorasRepository;
        this.passwordEncoder = passwordEncoder;
        this.registroActividadService = registroActividadService;
        this.sessionRegistry = sessionRegistry;
    }

    @GetMapping
    public String listarUsuarios(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);
        model.addAttribute("usuarios", usuarioRepository.findAllOrderedForView());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario u = new Usuario();
        u.setRol("RECEPCION");
        u.setActivo(true);

        model.addAttribute("usuario", u);
        cargarCatalogos(model);
        model.addAttribute("modo", "nuevo");
        return "usuarios/form";
    }

    @PostMapping
    public String crear(@ModelAttribute("usuario") Usuario usuario,
                        @RequestParam(name = "clinicaId", required = false) Long clinicaId,
                        @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
                        RedirectAttributes ra,
                        Model model,
                        Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        if (usuarioRepository.countByActivoTrue() >= MAX_USUARIOS) {
            model.addAttribute("error", "Se alcanzó el límite máximo de 20 usuarios. Para crear uno nuevo, elimina o desactiva otro usuario antes de continuar.");
            cargarCatalogos(model);
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        if (!StringUtils.hasText(usuario.getRol())) {
            model.addAttribute("error", "El rol es obligatorio (ej: ADMIN, FARMACIA, RECEPCION).");
            cargarCatalogos(model);
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }
        usuario.setRol(usuario.getRol().trim().toUpperCase());

        if (!StringUtils.hasText(usuario.getPasswordPlain())) {
            model.addAttribute("error", "La contraseña es obligatoria para crear el usuario.");
            cargarCatalogos(model);
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        if (!"ADMIN".equalsIgnoreCase(usuario.getRol())) {
            sanitizarModulosNoAdmin(usuario);

            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                model.addAttribute("error", "Debes seleccionar al menos 1 módulo habilitado para este usuario.");
                cargarCatalogos(model);
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }

            String errorInventario = validarPermisosInventario(usuario);
            if (errorInventario != null) {
                model.addAttribute("error", errorInventario);
                cargarCatalogos(model);
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }

            String errorModuloInicial = validarModuloInicial(usuario, true);
            if (errorModuloInicial != null) {
                model.addAttribute("error", errorModuloInicial);
                cargarCatalogos(model);
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }
        } else {
            String errorModuloInicial = validarModuloInicial(usuario, false);
            if (errorModuloInicial != null) {
                model.addAttribute("error", errorModuloInicial);
                cargarCatalogos(model);
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }
        }

        usuario.setPassword(passwordEncoder.encode(usuario.getPasswordPlain()));
        usuario.setPasswordPlain(null);

        if (clinicaId != null) {
            clinicaRepository.findById(clinicaId).ifPresent(usuario::setClinica);
        } else {
            usuario.setClinica(null);
        }

        try {
            String fotoUrl = guardarFotoSiAplica(fotoPerfil);
            if (fotoUrl != null) {
                usuario.setFotoPerfilUrl(fotoUrl);
            }
        } catch (IOException e) {
            model.addAttribute("error", "No se pudo guardar la foto de perfil.");
            cargarCatalogos(model);
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        usuarioRepository.save(usuario);

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_USUARIOS,
                RegistroActividadService.ACCION_CREAR,
                "USUARIO",
                usuario.getId(),
                "Se creó el usuario: " + valorSeguro(usuario.getNombreCompleto()) + " (" + valorSeguro(usuario.getUsername()) + ")",
                RegistroActividadService.RESULTADO_OK,
                null
        );

        ra.addFlashAttribute("ok", "Usuario creado correctamente. Ahora puedes configurar sus horarios.");
        return "redirect:/usuarios";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        usuario.setPasswordPlain(null);

        model.addAttribute("usuario", usuario);
        cargarCatalogos(model);
        model.addAttribute("modo", "editar");
        return "usuarios/form";
    }

    @GetMapping("/{id}")
    public String redirigirAEdicion(@PathVariable Long id) {
        return "redirect:/usuarios/" + id + "/editar";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute("usuario") Usuario form,
                             @RequestParam(name = "clinicaId", required = false) Long clinicaId,
                             @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
                             RedirectAttributes ra,
                             Model model,
                             Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!StringUtils.hasText(form.getRol())) {
            String error = "El rol es obligatorio (ej: ADMIN, FARMACIA, RECEPCION).";
            registrarRechazoActualizacion(id, error, authentication);
            model.addAttribute("error", error);
            model.addAttribute("usuario", form);
            cargarCatalogos(model);
            model.addAttribute("modo", "editar");
            return "usuarios/form";
        }

        String rol = form.getRol().trim().toUpperCase();
        log.info(
                "Actualización de usuario recibida. usuarioId={}, rol={}, modulos={}",
                id,
                rol,
                form.getModulosHabilitados()
        );

        usuario.setNombreCompleto(form.getNombreCompleto());
        usuario.setUsername(form.getUsername());
        usuario.setRol(rol);
        usuario.setActivo(form.isActivo());

        usuario.setFechaNacimiento(form.getFechaNacimiento());
        usuario.setTelefono(form.getTelefono());
        usuario.setDpi(form.getDpi());
        usuario.setCorreoInstitucional(form.getCorreoInstitucional());

        usuario.setModulosHabilitados(form.getModulosHabilitados());
        usuario.setModuloInicial(form.getModuloInicial());

        if (!"ADMIN".equalsIgnoreCase(rol)) {
            sanitizarModulosNoAdmin(usuario);
            normalizarModuloInicialDeshabilitado(usuario);

            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                String error = "Debes seleccionar al menos 1 módulo habilitado para este usuario.";
                registrarRechazoActualizacion(id, error, authentication);
                model.addAttribute("error", error);
                model.addAttribute("usuario", usuario);
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }

            String errorInventario = validarPermisosInventario(usuario);
            if (errorInventario != null) {
                registrarRechazoActualizacion(id, errorInventario, authentication);
                model.addAttribute("error", errorInventario);
                model.addAttribute("usuario", usuario);
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }

            String errorModuloInicial = validarModuloInicial(usuario, true);
            if (errorModuloInicial != null) {
                registrarRechazoActualizacion(id, errorModuloInicial, authentication);
                model.addAttribute("error", errorModuloInicial);
                model.addAttribute("usuario", usuario);
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }
        } else {
            String errorModuloInicial = validarModuloInicial(usuario, false);
            if (errorModuloInicial != null) {
                registrarRechazoActualizacion(id, errorModuloInicial, authentication);
                model.addAttribute("error", errorModuloInicial);
                model.addAttribute("usuario", usuario);
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }
        }

        if (clinicaId != null) {
            clinicaRepository.findById(clinicaId).ifPresent(usuario::setClinica);
        } else {
            usuario.setClinica(null);
        }

        if (StringUtils.hasText(form.getPasswordPlain())) {
            usuario.setPassword(passwordEncoder.encode(form.getPasswordPlain()));
        }

        try {
            String fotoUrl = guardarFotoSiAplica(fotoPerfil);
            if (fotoUrl != null) {
                usuario.setFotoPerfilUrl(fotoUrl);
            }
        } catch (IOException e) {
            registrarRechazoActualizacion(id, "No se pudo guardar la foto de perfil.", authentication);
            model.addAttribute("error", "No se pudo guardar la foto de perfil.");
            model.addAttribute("usuario", usuario);
            cargarCatalogos(model);
            model.addAttribute("modo", "editar");
            return "usuarios/form";
        }

        usuarioRepository.save(usuario);

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_USUARIOS,
                RegistroActividadService.ACCION_EDITAR,
                "USUARIO",
                usuario.getId(),
                "Se actualizó el usuario: " + valorSeguro(usuario.getNombreCompleto()) + " (" + valorSeguro(usuario.getUsername()) + ")",
                RegistroActividadService.RESULTADO_OK,
                null
        );

        ra.addFlashAttribute("ok", "Usuario actualizado correctamente.");
        return "redirect:/usuarios";
    }

    private void registrarRechazoActualizacion(Long usuarioId, String motivo, Authentication authentication) {
        log.warn("Actualización de usuario rechazada. usuarioId={}, motivo={}", usuarioId, motivo);
        try {
            registroActividadService.registrar(
                    obtenerUsuarioActual(authentication),
                    RegistroActividadService.MODULO_USUARIOS,
                    RegistroActividadService.ACCION_EDITAR,
                    "USUARIO",
                    usuarioId,
                    "No se actualizaron los permisos o datos del usuario. Motivo: " + motivo,
                    RegistroActividadService.RESULTADO_ERROR,
                    null
            );
        } catch (RuntimeException ex) {
            log.error("No se pudo auditar el rechazo de actualización del usuarioId={}", usuarioId, ex);
        }
    }

    @GetMapping("/{id}/horarios")
    public String editarHorarios(@PathVariable Long id,
                                 Model model,
                                 Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        model.addAttribute("usuario", usuario);
        model.addAttribute("turnosConfigurados", obtenerTurnos(usuario.getId()));
        model.addAttribute("diasSemana", diasSemanaOrdenados());
        model.addAttribute("diasSemanaLabels", diasSemanaLabels());

        return "usuarios/horarios";
    }

    @PostMapping("/{id}/horarios")
    @Transactional
    public String actualizarHorarios(@PathVariable Long id,
                                     @RequestParam(name = "usarSoloTurnos", defaultValue = "false") boolean usarSoloTurnos,
                                     @RequestParam(name = "diasPermitidos", required = false) List<DayOfWeek> diasPermitidos,
                                     @RequestParam(name = "accesoDesde", required = false) String accesoDesde,
                                     @RequestParam(name = "accesoHasta", required = false) String accesoHasta,
                                     @RequestParam(name = "turnosInicio", required = false) List<String> turnosInicio,
                                     @RequestParam(name = "turnosFin", required = false) List<String> turnosFin,
                                     RedirectAttributes ra,
                                     Model model,
                                     Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        usuario.setUsarSoloTurnos(usarSoloTurnos);
        usuario.setDiasPermitidos(new LinkedHashSet<>(diasPermitidos != null ? diasPermitidos : Collections.emptyList()));
        usuario.setAccesoDesde(parsearHora(accesoDesde));
        usuario.setAccesoHasta(parsearHora(accesoHasta));

        List<UsuarioTurno24Horas> turnos = parsearTurnos(turnosInicio, turnosFin);

        String errorAcceso = validarRestriccionesAcceso(usuario, turnos, turnosInicio, turnosFin);
        if (errorAcceso != null) {
            model.addAttribute("error", errorAcceso);
            model.addAttribute("usuario", usuario);
            model.addAttribute("turnosConfigurados", turnos);
            model.addAttribute("diasSemana", diasSemanaOrdenados());
            model.addAttribute("diasSemanaLabels", diasSemanaLabels());
            return "usuarios/horarios";
        }

        if (esMismoUsuarioAutenticado(usuario, authentication)
                && !puedeAccederAhoraConNuevaConfiguracion(usuario, turnos)) {
            model.addAttribute("error",
                    "No se guardaron los cambios porque esta configuración te dejaría sin acceso en este momento. " +
                            "Agrega un turno vigente ahora, ajusta el horario base actual o realiza este cambio desde otro usuario administrador.");
            model.addAttribute("usuario", usuario);
            model.addAttribute("turnosConfigurados", turnos);
            model.addAttribute("diasSemana", diasSemanaOrdenados());
            model.addAttribute("diasSemanaLabels", diasSemanaLabels());
            return "usuarios/horarios";
        }

        usuarioRepository.save(usuario);
        sincronizarTurnos(usuario, turnos);

        ra.addFlashAttribute("ok", "Horarios actualizados correctamente.");
        return "redirect:/usuarios/" + usuario.getId() + "/horarios";
    }

    @PostMapping("/{id}/cerrar-sesiones")
    public String cerrarSesiones(@PathVariable Long id,
                                 Authentication authentication,
                                 RedirectAttributes ra) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (esMismoUsuarioAutenticado(usuario, authentication)) {
            ra.addFlashAttribute("ok", "No puedes cerrar tus propias sesiones desde esta opción.");
            return "redirect:/usuarios";
        }

        int sesionesCerradas = cerrarSesionesActivasDeUsuario(usuario.getUsername());

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_USUARIOS,
                RegistroActividadService.ACCION_EDITAR,
                "USUARIO",
                usuario.getId(),
                "Se cerraron " + sesionesCerradas + " sesiones activas del usuario: "
                        + valorSeguro(usuario.getNombreCompleto()) + " (" + valorSeguro(usuario.getUsername()) + ")",
                RegistroActividadService.RESULTADO_OK,
                null
        );

        if (sesionesCerradas > 0) {
            ra.addFlashAttribute("ok", "Se cerraron " + sesionesCerradas + " sesiones activas de " + valorSeguro(usuario.getNombreCompleto()) + ".");
        } else {
            ra.addFlashAttribute("ok", "El usuario " + valorSeguro(usuario.getNombreCompleto()) + " no tenía sesiones activas.");
        }

        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           Authentication authentication,
                           RedirectAttributes ra) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (authentication != null && authentication.getName() != null
                && authentication.getName().equalsIgnoreCase(usuario.getUsername())) {
            ra.addFlashAttribute("ok", "No puedes eliminar tu propio usuario.");
            return "redirect:/usuarios";
        }

        cerrarSesionesActivasDeUsuario(usuario.getUsername());

        String nombre = valorSeguro(usuario.getNombreCompleto());
        String username = valorSeguro(usuario.getUsername());

        usuario.setActivo(false);
        usuarioRepository.save(usuario);

        Usuario actor = obtenerUsuarioActual(authentication);
        registroActividadService.registrar(
                actor,
                RegistroActividadService.MODULO_USUARIOS,
                RegistroActividadService.ACCION_ELIMINAR,
                "USUARIO",
                id,
                "Se eliminó el usuario: " + nombre + " (" + username + ")",
                RegistroActividadService.RESULTADO_OK,
                null
        );

        ra.addFlashAttribute("ok", "Usuario desactivado correctamente.");
        return "redirect:/usuarios";
    }

    private void sanitizarModulosNoAdmin(Usuario usuario) {
        if (usuario == null) {
            return;
        }

        Set<ModuloSistema> modsLimpios = new LinkedHashSet<>();
        if (usuario.getModulosHabilitados() != null) {
            for (ModuloSistema modulo : usuario.getModulosHabilitados()) {
                if (modulo != null && modulo != ModuloSistema.USUARIOS) {
                    modsLimpios.add(modulo);
                }
            }
        }

        for (ModuloSistema modulo : List.copyOf(modsLimpios)) {
            if (modulo.esSubmodulo()) {
                modsLimpios.add(modulo.getPadre());
            }
        }

        for (ModuloSistema padre : ModuloSistema.modulosPrincipales()) {
            if (!padre.esModuloPadre() || modsLimpios.contains(padre)) {
                continue;
            }
            modsLimpios.removeIf(modulo -> padre.equals(modulo.getPadre()));
        }

        usuario.setModulosHabilitados(modsLimpios);

        if (usuario.getModuloInicial() == ModuloSistema.USUARIOS) {
            usuario.setModuloInicial(null);
        }
    }

    private String validarPermisosInventario(Usuario usuario) {
        if (usuario == null || usuario.getModulosHabilitados() == null) {
            return null;
        }

        Set<ModuloSistema> mods = usuario.getModulosHabilitados();

        for (ModuloSistema modulo : mods) {
            if (modulo != null && modulo.esSubmodulo() && !mods.contains(modulo.getPadre())) {
                return "Si habilitas submódulos, también debe quedar habilitado su módulo padre.";
            }
        }

        for (ModuloSistema padre : ModuloSistema.modulosPrincipales()) {
            if (!padre.esModuloPadre() || !padre.requiereAlMenosUnSubmodulo() || !mods.contains(padre)) {
                continue;
            }
            boolean tieneSubmodulos = ModuloSistema.submodulosDe(padre).stream().anyMatch(mods::contains);
            if (tieneSubmodulos) {
                continue;
            }
            if (padre == ModuloSistema.INVENTARIO_GENERAL) {
                return "Si habilitas Inventario General, debes seleccionar al menos 1 submódulo de inventario para ese usuario.";
            }
            return "Si habilitas " + padre.getLabel() + ", debes seleccionar al menos 1 submódulo para ese usuario.";
        }

        return null;
    }

    private String validarModuloInicial(Usuario usuario, boolean exigirQueEsteHabilitado) {
        if (usuario == null || usuario.getModuloInicial() == null) {
            return null;
        }

        if (usuario.getModuloInicial().esSubmodulo()) {
            return "El módulo inicial no puede ser un submódulo. Debe ser un módulo principal habilitado para este usuario.";
        }

        if (usuario.getModuloInicial() == ModuloSistema.USUARIOS) {
            return "El módulo inicial no puede ser Administración de Usuarios.";
        }

        if (exigirQueEsteHabilitado) {
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || !mods.contains(usuario.getModuloInicial())) {
                return "El módulo inicial debe estar dentro de los módulos habilitados para este usuario.";
            }
        }

        return null;
    }

    private void normalizarModuloInicialDeshabilitado(Usuario usuario) {
        if (usuario == null || usuario.getModuloInicial() == null || usuario.getModuloInicial().esSubmodulo()) {
            return;
        }

        Set<ModuloSistema> mods = usuario.getModulosHabilitados();
        if (mods == null || !mods.contains(usuario.getModuloInicial())) {
            usuario.setModuloInicial(null);
        }
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("modulos", ModuloSistema.selectables());
        model.addAttribute("modulosPrincipales", ModuloSistema.modulosPrincipales());
        model.addAttribute("modulosIniciales", ModuloSistema.modulosInicialesPermitidos());
        model.addAttribute("modulosJerarquicos", construirModulosJerarquicos());

        model.addAttribute("clinicas", clinicaRepository.findAll());
        model.addAttribute("diasSemana", diasSemanaOrdenados());
        model.addAttribute("diasSemanaLabels", diasSemanaLabels());
    }

    private List<ModuloJerarquicoView> construirModulosJerarquicos() {
        List<ModuloJerarquicoView> grupos = new ArrayList<>();
        grupos.add(new ModuloJerarquicoView(
                ModuloSistema.INVENTARIO_GENERAL,
                "Submodulos de Inventario General",
                "Activa el modulo padre y luego elige que submodulos internos podra ver el usuario.",
                ModuloSistema.inventarioSubmodulos(),
                true
        ));
        grupos.add(new ModuloJerarquicoView(
                ModuloSistema.CONTABILIDAD,
                "Submodulos de Contabilidad",
                "El modulo padre abre la portada. Activa aqui los flujos contables internos que podra usar el usuario.",
                ModuloSistema.submodulosDe(ModuloSistema.CONTABILIDAD),
                false
        ));
        grupos.add(new ModuloJerarquicoView(
                ModuloSistema.CERTIFICACIONES,
                "Submodulos de Certificaciones",
                "Selecciona los documentos medicos concretos a los que tendra acceso el usuario.",
                ModuloSistema.submodulosDe(ModuloSistema.CERTIFICACIONES),
                false
        ));
        grupos.add(new ModuloJerarquicoView(
                ModuloSistema.GENERAL,
                "Submodulos de General",
                "Controla de forma independiente cada area administrativa y operativa del modulo General.",
                ModuloSistema.submodulosDe(ModuloSistema.GENERAL),
                false
        ));
        return grupos;
    }

    public static final class ModuloJerarquicoView {
        private final ModuloSistema padre;
        private final String titulo;
        private final String descripcion;
        private final List<ModuloSistema> submodulos;
        private final boolean requiereAlMenosUno;

        public ModuloJerarquicoView(ModuloSistema padre,
                                    String titulo,
                                    String descripcion,
                                    List<ModuloSistema> submodulos,
                                    boolean requiereAlMenosUno) {
            this.padre = padre;
            this.titulo = titulo;
            this.descripcion = descripcion;
            this.submodulos = submodulos;
            this.requiereAlMenosUno = requiereAlMenosUno;
        }

        public ModuloSistema getPadre() {
            return padre;
        }

        public String getTitulo() {
            return titulo;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public List<ModuloSistema> getSubmodulos() {
            return submodulos;
        }

        public boolean isRequiereAlMenosUno() {
            return requiereAlMenosUno;
        }
    }

    private List<DayOfWeek> diasSemanaOrdenados() {
        return List.of(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY
        );
    }

    private Map<String, String> diasSemanaLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("MONDAY", "Lunes");
        labels.put("TUESDAY", "Martes");
        labels.put("WEDNESDAY", "Miércoles");
        labels.put("THURSDAY", "Jueves");
        labels.put("FRIDAY", "Viernes");
        labels.put("SATURDAY", "Sábado");
        labels.put("SUNDAY", "Domingo");
        return labels;
    }

    private String validarRestriccionesAcceso(Usuario usuario,
                                              List<UsuarioTurno24Horas> turnos,
                                              List<String> turnosInicioRaw,
                                              List<String> turnosFinRaw) {

        boolean usarSoloTurnos = usuario.isUsarSoloTurnos();
        boolean tieneHoraDesde = usuario.getAccesoDesde() != null;
        boolean tieneHoraHasta = usuario.getAccesoHasta() != null;
        boolean tieneTurnos = turnos != null && !turnos.isEmpty();
        boolean hayIntentoTurnos = hayContenido(turnosInicioRaw) || hayContenido(turnosFinRaw);
        boolean tieneDias = usuario.getDiasPermitidos() != null && !usuario.getDiasPermitidos().isEmpty();

        if (hayIntentoTurnos && !tieneTurnos) {
            return "Cada turno debe tener fecha y hora de inicio y de fin válidas.";
        }

        if (tieneTurnos) {
            for (UsuarioTurno24Horas turno : turnos) {
                if (turno.getInicio() == null || turno.getFin() == null) {
                    return "Todos los turnos deben tener inicio y fin.";
                }
                if (!turno.getFin().isAfter(turno.getInicio())) {
                    return "La fecha/hora de fin de cada turno debe ser mayor que la fecha/hora de inicio.";
                }
            }

            for (int i = 1; i < turnos.size(); i++) {
                UsuarioTurno24Horas anterior = turnos.get(i - 1);
                UsuarioTurno24Horas actual = turnos.get(i);

                if (actual.getInicio().isBefore(anterior.getFin())) {
                    return "Hay turnos traslapados. Revisa los rangos configurados.";
                }
            }
        }

        if (usarSoloTurnos) {
            if (!tieneTurnos) {
                return "Si activas 'Usar solo turnos asignados', debes configurar al menos 1 turno.";
            }
            return null;
        }

        if (tieneTurnos) {
            if (tieneHoraDesde != tieneHoraHasta) {
                return "Si configuras horario base, debes indicar 'Desde' y 'Hasta'.";
            }
            return null;
        }

        if (!tieneDias && !tieneHoraDesde && !tieneHoraHasta) {
            return "Debes configurar al menos una de estas opciones: horario base o turnos.";
        }

        if (tieneHoraDesde != tieneHoraHasta) {
            return "Debes indicar 'Desde' y 'Hasta' en el horario base.";
        }

        if (tieneHoraDesde && !tieneDias) {
            return "Si configuras horario base, debes seleccionar al menos 1 día permitido.";
        }

        if (!tieneHoraDesde && tieneDias) {
            return "Si seleccionas días permitidos, también debes configurar la hora 'Desde' y 'Hasta'.";
        }

        return null;
    }

    private LocalTime parsearHora(String valor) {
        if (!StringUtils.hasText(valor)) {
            return null;
        }
        try {
            return LocalTime.parse(valor.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime parsearFechaHora(String valor) {
        if (!StringUtils.hasText(valor)) {
            return null;
        }
        try {
            return LocalDateTime.parse(valor.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private List<UsuarioTurno24Horas> obtenerTurnos(Long usuarioId) {
        return usuarioTurno24HorasRepository.findByUsuarioIdOrderByInicioAsc(usuarioId);
    }

    private List<UsuarioTurno24Horas> parsearTurnos(List<String> turnosInicio, List<String> turnosFin) {
        Map<String, UsuarioTurno24Horas> unicos = new LinkedHashMap<>();

        int total = Math.max(
                turnosInicio != null ? turnosInicio.size() : 0,
                turnosFin != null ? turnosFin.size() : 0
        );

        for (int i = 0; i < total; i++) {
            String inicioRaw = obtenerValor(turnosInicio, i);
            String finRaw = obtenerValor(turnosFin, i);

            if (!StringUtils.hasText(inicioRaw) && !StringUtils.hasText(finRaw)) {
                continue;
            }

            LocalDateTime inicio = parsearFechaHora(inicioRaw);
            LocalDateTime fin = parsearFechaHora(finRaw);

            String llave = (inicio != null ? inicio.toString() : "null") + "|" + (fin != null ? fin.toString() : "null");

            if (unicos.containsKey(llave)) {
                continue;
            }

            UsuarioTurno24Horas turno = new UsuarioTurno24Horas();
            turno.setInicio(inicio);
            turno.setFin(fin);
            unicos.put(llave, turno);
        }

        List<UsuarioTurno24Horas> turnos = new ArrayList<>(unicos.values());
        turnos.sort(Comparator.comparing(
                UsuarioTurno24Horas::getInicio,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));
        return turnos;
    }

    private void sincronizarTurnos(Usuario usuario, List<UsuarioTurno24Horas> turnos) {
        List<UsuarioTurno24Horas> existentes = usuarioTurno24HorasRepository.findByUsuarioIdOrderByInicioAsc(usuario.getId());
        if (!existentes.isEmpty()) {
            usuarioTurno24HorasRepository.deleteAllInBatch(existentes);
            usuarioTurno24HorasRepository.flush();
        }

        if (turnos == null || turnos.isEmpty()) {
            return;
        }

        List<UsuarioTurno24Horas> limpios = turnos.stream()
                .filter(t -> t.getInicio() != null && t.getFin() != null)
                .collect(Collectors.toMap(
                        t -> t.getInicio().toString() + "|" + t.getFin().toString(),
                        t -> {
                            t.setUsuario(usuario);
                            return t;
                        },
                        (a, b) -> a,
                        LinkedHashMap::new
                ))
                .values()
                .stream()
                .toList();

        usuarioTurno24HorasRepository.saveAll(limpios);
        usuarioTurno24HorasRepository.flush();
    }

    private boolean puedeAccederAhoraConNuevaConfiguracion(Usuario usuario, List<UsuarioTurno24Horas> turnos) {
        LocalDateTime ahora = LocalDateTime.now();

        boolean tieneTurnoActivo = turnos != null && turnos.stream().anyMatch(t ->
                t.getInicio() != null
                        && t.getFin() != null
                        && !ahora.isBefore(t.getInicio())
                        && !ahora.isAfter(t.getFin())
        );

        if (usuario.isUsarSoloTurnos()) {
            return tieneTurnoActivo;
        }

        if (tieneTurnoActivo) {
            return true;
        }

        if (usuario.getDiasPermitidos() == null || usuario.getDiasPermitidos().isEmpty()) {
            return false;
        }

        if (!usuario.getDiasPermitidos().contains(ahora.getDayOfWeek())) {
            return false;
        }

        LocalTime desde = usuario.getAccesoDesde();
        LocalTime hasta = usuario.getAccesoHasta();
        LocalTime horaActual = ahora.toLocalTime();

        if (desde == null || hasta == null) {
            return false;
        }

        return estaDentroDelHorario(horaActual, desde, hasta);
    }

    private boolean estaDentroDelHorario(LocalTime ahora, LocalTime desde, LocalTime hasta) {
        if (desde.equals(hasta)) {
            return true;
        }

        if (desde.isBefore(hasta) || desde.equals(hasta)) {
            return !ahora.isBefore(desde) && !ahora.isAfter(hasta);
        }

        return !ahora.isBefore(desde) || !ahora.isAfter(hasta);
    }

    private boolean esMismoUsuarioAutenticado(Usuario usuario, Authentication authentication) {
        return authentication != null
                && authentication.getName() != null
                && usuario != null
                && StringUtils.hasText(usuario.getUsername())
                && authentication.getName().equalsIgnoreCase(usuario.getUsername());
    }

    private boolean hayContenido(List<String> valores) {
        if (valores == null || valores.isEmpty()) {
            return false;
        }
        for (String valor : valores) {
            if (StringUtils.hasText(valor)) {
                return true;
            }
        }
        return false;
    }

    private String obtenerValor(List<String> valores, int index) {
        if (valores == null || index < 0 || index >= valores.size()) {
            return null;
        }
        return valores.get(index);
    }

    private String guardarFotoSiAplica(MultipartFile fotoPerfil) throws IOException {
        if (fotoPerfil == null || fotoPerfil.isEmpty()) {
            return null;
        }

        Files.createDirectories(UPLOAD_DIR);

        String originalName = fotoPerfil.getOriginalFilename();
        String extension = obtenerExtension(originalName);
        String fileName = UUID.randomUUID() + (extension.isBlank() ? "" : "." + extension);

        Path destino = UPLOAD_DIR.resolve(fileName);
        Files.copy(fotoPerfil.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

        return "/uploads/perfiles/" + fileName;
    }

    private String obtenerExtension(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).trim().toLowerCase();
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }

        usuarioRepository.findByUsername(authentication.getName())
                .ifPresent(usuario -> model.addAttribute("usuarioTopbar", usuario));
    }

    private Usuario obtenerUsuarioActual(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }
        return usuarioRepository.findByUsername(authentication.getName()).orElse(null);
    }


    private int cerrarSesionesActivasDeUsuario(String username) {
        if (!StringUtils.hasText(username)) {
            return 0;
        }

        int total = 0;

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            String principalUsername = extraerUsernamePrincipal(principal);

            if (!username.equalsIgnoreCase(principalUsername)) {
                continue;
            }

            List<SessionInformation> sesiones = sessionRegistry.getAllSessions(principal, false);
            for (SessionInformation sessionInformation : sesiones) {
                if (sessionInformation != null && !sessionInformation.isExpired()) {
                    sessionInformation.expireNow();
                    total++;
                }
            }
        }

        return total;
    }

    private String extraerUsernamePrincipal(Object principal) {
        if (principal == null) {
            return "";
        }

        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }

        if (principal instanceof String value) {
            return value;
        }

        return principal.toString();
    }

    private String valorSeguro(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : "—";
    }
}
