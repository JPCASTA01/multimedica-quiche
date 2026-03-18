package com.medident.medident.controllers;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.model.UsuarioTurno24Horas;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
import com.medident.medident.services.RegistroActividadService;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private static final long MAX_USUARIOS = 15L;
    private static final Path UPLOAD_DIR = Paths.get("uploads", "perfiles");

    private final UsuarioRepository usuarioRepository;
    private final ClinicaRepository clinicaRepository;
    private final UsuarioTurno24HorasRepository usuarioTurno24HorasRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistroActividadService registroActividadService;

    public UsuarioController(UsuarioRepository usuarioRepository,
                             ClinicaRepository clinicaRepository,
                             UsuarioTurno24HorasRepository usuarioTurno24HorasRepository,
                             PasswordEncoder passwordEncoder,
                             RegistroActividadService registroActividadService) {
        this.usuarioRepository = usuarioRepository;
        this.clinicaRepository = clinicaRepository;
        this.usuarioTurno24HorasRepository = usuarioTurno24HorasRepository;
        this.passwordEncoder = passwordEncoder;
        this.registroActividadService = registroActividadService;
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

        if (usuarioRepository.count() >= MAX_USUARIOS) {
            model.addAttribute("error", "Se alcanzó el límite máximo de 15 usuarios. Para crear uno nuevo, elimina o desactiva otro usuario antes de continuar.");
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
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                model.addAttribute("error", "Debes seleccionar al menos 1 módulo habilitado para este usuario.");
                cargarCatalogos(model);
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }

            if (usuario.getModuloInicial() != null && !mods.contains(usuario.getModuloInicial())) {
                model.addAttribute("error", "El módulo inicial debe estar dentro de los módulos habilitados para este usuario.");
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
            model.addAttribute("error", "El rol es obligatorio (ej: ADMIN, FARMACIA, RECEPCION).");
            model.addAttribute("usuario", form);
            cargarCatalogos(model);
            model.addAttribute("modo", "editar");
            return "usuarios/form";
        }

        String rol = form.getRol().trim().toUpperCase();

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
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                model.addAttribute("error", "Debes seleccionar al menos 1 módulo habilitado para este usuario.");
                model.addAttribute("usuario", usuario);
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }

            if (usuario.getModuloInicial() != null && !mods.contains(usuario.getModuloInicial())) {
                model.addAttribute("error", "El módulo inicial debe estar dentro de los módulos habilitados para este usuario.");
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

    @GetMapping("/{id}/horarios")
    public String editarHorarios(@PathVariable Long id,
                                 Model model,
                                 Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        model.addAttribute("usuario", usuario);
        model.addAttribute("turnos24hFechas", obtenerFechasTurno24h(usuario.getId()));
        model.addAttribute("diasSemana", diasSemanaOrdenados());
        model.addAttribute("diasSemanaLabels", diasSemanaLabels());

        return "usuarios/horarios";
    }

    @PostMapping("/{id}/horarios")
    public String actualizarHorarios(@PathVariable Long id,
                                     @RequestParam(name = "diasPermitidos", required = false) List<DayOfWeek> diasPermitidos,
                                     @RequestParam(name = "accesoDesde", required = false) String accesoDesde,
                                     @RequestParam(name = "accesoHasta", required = false) String accesoHasta,
                                     @RequestParam(name = "turnos24hFechas", required = false) List<String> turnos24hFechas,
                                     RedirectAttributes ra,
                                     Model model,
                                     Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        usuario.setDiasPermitidos(new LinkedHashSet<>(diasPermitidos != null ? diasPermitidos : Collections.emptyList()));
        usuario.setAccesoDesde(parsearHora(accesoDesde));
        usuario.setAccesoHasta(parsearHora(accesoHasta));

        String errorAcceso = validarRestriccionesAcceso(usuario);
        if (errorAcceso != null) {
            model.addAttribute("error", errorAcceso);
            model.addAttribute("usuario", usuario);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            model.addAttribute("diasSemana", diasSemanaOrdenados());
            model.addAttribute("diasSemanaLabels", diasSemanaLabels());
            return "usuarios/horarios";
        }

        usuarioRepository.save(usuario);
        sincronizarTurnos24h(usuario, turnos24hFechas);

        ra.addFlashAttribute("ok", "Horarios actualizados correctamente.");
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

        String nombre = valorSeguro(usuario.getNombreCompleto());
        String username = valorSeguro(usuario.getUsername());

        usuarioTurno24HorasRepository.deleteByUsuarioId(id);
        usuarioRepository.deleteById(id);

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

        ra.addFlashAttribute("ok", "Usuario eliminado correctamente.");
        return "redirect:/usuarios";
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("modulos", ModuloSistema.selectables());
        model.addAttribute("clinicas", clinicaRepository.findAll());
        model.addAttribute("diasSemana", diasSemanaOrdenados());
        model.addAttribute("diasSemanaLabels", diasSemanaLabels());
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

    private String validarRestriccionesAcceso(Usuario usuario) {
        boolean tieneHoraDesde = usuario.getAccesoDesde() != null;
        boolean tieneHoraHasta = usuario.getAccesoHasta() != null;

        if (usuario.getDiasPermitidos() == null || usuario.getDiasPermitidos().isEmpty()) {
            return "Debes seleccionar al menos 1 día permitido.";
        }

        if (tieneHoraDesde != tieneHoraHasta) {
            return "Debes indicar 'Desde' y 'Hasta' en el horario permitido.";
        }

        if (!tieneHoraDesde) {
            return "Debes configurar el horario permitido del usuario.";
        }

        return null;
    }

    private java.time.LocalTime parsearHora(String valor) {
        if (!StringUtils.hasText(valor)) {
            return null;
        }
        try {
            return java.time.LocalTime.parse(valor.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private List<LocalDate> obtenerFechasTurno24h(Long usuarioId) {
        return usuarioTurno24HorasRepository.findByUsuarioIdOrderByFechaAsc(usuarioId)
                .stream()
                .map(UsuarioTurno24Horas::getFecha)
                .collect(Collectors.toList());
    }

    private List<LocalDate> parsearFechasTurno(List<String> turnos24hFechas) {
        if (turnos24hFechas == null || turnos24hFechas.isEmpty()) {
            return new ArrayList<>();
        }

        Set<LocalDate> unicas = new LinkedHashSet<>();
        for (String v : turnos24hFechas) {
            if (!StringUtils.hasText(v)) {
                continue;
            }
            try {
                unicas.add(LocalDate.parse(v.trim()));
            } catch (Exception ignored) {
            }
        }

        List<LocalDate> fechas = new ArrayList<>(unicas);
        fechas.sort(Comparator.naturalOrder());
        return fechas;
    }

    private void sincronizarTurnos24h(Usuario usuario, List<String> turnos24hFechas) {
        usuarioTurno24HorasRepository.deleteByUsuarioId(usuario.getId());

        List<LocalDate> fechas = parsearFechasTurno(turnos24hFechas);
        for (LocalDate fecha : fechas) {
            UsuarioTurno24Horas turno = new UsuarioTurno24Horas();
            turno.setUsuario(usuario);
            turno.setFecha(fecha);
            usuarioTurno24HorasRepository.save(turno);
        }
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

    private String valorSeguro(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : "—";
    }
}