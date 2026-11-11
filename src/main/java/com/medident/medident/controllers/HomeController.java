package com.medident.medident.controller;

import com.medident.medident.model.Cita;
import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.DashboardInicioService;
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
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Controller
public class HomeController {

    private static final ZoneId GUATEMALA = ZoneId.of("America/Guatemala");
    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository procedimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final DashboardInicioService dashboardInicio;

    public HomeController(
            CitaRepository citaRepository,
            CalProcedimientoRepository procedimientoRepository,
            UsuarioRepository usuarioRepository,
            DashboardInicioService dashboardInicio
    ) {
        this.citaRepository = citaRepository;
        this.procedimientoRepository = procedimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.dashboardInicio = dashboardInicio;
    }

    @GetMapping({"/", "/inicio"})
    public String inicio(
            @RequestParam(value = "fechaConsultas", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaConsultas,
            @RequestParam(value = "fechaCirugias", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaCirugias,

            Model model,
            Principal principal
    ) {

        model.addAttribute("activeKey", "inicio");

        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        model.addAttribute("usuarioNombreTopbar", nombreMostrableUsuario(usuario, principal));

        LocalDate hoy = LocalDate.now(GUATEMALA);
        LocalDate fechaConsultasSeleccionada = (fechaConsultas != null) ? fechaConsultas : hoy.plusDays(1);
        LocalDate fechaCirugiasSeleccionada = (fechaCirugias != null) ? fechaCirugias : hoy.plusDays(1);
        Set<?> permisos = model.getAttribute("modulosPermitidos") instanceof Set<?> modulos ? modulos : Set.of();

        boolean puedeVerConsultas = permisos.contains("CITAS");
        List<AgendaItem> consultasHoy = puedeVerConsultas ? loadConsultas(clinicaId, hoy) : List.of();
        List<AgendaItem> consultasFiltradas = puedeVerConsultas && !hoy.equals(fechaConsultasSeleccionada)
                ? loadConsultas(clinicaId, fechaConsultasSeleccionada) : consultasHoy;

        model.addAttribute("consultasHoy", consultasHoy);
        model.addAttribute("consultasFiltro", consultasFiltradas);
        model.addAttribute("verConsultas", puedeVerConsultas);
        model.addAttribute("fechaConsultasSeleccionada", fechaConsultasSeleccionada);

        boolean puedeVerCirugias = permisos.contains("CIRUGIAS");
        List<AgendaItem> cirugiasHoy = puedeVerCirugias ? loadCirugias(clinicaId, hoy) : List.of();
        List<AgendaItem> cirugiasFiltradas = puedeVerCirugias && !hoy.equals(fechaCirugiasSeleccionada)
                ? loadCirugias(clinicaId, fechaCirugiasSeleccionada) : cirugiasHoy;
        model.addAttribute("verCirugias", puedeVerCirugias);
        model.addAttribute("cirugiasHoy", cirugiasHoy);
        model.addAttribute("cirugiasFiltro", cirugiasFiltradas);
        model.addAttribute("fechaCirugiasSeleccionada", fechaCirugiasSeleccionada);
        model.addAttribute("cirugiasHoyCount", cirugiasHoy.size());
        model.addAttribute("consultasHoyCount", consultasHoy.size());
        model.addAttribute("agendaHoyCount", cirugiasHoy.size() + consultasHoy.size());

        model.addAttribute("dashboard", dashboardInicio.cargar(clinicaId, hoy, permisos));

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
        Range rango = dayRange(date);
        return procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                        clinicaId, rango.start, rango.endInclusive)
                .stream().map(this::toAgendaCirugia).toList();
    }

    private AgendaItem toAgendaCirugia(CalProcedimiento procedimiento) {
        String nombre = nz(procedimiento.getPacienteNombreSnapshot()).trim();
        Integer edad = procedimiento.getPacienteEdadSnapshot();
        String paciente = nombre.isEmpty() ? "Paciente no registrado"
                : edad == null ? nombre : nombre + " · " + edad + " años";
        String cirugia = nz(procedimiento.getTituloCirugiaSnapshot()).trim();
        if (cirugia.isEmpty()) cirugia = "Cirugía programada";
        String cirujano = nz(procedimiento.getCirujano()).trim();
        String titulo = cirujano.isEmpty() ? cirugia : cirugia + " · " + cirujano;
        String quirofano = nz(procedimiento.getQuirofano()).trim();
        String detalle = "Procedimiento: " + cirugia;
        if (!cirujano.isEmpty()) detalle += "\nCirujano: " + cirujano;
        return new AgendaItem("PROCEDIMIENTO", procedimiento.getId(), titulo, paciente, "-", quirofano,
                detalle, procedimiento.getFechaHora(), "/cirugias/" + procedimiento.getId() + "#notas-operatorias");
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
