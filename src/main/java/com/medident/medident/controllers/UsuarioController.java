package com.medident.medident.controllers;

import com.medident.medident.model.ModuloSistema;
import com.medident.medident.model.Usuario;
import com.medident.medident.model.UsuarioTurno24Horas;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.UsuarioTurno24HorasRepository;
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

    private final UsuarioRepository usuarioRepository;
    private final ClinicaRepository clinicaRepository;
    private final UsuarioTurno24HorasRepository usuarioTurno24HorasRepository;
    private final PasswordEncoder passwordEncoder;

    private static final Path UPLOAD_DIR = Paths.get("uploads", "perfiles");

    public UsuarioController(UsuarioRepository usuarioRepository,
                             ClinicaRepository clinicaRepository,
                             UsuarioTurno24HorasRepository usuarioTurno24HorasRepository,
                             PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clinicaRepository = clinicaRepository;
        this.usuarioTurno24HorasRepository = usuarioTurno24HorasRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String listarUsuarios(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario u = new Usuario();
        u.setRol("RECEPCION");
        u.setActivo(true);

        model.addAttribute("usuario", u);
        model.addAttribute("turnos24hFechas", new ArrayList<LocalDate>());
        cargarCatalogos(model);
        model.addAttribute("modo", "nuevo");
        return "usuarios/form";
    }

    @PostMapping
    public String crear(@ModelAttribute("usuario") Usuario usuario,
                        @RequestParam(name = "clinicaId", required = false) Long clinicaId,
                        @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
                        @RequestParam(name = "turnos24hFechas", required = false) List<String> turnos24hFechas,
                        RedirectAttributes ra,
                        Model model,
                        Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        if (!StringUtils.hasText(usuario.getRol())) {
            model.addAttribute("error", "El rol es obligatorio (ej: ADMIN, FARMACIA, RECEPCION).");
            cargarCatalogos(model);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }
        usuario.setRol(usuario.getRol().trim().toUpperCase());

        if (!StringUtils.hasText(usuario.getPasswordPlain())) {
            model.addAttribute("error", "La contraseña es obligatoria para crear el usuario.");
            cargarCatalogos(model);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        String errorAcceso = validarRestriccionesAcceso(usuario);
        if (errorAcceso != null) {
            model.addAttribute("error", errorAcceso);
            cargarCatalogos(model);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        if (!"ADMIN".equalsIgnoreCase(usuario.getRol())) {
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                model.addAttribute("error", "Debes seleccionar al menos 1 módulo habilitado para este usuario.");
                cargarCatalogos(model);
                model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
                model.addAttribute("modo", "nuevo");
                return "usuarios/form";
            }

            if (usuario.getModuloInicial() != null && !mods.contains(usuario.getModuloInicial())) {
                model.addAttribute("error", "El módulo inicial debe estar dentro de los módulos habilitados para este usuario.");
                cargarCatalogos(model);
                model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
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
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            model.addAttribute("modo", "nuevo");
            return "usuarios/form";
        }

        usuarioRepository.save(usuario);
        sincronizarTurnos24h(usuario, turnos24hFechas);

        ra.addFlashAttribute("ok", "Usuario creado correctamente.");
        return "redirect:/usuarios";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, Authentication authentication) {
        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        usuario.setPasswordPlain(null);

        model.addAttribute("usuario", usuario);
        model.addAttribute("turnos24hFechas", obtenerFechasTurno24h(usuario.getId()));
        cargarCatalogos(model);
        model.addAttribute("modo", "editar");
        return "usuarios/form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute("usuario") Usuario form,
                             @RequestParam(name = "clinicaId", required = false) Long clinicaId,
                             @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
                             @RequestParam(name = "turnos24hFechas", required = false) List<String> turnos24hFechas,
                             RedirectAttributes ra,
                             Model model,
                             Authentication authentication) {

        cargarUsuarioTopbar(model, authentication);

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!StringUtils.hasText(form.getRol())) {
            model.addAttribute("error", "El rol es obligatorio (ej: ADMIN, FARMACIA, RECEPCION).");
            model.addAttribute("usuario", form);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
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

        usuario.setDiasPermitidos(form.getDiasPermitidos());
        usuario.setAccesoDesde(form.getAccesoDesde());
        usuario.setAccesoHasta(form.getAccesoHasta());

        String errorAcceso = validarRestriccionesAcceso(usuario);
        if (errorAcceso != null) {
            model.addAttribute("error", errorAcceso);
            model.addAttribute("usuario", usuario);
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            cargarCatalogos(model);
            model.addAttribute("modo", "editar");
            return "usuarios/form";
        }

        if (!"ADMIN".equalsIgnoreCase(rol)) {
            Set<ModuloSistema> mods = usuario.getModulosHabilitados();
            if (mods == null || mods.isEmpty()) {
                model.addAttribute("error", "Debes seleccionar al menos 1 módulo habilitado para este usuario.");
                model.addAttribute("usuario", usuario);
                model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
                cargarCatalogos(model);
                model.addAttribute("modo", "editar");
                return "usuarios/form";
            }

            if (usuario.getModuloInicial() != null && !mods.contains(usuario.getModuloInicial())) {
                model.addAttribute("error", "El módulo inicial debe estar dentro de los módulos habilitados para este usuario.");
                model.addAttribute("usuario", usuario);
                model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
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
            model.addAttribute("turnos24hFechas", parsearFechasTurno(turnos24hFechas));
            cargarCatalogos(model);
            model.addAttribute("modo", "editar");
            return "usuarios/form";
        }

        usuarioRepository.save(usuario);
        sincronizarTurnos24h(usuario, turnos24hFechas);

        ra.addFlashAttribute("ok", "Usuario actualizado correctamente.");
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

        usuarioTurno24HorasRepository.deleteByUsuarioId(id);
        usuarioRepository.deleteById(id);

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

    private List<LocalDate> obtenerFechasTurno24h(Long usuarioId) {
        return usuarioTurno24HorasRepository.findByUsuarioIdOrderByFechaAsc(usuarioId)
                .stream()
                .map(UsuarioTurno24Horas::getFecha)
                .collect(Collectors.toList());
    }

    private List<LocalDate> parsearFechasTurno(List<String> fechas) {
        if (fechas == null || fechas.isEmpty()) {
            return new ArrayList<>();
        }

        Set<LocalDate> unicas = new TreeSet<>();

        for (String valor : fechas) {
            if (!StringUtils.hasText(valor)) continue;
            try {
                unicas.add(LocalDate.parse(valor.trim()));
            } catch (Exception ignored) {
            }
        }

        return new ArrayList<>(unicas);
    }

    private void sincronizarTurnos24h(Usuario usuario, List<String> fechas) {
        List<LocalDate> fechasValidas = parsearFechasTurno(fechas);

        usuarioTurno24HorasRepository.deleteByUsuarioId(usuario.getId());

        if (fechasValidas.isEmpty()) {
            return;
        }

        List<UsuarioTurno24Horas> nuevos = fechasValidas.stream()
                .map(fecha -> new UsuarioTurno24Horas(usuario, fecha))
                .collect(Collectors.toList());

        usuarioTurno24HorasRepository.saveAll(nuevos);
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        String nombre = "Usuario";

        if (authentication != null && authentication.isAuthenticated()
                && StringUtils.hasText(authentication.getName())) {

            String username = authentication.getName().trim();

            Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);
            if (usuario != null && StringUtils.hasText(usuario.getNombreCompleto())) {
                nombre = usuario.getNombreCompleto().trim();
            } else {
                nombre = username;
            }
        }

        model.addAttribute("usuarioNombreTopbar", nombre);
    }

    private String guardarFotoSiAplica(MultipartFile fotoPerfil) throws IOException {
        if (fotoPerfil == null || fotoPerfil.isEmpty()) return null;

        String original = StringUtils.cleanPath(
                fotoPerfil.getOriginalFilename() == null ? "" : fotoPerfil.getOriginalFilename()
        );

        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0 && dot < original.length() - 1) {
            ext = original.substring(dot).toLowerCase();
        }

        if (!(ext.equals(".png") || ext.equals(".jpg") || ext.equals(".jpeg") || ext.equals(".webp"))) {
            throw new IOException("Formato no permitido");
        }

        Files.createDirectories(UPLOAD_DIR);

        String filename = UUID.randomUUID() + ext;
        Path target = UPLOAD_DIR.resolve(filename).normalize();

        Files.copy(fotoPerfil.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return "/uploads/perfiles/" + filename;
    }
}