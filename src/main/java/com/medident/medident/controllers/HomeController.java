package com.medident.medident.controller;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.GmHabitacionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

@Controller
public class HomeController {

    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository procedimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final GmHabitacionService gmHabitacionService;

    public HomeController(
            CitaRepository citaRepository,
            CalProcedimientoRepository procedimientoRepository,
            UsuarioRepository usuarioRepository,
            GmHabitacionService gmHabitacionService
    ) {
        this.citaRepository = citaRepository;
        this.procedimientoRepository = procedimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.gmHabitacionService = gmHabitacionService;
    }

    @GetMapping({"/", "/inicio"})
    public String inicio(
            @RequestParam(value = "fechaCirugias", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCirugias,

            @RequestParam(value = "fechaConsultas", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaConsultas,

            Model model,
            Principal principal
    ) {

        model.addAttribute("activeKey", "inicio");

        model.addAttribute("dashboardTitle", "Multimedica Quiche");
        model.addAttribute(
                "dashboardSubtitle",
                "Sistema de gestión para sanatorios y clínicas.\nRevisa cirugías, consultas y accesos rápidos."
        );

        model.addAttribute("esAdmin", true);
        model.addAttribute("modulosPermitidos", new HashSet<String>());

        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        model.addAttribute("usuarioNombreTopbar", nombreMostrableUsuario(usuario, principal));

        LocalDate hoy = LocalDate.now();
        LocalDate fechaCirugiasSeleccionada = (fechaCirugias != null) ? fechaCirugias : hoy.plusDays(1);
        LocalDate fechaConsultasSeleccionada = (fechaConsultas != null) ? fechaConsultas : hoy.plusDays(1);

        List<AgendaItem> cirugiasHoy = loadCirugias(clinicaId, hoy);
        List<AgendaItem> cirugiasFiltradas = loadCirugias(clinicaId, fechaCirugiasSeleccionada);

        List<AgendaItem> consultasHoy = loadConsultas(clinicaId, hoy);
        List<AgendaItem> consultasFiltradas = loadConsultas(clinicaId, fechaConsultasSeleccionada);

        model.addAttribute("cirugiasHoy", cirugiasHoy);
        model.addAttribute("cirugiasFiltro", cirugiasFiltradas);

        model.addAttribute("consultasHoy", consultasHoy);
        model.addAttribute("consultasFiltro", consultasFiltradas);

        model.addAttribute("hoy", hoy);
        model.addAttribute("fechaCirugiasSeleccionada", fechaCirugiasSeleccionada);
        model.addAttribute("fechaConsultasSeleccionada", fechaConsultasSeleccionada);

        model.addAttribute("cirugiasHoyCount", cirugiasHoy.size());
        model.addAttribute("consultasHoyCount", consultasHoy.size());
        model.addAttribute("agendaHoyCount", cirugiasHoy.size() + consultasHoy.size());

        return "index";
    }

    @GetMapping("/finanzas/historial")
    public String historialFinanciero(Model model, Principal principal) {
        model.addAttribute("usuarioNombreTopbar", nombreMostrableUsuario(usuarioActual(principal), principal));
        return "redirect:/historial-financiero";
    }

    @GetMapping("/gestion-general")
    public String gestionGeneral() {
        return "redirect:/general";
    }

    private List<AgendaItem> loadConsultas(Long clinicaId, LocalDate date) {
        Range r = dayRange(date);

        List<Cita> citas = citaRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        List<AgendaItem> out = new ArrayList<>();
        for (Cita c : citas) {
            out.add(toAgendaConsulta(c));
        }
        return out;
    }

    private List<AgendaItem> loadCirugias(Long clinicaId, LocalDate date) {
        Range r = dayRange(date);

        List<CalProcedimiento> procedimientos = procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        List<AgendaItem> out = new ArrayList<>();
        for (CalProcedimiento p : procedimientos) {
            out.add(toAgendaProcedimiento(p));
        }
        return out;
    }

    private static Range dayRange(LocalDate d) {
        LocalDateTime start = d.atStartOfDay();
        LocalDateTime endInclusive = d.atTime(LocalTime.MAX);
        return new Range(start, endInclusive);
    }

    private static class Range {
        private final LocalDateTime start;
        private final LocalDateTime endInclusive;

        private Range(LocalDateTime start, LocalDateTime endInclusive) {
            this.start = start;
            this.endInclusive = endInclusive;
        }
    }

    private AgendaItem toAgendaConsulta(Cita c) {
        LocalDateTime fh = c.getFechaHora();

        String paciente = "-";
        Paciente p = c.getPaciente();
        if (p != null) {
            String nombre = (nz(p.getNombres()) + " " + nz(p.getApellidos())).trim();
            Integer edad = null;
            try {
                edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
            } catch (Exception ignored) {
            }
            paciente = (edad != null && edad > 0)
                    ? (nombre + " · " + edad + "años")
                    : (nombre.isBlank() ? "-" : nombre);
        }

        String motivoRaw = nz(c.getMotivo()).trim();
        String tipoHuman = "Primera Consulta";
        String motivoSinPrefijo = motivoRaw;

        if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("PRIMERA_CONSULTA - ")) {
            tipoHuman = "Primera Consulta";
            motivoSinPrefijo = motivoRaw.substring("PRIMERA_CONSULTA - ".length()).trim();
        } else if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("RECONSULTA - ")) {
            tipoHuman = "Re-Consulta";
            motivoSinPrefijo = motivoRaw.substring("RECONSULTA - ".length()).trim();
        }

        String resumen3 = firstWords(motivoSinPrefijo, 3);
        String doctorAsignado = nombreDoctorAsignado(c);

        String titulo = resumen3.isBlank() ? "-" : resumen3;
        if (!doctorAsignado.isBlank()) {
            titulo = titulo + " · " + doctorAsignado;
        }

        StringBuilder detalle = new StringBuilder();
        detalle.append(motivoSinPrefijo.isBlank() ? "-" : motivoSinPrefijo);

        if (!doctorAsignado.isBlank()) {
            detalle.append("\nDr. asignado: ").append(doctorAsignado);
        }

        detalle.append("\nTipo: ").append(tipoHuman);

        String linkEditar = "/citas/" + c.getId() + "/editar?returnTo=/inicio";

        return new AgendaItem(
                "CONSULTA",
                c.getId(),
                titulo,
                paciente + " · " + tipoHuman,
                "-",
                "-",
                detalle.toString(),
                fh,
                linkEditar
        );
    }

    private AgendaItem toAgendaProcedimiento(CalProcedimiento p) {
        LocalDateTime fh = p.getFechaHora();

        String tipoProcedimiento = nz(p.getTituloCirugiaSnapshot()).trim();

        if (tipoProcedimiento.isBlank()) {
            tipoProcedimiento = nz(p.getDxPreOp()).trim();
        }

        if (tipoProcedimiento.isBlank()) {
            tipoProcedimiento = nz(p.getDxPostOp()).trim();
        }

        if (tipoProcedimiento.isBlank()) {
            tipoProcedimiento = "Procedimiento";
        }

        Long habitacionId = p.getHabitacionId();

        String cirujano = nz(p.getCirujano()).trim();
        String titulo = tipoProcedimiento + (cirujano.isBlank() ? "" : (" · " + cirujano));

        String quirofano = nz(p.getQuirofano()).trim();
        String habitacion = (habitacionId != null) ? ("Hab. " + habitacionId) : "-";

        String pacienteLine = (habitacionId != null) ? ("Habitación " + habitacionId) : "-";

        try {
            String snapNombre = nz(p.getPacienteNombreSnapshot()).trim();
            Integer snapEdad = p.getPacienteEdadSnapshot();
            if (!snapNombre.isBlank()) {
                pacienteLine = (snapEdad != null && snapEdad > 0)
                        ? (snapNombre + " · " + snapEdad + "años")
                        : snapNombre;
            }
        } catch (Exception ignored) {
        }

        if (!quirofano.isBlank()) {
            pacienteLine = pacienteLine + " - Quirófano: " + quirofano;
        }

        StringBuilder detalle = new StringBuilder();
        detalle.append("Procedimiento: ").append(tipoProcedimiento);
        detalle.append("\nCirujano: ").append(cirujano.isBlank() ? "-" : cirujano);

        String a1 = nz(p.getPrimerAyudante()).trim();
        String a2 = nz(p.getSegundoAyudante()).trim();
        String ane = nz(p.getAnestesiologo()).trim();
        String enf = nz(p.getEnfermeria()).trim();

        if (!a1.isBlank()) detalle.append("\n1er Ayudante: ").append(a1);
        if (!a2.isBlank()) detalle.append("\n2do Ayudante: ").append(a2);
        if (!ane.isBlank()) detalle.append("\nAnestesiólogo: ").append(ane);
        if (!enf.isBlank()) detalle.append("\nEnfermería: ").append(enf);

        if (!quirofano.isBlank()) detalle.append("\nQuirófano: ").append(quirofano);
        if (p.getDuracionMinutos() != null) detalle.append("\nDuración: ").append(p.getDuracionMinutos()).append(" min");

        String linkEditar = "/cirugias/" + p.getId() + "#notas-operatorias";

        return new AgendaItem(
                "PROCEDIMIENTO",
                p.getId(),
                titulo,
                pacienteLine,
                habitacion,
                quirofano,
                detalle.toString(),
                fh,
                linkEditar
        );
    }

    private String nombreDoctorAsignado(Cita cita) {
        if (cita == null || cita.getDoctorAsignado() == null) {
            return "";
        }
        return cita.getDoctorAsignado().trim();
    }

    private static String firstWords(String text, int maxWords) {
        String s = nz(text).trim();
        if (s.isBlank()) return "-";
        String[] parts = s.split("\\s+");
        int n = Math.min(parts.length, maxWords);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(parts[i]);
        }
        String r = out.toString().trim();
        return r.isBlank() ? "-" : r;
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private String nombreMostrableUsuario(Usuario usuario, Principal principal) {
        if (usuario != null && StringUtils.hasText(usuario.getNombreCompleto())) {
            return usuario.getNombreCompleto().trim();
        }
        return principal != null ? principal.getName() : "Usuario";
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    public static class AgendaItem {
        private final String tipo;
        private final Long id;
        private final String titulo;
        private final String paciente;
        private final String habitacion;
        private final String quirofano;
        private final String detalle;
        private final LocalDateTime fechaHora;
        private final String linkEditar;

        public AgendaItem(
                String tipo,
                Long id,
                String titulo,
                String paciente,
                String habitacion,
                String quirofano,
                String detalle,
                LocalDateTime fechaHora,
                String linkEditar
        ) {
            this.tipo = tipo;
            this.id = id;
            this.titulo = titulo;
            this.paciente = paciente;
            this.habitacion = habitacion;
            this.quirofano = quirofano;
            this.detalle = detalle;
            this.fechaHora = fechaHora;
            this.linkEditar = linkEditar;
        }

        public String getTipo() { return tipo; }
        public Long getId() { return id; }
        public String getTitulo() { return titulo; }
        public String getPaciente() { return paciente; }
        public String getHabitacion() { return habitacion; }
        public String getQuirofano() { return quirofano; }
        public String getDetalle() { return detalle; }
        public LocalDateTime getFechaHora() { return fechaHora; }
        public String getLinkEditar() { return linkEditar; }
    }
}