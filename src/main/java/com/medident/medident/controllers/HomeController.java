package com.medident.medident.controller;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.GmHabitacionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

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
    public String inicio(Model model, Principal principal) {

        model.addAttribute("activeKey", "inicio");

        model.addAttribute("dashboardTitle", "Multimedica Quiche");
        model.addAttribute("dashboardSubtitle",
                "Sistema de gestión para sanatorios y clínicas.\nRevisa cirugías, consultas y accesos rápidos.");

        model.addAttribute("esAdmin", true);
        model.addAttribute("modulosPermitidos", new HashSet<String>());

        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        LocalDate hoy = LocalDate.now();
        LocalDate manana = hoy.plusDays(1);

        List<AgendaItem> cirugiasHoy = loadCirugias(clinicaId, hoy);
        List<AgendaItem> cirugiasManana = loadCirugias(clinicaId, manana);

        List<AgendaItem> consultasHoy = loadConsultas(clinicaId, hoy);
        List<AgendaItem> consultasManana = loadConsultas(clinicaId, manana);

        model.addAttribute("cirugiasHoy", cirugiasHoy);
        model.addAttribute("cirugiasManana", cirugiasManana);
        model.addAttribute("consultasHoy", consultasHoy);
        model.addAttribute("consultasManana", consultasManana);

        model.addAttribute("hoy", hoy);
        model.addAttribute("manana", manana);

        return "index";
    }

    @GetMapping("/finanzas/historial")
    public String historialFinanciero(Model model) {
        return "redirect:/historial-financiero";
    }

    /**
     * Alias histórico: antes existía una vista en /gestion-general.
     * Hoy el módulo real vive en /general (GeneralController).
     * Dejamos este endpoint SOLO como redirect para no romper links viejos.
     */
    @GetMapping("/gestion-general")
    public String gestionGeneral() {
        return "redirect:/general";
    }

    // =========================
    // Loaders
    // =========================

    private List<AgendaItem> loadConsultas(Long clinicaId, LocalDate date) {
        Range r = dayRange(date);

        List<Cita> citas = citaRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        List<AgendaItem> out = new ArrayList<>();
        for (Cita c : citas) out.add(toAgendaConsulta(c));
        return out;
    }

    private List<AgendaItem> loadCirugias(Long clinicaId, LocalDate date) {
        Range r = dayRange(date);

        List<CalProcedimiento> procedimientos = procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        List<AgendaItem> out = new ArrayList<>();
        for (CalProcedimiento p : procedimientos) out.add(toAgendaProcedimiento(p));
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

    // =========================
    // Mappers -> AgendaItem
    // =========================

    private AgendaItem toAgendaConsulta(Cita c) {
        LocalDateTime fh = c.getFechaHora();

        String paciente = "-";
        Paciente p = c.getPaciente();
        if (p != null) {
            String nombre = (nz(p.getNombres()) + " " + nz(p.getApellidos())).trim();
            Integer edad = null;
            try {
                edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
            } catch (Exception ignored) {}
            paciente = (edad != null && edad > 0) ? (nombre + " · " + edad + "años") : (nombre.isBlank() ? "-" : nombre);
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
        String titulo = (resumen3.isBlank() ? "-" : resumen3);

        String detalle = (motivoSinPrefijo.isBlank() ? "-" : motivoSinPrefijo);

        String linkEditar = "/citas/" + c.getId() + "/editar?returnTo=/inicio";

        return new AgendaItem(
                "CONSULTA",
                c.getId(),
                titulo,
                paciente + " · " + tipoHuman,
                "-",
                "-",
                detalle,
                fh,
                linkEditar
        );
    }

    private AgendaItem toAgendaProcedimiento(CalProcedimiento p) {
        LocalDateTime fh = p.getFechaHora();

        // 1) Tipo del procedimiento (vivo desde habitación)
        String tipoProcedimiento = "Procedimiento";
        Long habitacionId = p.getHabitacionId();

        if (habitacionId != null) {
            try {
                GmHabitacion h = gmHabitacionService.getOrThrow(habitacionId);
                String t = nz(h.getTituloProcedimiento()).trim();
                if (!t.isBlank()) tipoProcedimiento = t;
            } catch (Exception ignored) {}
        }

        // 2) Dr asignado
        String cirujano = nz(p.getCirujano()).trim();
        String titulo = tipoProcedimiento + (cirujano.isBlank() ? "" : (" · " + cirujano));

        // 3) Paciente + quirófano
        String quirofano = nz(p.getQuirofano()).trim();
        String habitacion = (habitacionId != null) ? ("Hab. " + habitacionId) : "-";

        String pacienteLine = (habitacionId != null) ? ("Habitación " + habitacionId) : "-";

        // 3.1) Preferir snapshot
        try {
            String snapNombre = nz(p.getPacienteNombreSnapshot()).trim();
            Integer snapEdad = p.getPacienteEdadSnapshot();
            if (!snapNombre.isBlank()) {
                pacienteLine = (snapEdad != null && snapEdad > 0)
                        ? (snapNombre + " · " + snapEdad + "años")
                        : snapNombre;
            }
        } catch (Exception ignored) {}

        // 3.2) Si no hay snapshot, intentar habitación
        if ((pacienteLine.startsWith("Habitación") || pacienteLine.equals("-")) && habitacionId != null) {
            try {
                GmHabitacion h = gmHabitacionService.getOrThrow(habitacionId);
                String nombre = nz(h.getPacienteNombre()).trim();
                Integer edad = h.getPacienteEdad();
                if (!nombre.isBlank()) {
                    pacienteLine = (edad != null && edad > 0)
                            ? (nombre + " · " + edad + "años")
                            : nombre;
                }
            } catch (Exception ignored) {}
        }

        if (!quirofano.isBlank()) {
            pacienteLine = pacienteLine + " - Quirófano: " + quirofano;
        }

        StringBuilder detalle = new StringBuilder();
        detalle.append("Cirujano: ").append(cirujano.isBlank() ? "-" : cirujano);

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

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // =========================
    // ViewModel para agenda
    // =========================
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