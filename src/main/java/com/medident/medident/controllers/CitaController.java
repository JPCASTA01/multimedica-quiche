package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.CalProcedimientoRepository;
import com.medident.medident.repositories.CirugiaNotaEntryRepository;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.ClinicaRepository;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.AgendaNotificacionService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.NotaOperatoriaCuentaService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Controller
@RequestMapping("/citas")
public class CitaController {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Logger log = LoggerFactory.getLogger(CitaController.class);

    private final CitaRepository citaRepository;
    private final CalProcedimientoRepository procedimientoRepository;
    private final CirugiaNotaEntryRepository notaEntryRepository;

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClinicaRepository clinicaRepository;
    private final DoctorRepository doctorRepository;

    private final GmHabitacionService gmHabitacionService;
    private final AgendaNotificacionService agendaNotificacionService;
    private final NotaOperatoriaCuentaService notaOperatoriaCuentaService;

    public CitaController(
            CitaRepository citaRepository,
            CalProcedimientoRepository procedimientoRepository,
            CirugiaNotaEntryRepository notaEntryRepository,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository,
            ClinicaRepository clinicaRepository,
            DoctorRepository doctorRepository,
            GmHabitacionService gmHabitacionService,
            AgendaNotificacionService agendaNotificacionService,
            NotaOperatoriaCuentaService notaOperatoriaCuentaService
    ) {
        this.citaRepository = citaRepository;
        this.procedimientoRepository = procedimientoRepository;
        this.notaEntryRepository = notaEntryRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.clinicaRepository = clinicaRepository;
        this.doctorRepository = doctorRepository;
        this.gmHabitacionService = gmHabitacionService;
        this.agendaNotificacionService = agendaNotificacionService;
        this.notaOperatoriaCuentaService = notaOperatoriaCuentaService;
    }

    // =========================================================
    // /citas -> Calendario
    // =========================================================
    @GetMapping
    public String homeCalendario() {
        return "redirect:/citas/calendario?view=semana";
    }

    // =========================================================
    // Calendario (día/semana/mes) mostrando Consultas + Procedimientos
    // =========================================================
    @GetMapping("/calendario")
    @Transactional(readOnly = true)
    public String calendario(
            @RequestParam(required = false) String view,   // dia | semana | mes
            @RequestParam(required = false) String fecha,  // yyyy-MM-dd
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        String v = normalizeView(view);
        LocalDate base = (fecha == null || fecha.isBlank())
                ? LocalDate.now()
                : LocalDate.parse(fecha, ISO_DATE);

        Range r = computeRange(v, base);

        // 1) Consultas (Citas)
        List<Cita> citas = citaRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        // 2) Procedimientos
        List<CalProcedimiento> procedimientos = procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, r.start, r.endInclusive
        );

        // 3) Convertir a items unificados
        List<CalendarItem> rawItems = new ArrayList<>();
        for (Cita c : citas) rawItems.add(toItemConsulta(c));
        for (CalProcedimiento p : procedimientos) rawItems.add(toItemProcedimiento(p));

        rawItems.sort(Comparator.comparing(CalendarItem::getFechaHora));

        model.addAttribute("view", v);
        model.addAttribute("baseDate", base);
        model.addAttribute("prevDate", prevBase(v, base));
        model.addAttribute("nextDate", nextBase(v, base));
        model.addAttribute("activeKey", "citas");

        if ("dia".equals(v)) {
            int startHour = 0;
            int endHour = 24;

            int pxPerMin = 1;

            int timelineHeight = (endHour - startHour) * 60 * pxPerMin;

            model.addAttribute("startHour", startHour);
            model.addAttribute("endHour", endHour);
            model.addAttribute("timelineHeight", timelineHeight);

            model.addAttribute("timeSlots", buildTimeSlots30m(startHour, endHour));
            model.addAttribute("hours", buildHourLabels(startHour, endHour));

            List<CalendarItem> positioned = layoutDay(rawItems, startHour, endHour, pxPerMin);

            model.addAttribute("items", positioned);

        } else if ("semana".equals(v)) {
            LocalDate monday = base.with(DayOfWeek.MONDAY);

            List<String> days = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                days.add(monday.plusDays(i).format(ISO_DATE));
            }
            model.addAttribute("weekDays", days);

            Map<String, List<CalendarItem>> byDay = new LinkedHashMap<>();
            for (String d : days) byDay.put(d, new ArrayList<>());

            for (CalendarItem it : rawItems) {
                String k = it.getFechaHora().toLocalDate().format(ISO_DATE);
                if (byDay.containsKey(k)) byDay.get(k).add(it);
            }
            model.addAttribute("weekItems", byDay);

        } else {
            LocalDate first = base.withDayOfMonth(1);
            LocalDate startGrid = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate last = base.with(TemporalAdjusters.lastDayOfMonth());
            LocalDate endGrid = last.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

            List<List<String>> weeks = new ArrayList<>();
            LocalDate cursor = startGrid;
            while (!cursor.isAfter(endGrid)) {
                List<String> w = new ArrayList<>();
                for (int i = 0; i < 7; i++) {
                    w.add(cursor.format(ISO_DATE));
                    cursor = cursor.plusDays(1);
                }
                weeks.add(w);
            }

            Map<String, List<CalendarItem>> byDay = new HashMap<>();
            for (CalendarItem it : rawItems) {
                String k = it.getFechaHora().toLocalDate().format(ISO_DATE);
                byDay.computeIfAbsent(k, kk -> new ArrayList<>()).add(it);
            }

            model.addAttribute("monthWeeks", weeks);
            model.addAttribute("monthItems", byDay);
            model.addAttribute("monthFirst", first);
        }

        return "citas/calendario";
    }

    // =========================================================
    // Nueva Consulta (manual) -> paciente nuevo o registrado + Cita
    // =========================================================
    @GetMapping("/nueva-consulta")
    public String nuevaConsulta(
            @RequestParam(required = false) String returnTo,
            @RequestParam(required = false) String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        model.addAttribute("pacientes", pacientes);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));
        model.addAttribute("doctoresAgenda", doctorRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("doctorAsignadoIdSel", null);
        model.addAttribute("jornadaMedicaSel", false);
        boolean preselectRegistrado = pacienteId != null && pacientes.stream().anyMatch(p -> Objects.equals(p.getId(), pacienteId));
        Paciente seleccionado = preselectRegistrado
                ? pacientes.stream().filter(p -> Objects.equals(p.getId(), pacienteId)).findFirst().orElse(null)
                : null;
        model.addAttribute("tipoPacienteSel", preselectRegistrado ? "REGISTRADO" : safeTrim(tipoPaciente));
        model.addAttribute("pacienteSelectedId", preselectRegistrado ? pacienteId : null);
        model.addAttribute("pacienteSelectedLabel", seleccionado != null ? buildPacienteLabel(seleccionado) : null);

        return "citas/nueva-consulta";
    }

    @PostMapping("/nueva-consulta")
    public String guardarNuevaConsulta(
            @RequestParam(required = false) String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombres,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam String tipoConsulta,
            @RequestParam String motivo,
            @RequestParam String fecha,
            @RequestParam String hora,
            @RequestParam Integer duracionMinutos,
            @RequestParam(required = false) Long doctorAsignadoId,
            @RequestParam(required = false) String doctorSuplente,
            @RequestParam(required = false, defaultValue = "false") boolean jornadaMedica,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra,
            Model model
    ) {
        Usuario usuario = usuarioActual(principal);
        Clinica clinica = usuario.getClinica();

        Paciente paciente;
        try {
            paciente = resolverPacienteConsulta(
                    clinica,
                    tipoPaciente,
                    pacienteId,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteNombre,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo
            );
        } catch (IllegalArgumentException ex) {
            Paciente duplicado = esErrorPacienteDuplicado(ex.getMessage())
                    ? buscarPacienteDuplicadoEnClinica(
                    clinica.getId(),
                    pacienteNombres,
                    pacienteApellidos,
                    parseIntegerOrNull(pacienteEdad),
                    pacienteDpi,
                    pacienteTelefono,
                    pacienteCorreo
            )
                    : null;

            return renderNuevaConsultaForm(
                    model,
                    principal,
                    returnTo,
                    duplicado != null ? "REGISTRADO" : tipoPaciente,
                    duplicado != null ? duplicado.getId() : pacienteId,
                    duplicado != null ? buildPacienteLabel(duplicado) : null,
                    duplicado != null ? safeTrim(duplicado.getNombres()) : pacienteNombres,
                    duplicado != null ? safeTrim(duplicado.getApellidos()) : pacienteApellidos,
                    duplicado != null ? buildPacienteEdadTexto(duplicado) : pacienteEdad,
                    duplicado != null ? safeTrim(duplicado.getTelefono()) : pacienteTelefono,
                    duplicado != null ? normalizarDpiPaciente(duplicado.getDpi()) : pacienteDpi,
                    duplicado != null ? safeTrim(duplicado.getEmail()) : pacienteCorreo,
                    fecha,
                    hora,
                    duracionMinutos,
                    tipoConsulta,
                    doctorAsignadoId,
                    "",
                    doctorSuplente,
                    jornadaMedica,
                    motivo,
                    ex.getMessage()
            );
        }

        Doctor doctorAgenda = resolverDoctorActivoOrNull(doctorAsignadoId);
        String doctorAsignadoNorm = doctorAgenda != null
                ? normalizarDoctor(doctorAgenda.getNombre())
                : "";
        String doctorSuplenteNorm = normalizarDoctor(doctorSuplente);

        if (doctorAsignadoNorm.isBlank()) {
            return renderNuevaConsultaForm(
                    model,
                    principal,
                    returnTo,
                    tipoPaciente,
                    pacienteId,
                    null,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo,
                    fecha,
                    hora,
                    duracionMinutos,
                    tipoConsulta,
                    doctorAsignadoId,
                    "",
                    doctorSuplente,
                    jornadaMedica,
                    motivo,
                    "Debes ingresar el Dr. Asignado."
            );
        }

        if (doctorAsignadoNorm.equalsIgnoreCase(doctorSuplenteNorm)) {
            doctorSuplenteNorm = "";
        }

        LocalDateTime fh = LocalDateTime.of(LocalDate.parse(fecha), LocalTime.parse(hora));
        int minutos = normalizarDuracionConsulta(duracionMinutos);

        if (tieneChoqueConsulta(clinica.getId(), fh, minutos, null)) {
            return renderNuevaConsultaForm(
                    model,
                    principal,
                    returnTo,
                    tipoPaciente,
                    pacienteId,
                    null,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo,
                    fecha,
                    hora,
                    duracionMinutos,
                    tipoConsulta,
                    doctorAsignadoId,
                    doctorAsignadoNorm,
                    doctorSuplenteNorm,
                    jornadaMedica,
                    motivo,
                    "Choque de horario: ya existe una cita/procedimiento en ese rango."
            );
        }

        Cita cita = new Cita();
        cita.setClinica(clinica);
        cita.setPaciente(paciente);

        // Se mantiene el usuario autenticado como doctor responsable interno del registro
        cita.setDoctor(usuario);

        cita.setDoctorAgenda(doctorAgenda);
        cita.setDoctorAsignado(doctorAsignadoNorm);
        cita.setDoctorSuplente(doctorSuplenteNorm);

        cita.setFechaHora(fh);

        String tipo = nz(tipoConsulta).trim();
        String mot = nz(motivo).trim();
        cita.setMotivo((tipo.isBlank() ? "" : (tipo + " - ")) + mot);

        cita.setEstado(EstadoCita.PENDIENTE);
        cita.setDuracionMinutos(minutos);
        cita.setJornadaMedica(jornadaMedica);

        citaRepository.save(cita);
        if (!cita.isJornadaMedica()) {
            agendaNotificacionService.notificarConsulta(cita);
        }

        ra.addFlashAttribute("success", "Consulta agendada correctamente.");
        return "redirect:" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
    }

    @GetMapping("/{id}/editar")
    public String editarConsulta(
            @PathVariable Long id,
            @RequestParam(required = false) String returnTo,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        Cita cita = citaRepository.findById(id).orElseThrow();
        if (cita.getClinica() == null || !Objects.equals(cita.getClinica().getId(), clinicaId)) {
            throw new RuntimeException("Cita no pertenece a la clínica.");
        }

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));
        List<Doctor> doctoresAgenda = doctorRepository.findByActivoTrueOrderByNombreAsc();

        LocalDateTime fh = cita.getFechaHora();
        String fecha = (fh != null) ? fh.toLocalDate().format(ISO_DATE) : "";
        String hora = (fh != null) ? fh.toLocalTime().format(HHMM) : "";

        int duracionMinutosSel = normalizarDuracionConsulta(cita.getDuracionMinutos());

        String tipoSel = "";
        String motivoSel = nz(cita.getMotivo()).trim();

        if (motivoSel.startsWith("PRIMERA_CONSULTA - ")) {
            tipoSel = "PRIMERA_CONSULTA";
            motivoSel = motivoSel.substring("PRIMERA_CONSULTA - ".length()).trim();
        } else if (motivoSel.startsWith("RECONSULTA - ")) {
            tipoSel = "RECONSULTA";
            motivoSel = motivoSel.substring("RECONSULTA - ".length()).trim();
        }

        Paciente paciente = cita.getPaciente();
        Long pacienteId = (paciente != null) ? paciente.getId() : null;
        String pacienteLabel = "";
        String pacienteNombres = "";
        String pacienteApellidos = "";
        Integer pacienteEdad = null;
        String pacienteTelefono = "";
        String pacienteDpi = "";
        String pacienteCorreo = "";

        if (paciente != null) {
            pacienteLabel = (nz(paciente.getNombres()) + " " + nz(paciente.getApellidos())).trim();
            pacienteNombres = nz(paciente.getNombres()).trim();
            pacienteApellidos = nz(paciente.getApellidos()).trim();
            pacienteEdad = (paciente.getEdadCalculada() != null) ? paciente.getEdadCalculada() : paciente.getEdad();
            pacienteTelefono = nz(paciente.getTelefono()).trim();
            pacienteDpi = nz(paciente.getDpi()).trim();
            pacienteCorreo = nz(paciente.getEmail()).trim();
        }

        Long doctorAsignadoIdSel = cita.getDoctorAgenda() != null ? cita.getDoctorAgenda().getId() : null;
        String doctorAsignadoSel = nz(cita.getDoctorAsignado()).trim();
        if (doctorAsignadoSel.isBlank() && cita.getDoctor() != null) {
            doctorAsignadoSel = nz(cita.getDoctor().getNombreCompleto()).trim();
        }
        if (doctorAsignadoIdSel == null) {
            doctorAsignadoIdSel = resolverDoctorIdPorNombre(doctorAsignadoSel, doctoresAgenda);
        }

        String doctorSuplenteSel = nz(cita.getDoctorSuplente()).trim();

        model.addAttribute("citaId", id);
        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));
        model.addAttribute("fecha", fecha);
        model.addAttribute("hora", hora);
        model.addAttribute("duracionMinutos", duracionMinutosSel);
        model.addAttribute("tipoConsultaSel", tipoSel);
        model.addAttribute("motivoSel", motivoSel);

        model.addAttribute("tipoPacienteSel", "REGISTRADO");
        model.addAttribute("pacienteSelectedId", pacienteId);
        model.addAttribute("pacienteSelectedLabel", pacienteLabel);
        model.addAttribute("pacienteNombresSel", pacienteNombres);
        model.addAttribute("pacienteApellidosSel", pacienteApellidos);
        model.addAttribute("pacienteNombreSel", joinNombre(pacienteNombres, pacienteApellidos));
        model.addAttribute("pacienteEdadSel", pacienteEdad);
        model.addAttribute("pacienteTelefonoSel", pacienteTelefono);
        model.addAttribute("pacienteDpiSel", pacienteDpi);
        model.addAttribute("pacienteCorreoSel", pacienteCorreo);

        model.addAttribute("doctoresAgenda", doctoresAgenda);
        model.addAttribute("doctorAsignadoIdSel", doctorAsignadoIdSel);
        model.addAttribute("doctorAsignadoSel", doctorAsignadoSel);
        model.addAttribute("doctorSuplenteSel", doctorSuplenteSel);
        model.addAttribute("jornadaMedicaSel", cita.isJornadaMedica());

        return "citas/editar";
    }

    @PostMapping("/{id}/editar")
    public String actualizarConsulta(
            @PathVariable Long id,
            @RequestParam(required = false) String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombres,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam String tipoConsulta,
            @RequestParam String motivo,
            @RequestParam String fecha,
            @RequestParam String hora,
            @RequestParam Integer duracionMinutos,
            @RequestParam(required = false) Long doctorAsignadoId,
            @RequestParam(required = false) String doctorSuplente,
            @RequestParam(required = false, defaultValue = "false") boolean jornadaMedica,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra
    ) {
        Usuario usuario = usuarioActual(principal);
        Clinica clinica = usuario.getClinica();

        Cita cita = citaRepository.findById(id).orElseThrow();
        if (cita.getClinica() == null || !Objects.equals(cita.getClinica().getId(), clinica.getId())) {
            throw new RuntimeException("Cita no pertenece a la clínica.");
        }

        Paciente paciente;
        try {
            paciente = resolverPacienteConsulta(
                    clinica,
                    tipoPaciente,
                    pacienteId,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteNombre,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo
            );
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/citas/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        Doctor doctorAgenda = resolverDoctorActivoOrNull(doctorAsignadoId);
        String doctorAsignadoNorm = doctorAgenda != null
                ? normalizarDoctor(doctorAgenda.getNombre())
                : "";
        String doctorSuplenteNorm = normalizarDoctor(doctorSuplente);

        if (doctorAsignadoNorm.isBlank()) {
            ra.addFlashAttribute("error", "Debes ingresar el Dr. Asignado.");
            return "redirect:/citas/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        if (doctorAsignadoNorm.equalsIgnoreCase(doctorSuplenteNorm)) {
            doctorSuplenteNorm = "";
        }

        LocalDateTime fh = LocalDateTime.of(LocalDate.parse(fecha), LocalTime.parse(hora));
        int minutos = normalizarDuracionConsulta(duracionMinutos);

        if (tieneChoqueConsulta(clinica.getId(), fh, minutos, id)) {
            ra.addFlashAttribute("error", "Choque de horario: ya existe una cita/procedimiento en ese rango.");
            return "redirect:/citas/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        cita.setPaciente(paciente);
        cita.setFechaHora(fh);
        cita.setDuracionMinutos(minutos);
        cita.setDoctorAgenda(doctorAgenda);
        cita.setDoctorAsignado(doctorAsignadoNorm);
        cita.setDoctorSuplente(doctorSuplenteNorm);
        cita.setJornadaMedica(jornadaMedica);

        String tipo = nz(tipoConsulta).trim();
        String mot = nz(motivo).trim();
        cita.setMotivo((tipo.isBlank() ? "" : (tipo + " - ")) + mot);

        citaRepository.save(cita);

        ra.addFlashAttribute("success", "Consulta actualizada correctamente.");
        return "redirect:" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarConsulta(
            @PathVariable Long id,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra
    ) {
        Usuario usuario = usuarioActual(principal);
        if (!usuario.esAdmin()) {
            ra.addFlashAttribute("error", "No es posible esta accion sin Administrador.");
            return redirectTo(returnTo, "/citas/consultas");
        }
        Long clinicaId = usuario.getClinica().getId();

        Cita cita = citaRepository.findById(id).orElseThrow();
        if (cita.getClinica() == null || !Objects.equals(cita.getClinica().getId(), clinicaId)) {
            throw new RuntimeException("Cita no pertenece a la clínica.");
        }

        citaRepository.delete(cita);
        ra.addFlashAttribute("success", "Consulta eliminada.");

        return redirectTo(returnTo, "/citas/calendario?view=dia");
    }

    // =========================================================
    // Nuevo Procedimiento
    // =========================================================
    @GetMapping("/nuevo-procedimiento")
    public String nuevoProcedimiento(
            @RequestParam(required = false) String returnTo,
            @RequestParam(required = false) Long habitacionId,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));

        Long habitacionSeleccionadaId = habitacionId;
        GmHabitacion habitacionSeleccionada = null;

        if (habitacionSeleccionadaId != null) {
            try {
                habitacionSeleccionada = gmHabitacionService.getOrThrow(habitacionSeleccionadaId);
            } catch (Exception ignored) {
                habitacionSeleccionadaId = null;
            }
        }

        boolean asignarHabitacion = habitacionSeleccionadaId != null;

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);

        model.addAttribute("pacientes", pacientes);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));
        model.addAttribute("doctoresAgenda", doctorRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("cirujanoDoctorIdSel", null);

        model.addAttribute("tipoPacienteSel", "NUEVO");
        model.addAttribute("pacienteSelectedId", null);
        model.addAttribute("pacienteSelectedLabel", "");
        model.addAttribute("pacienteNombresSel", buildPacienteProcedimientoNombres(null, habitacionSeleccionada));
        model.addAttribute("pacienteApellidosSel", buildPacienteProcedimientoApellidos(null, habitacionSeleccionada));
        model.addAttribute("pacienteNombreSel", joinNombre(
                buildPacienteProcedimientoNombres(null, habitacionSeleccionada),
                buildPacienteProcedimientoApellidos(null, habitacionSeleccionada)
        ));
        model.addAttribute("pacienteEdadSel", buildPacienteProcedimientoEdad(null, habitacionSeleccionada));
        model.addAttribute("pacienteTelefonoSel", "");
        model.addAttribute("pacienteDpiSel", "");
        model.addAttribute("pacienteCorreoSel", "");

        model.addAttribute("habitaciones", buildHabitacionesProcedimientoOptions(habitacionSeleccionadaId));
        model.addAttribute("habitacionesDisponibles", gmHabitacionService.listarDisponibles());
        model.addAttribute("habitacionSeleccionadaId", habitacionSeleccionadaId);
        model.addAttribute("asignarHabitacion", asignarHabitacion);

        model.addAttribute("pacienteHabitacionMeta", buildPacienteHabitacionMeta(habitacionSeleccionada));
        model.addAttribute("diagnosticoProcedimiento", "");
        model.addAttribute("jornadaMedicaSel", false);

        return "citas/nuevo-procedimiento";
    }

    @PostMapping("/nuevo-procedimiento")
    public String guardarNuevoProcedimiento(
            @RequestParam(required = false) String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombres,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String asignarHabitacion,
            @RequestParam(required = false) Long habitacionId,
            @RequestParam String quirofano,
            @RequestParam String fecha,
            @RequestParam String hora,
            @RequestParam Double duracionHoras,
            @RequestParam String diagnostico,
            @RequestParam(required = false) Long cirujanoDoctorId,
            @RequestParam(required = false) String cirujano,
            @RequestParam(required = false) String primerAyudante,
            @RequestParam(required = false) String segundoAyudante,
            @RequestParam(required = false) String anestesiologo,
            @RequestParam(required = false) String enfermeria,
            @RequestParam(required = false, defaultValue = "false") boolean jornadaMedica,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra,
            Model model
    ) {
        Usuario usuario = usuarioActual(principal);
        Clinica clinica = usuario.getClinica();

        Paciente paciente;
        try {
            paciente = resolverPacienteConsulta(
                    clinica,
                    tipoPaciente,
                    pacienteId,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteNombre,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo
            );
        } catch (IllegalArgumentException ex) {
            Paciente duplicado = esErrorPacienteDuplicado(ex.getMessage())
                    ? buscarPacienteDuplicadoEnClinica(
                    clinica.getId(),
                    pacienteNombres,
                    pacienteApellidos,
                    parseIntegerOrNull(pacienteEdad),
                    pacienteDpi,
                    pacienteTelefono,
                    pacienteCorreo
            )
                    : null;

            return renderNuevoProcedimientoForm(
                    model,
                    principal,
                    returnTo,
                    duplicado != null ? "REGISTRADO" : tipoPaciente,
                    duplicado != null ? duplicado.getId() : pacienteId,
                    duplicado != null ? buildPacienteLabel(duplicado) : null,
                    duplicado != null ? safeTrim(duplicado.getNombres()) : pacienteNombres,
                    duplicado != null ? safeTrim(duplicado.getApellidos()) : pacienteApellidos,
                    duplicado != null ? buildPacienteEdadTexto(duplicado) : pacienteEdad,
                    duplicado != null ? safeTrim(duplicado.getTelefono()) : pacienteTelefono,
                    duplicado != null ? normalizarDpiPaciente(duplicado.getDpi()) : pacienteDpi,
                    duplicado != null ? safeTrim(duplicado.getEmail()) : pacienteCorreo,
                    asignarHabitacion,
                    habitacionId,
                    quirofano,
                    fecha,
                    hora,
                    duracionHoras,
                    diagnostico,
                    cirujanoDoctorId,
                    cirujano,
                    primerAyudante,
                    segundoAyudante,
                    anestesiologo,
                    enfermeria,
                    jornadaMedica,
                    ex.getMessage()
            );
        }

        boolean asignar = isAsignarHabitacionEnabled(asignarHabitacion);
        Long habitacionRelacionadaId = asignar ? habitacionId : null;

        String diagnosticoFinal = safeTrim(diagnostico);
        if (diagnosticoFinal == null) {
            return renderNuevoProcedimientoForm(
                    model,
                    principal,
                    returnTo,
                    tipoPaciente,
                    pacienteId,
                    null,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo,
                    asignarHabitacion,
                    habitacionId,
                    quirofano,
                    fecha,
                    hora,
                    duracionHoras,
                    diagnostico,
                    cirujanoDoctorId,
                    cirujano,
                    primerAyudante,
                    segundoAyudante,
                    anestesiologo,
                    enfermeria,
                    jornadaMedica,
                    "Debes ingresar el diagnóstico / procedimiento de la cirugía."
            );
        }

        if (asignar && habitacionRelacionadaId == null) {
            return renderNuevoProcedimientoForm(
                    model,
                    principal,
                    returnTo,
                    tipoPaciente,
                    pacienteId,
                    null,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo,
                    asignarHabitacion,
                    habitacionId,
                    quirofano,
                    fecha,
                    hora,
                    duracionHoras,
                    diagnostico,
                    cirujanoDoctorId,
                    cirujano,
                    primerAyudante,
                    segundoAyudante,
                    anestesiologo,
                    enfermeria,
                    jornadaMedica,
                    "Debes seleccionar una habitación cuando el switch está encendido."
            );
        }

        LocalDateTime fh = LocalDateTime.of(
                LocalDate.parse(fecha),
                LocalTime.parse(hora)
        );

        int minutos = (int) Math.round(duracionHoras * 60);

        if (tieneChoqueProcedimiento(clinica.getId(), fh, minutos, quirofano, habitacionRelacionadaId, null)) {
            return renderNuevoProcedimientoForm(
                    model,
                    principal,
                    returnTo,
                    tipoPaciente,
                    pacienteId,
                    null,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo,
                    asignarHabitacion,
                    habitacionId,
                    quirofano,
                    fecha,
                    hora,
                    duracionHoras,
                    diagnostico,
                    cirujanoDoctorId,
                    cirujano,
                    primerAyudante,
                    segundoAyudante,
                    anestesiologo,
                    enfermeria,
                    jornadaMedica,
                    "Choque de horario: ya existe un procedimiento en ese rango para el mismo quirófano o la misma habitación."
            );
        }

        GmHabitacion hab = null;
        if (habitacionRelacionadaId != null) {
            hab = gmHabitacionService.getOrThrow(habitacionRelacionadaId);
        }

        CalProcedimiento p = new CalProcedimiento();
        p.setClinica(clinica);
        p.setPaciente(paciente);
        p.setHabitacionId(habitacionRelacionadaId);
        p.setQuirofano(safeTrim(quirofano) == null ? "-" : safeTrim(quirofano));
        p.setFechaHora(fh);
        p.setDuracionMinutos(minutos);

        Doctor cirujanoDoctor = resolverDoctorActivoOrNull(cirujanoDoctorId);
        String cirujanoAgenda = cirujanoDoctor != null
                ? normalizarDoctor(cirujanoDoctor.getNombre())
                : safeTrim(cirujano);
        p.setCirujanoDoctor(cirujanoDoctor);
        p.setCirujano(cirujanoAgenda);
        p.setPrimerAyudante(safeTrim(primerAyudante));
        p.setSegundoAyudante(safeTrim(segundoAyudante));
        p.setAnestesiologo(safeTrim(anestesiologo));
        p.setEnfermeria(safeTrim(enfermeria));
        p.setJornadaMedica(jornadaMedica);

        p.setTituloCirugiaSnapshot(diagnosticoFinal);
        p.setPacienteNombreSnapshot(joinNombre(
                safeTrim(paciente.getNombres()),
                safeTrim(paciente.getApellidos())
        ));
        p.setPacienteEdadSnapshot(
                paciente.getEdadCalculada() != null ? paciente.getEdadCalculada() : paciente.getEdad()
        );
        p.setPacienteDpiSnapshot(normalizarDpiPaciente(paciente.getDpi()));

        completarSnapshotPacienteDesdeHabitacionSiHaceFalta(p, hab);

        procedimientoRepository.save(p);
        if (habitacionRelacionadaId != null && hab != null) {
            GmHabitacion habConCuenta = gmHabitacionService.asegurarCuentaActivaUuid(habitacionRelacionadaId);
            notaOperatoriaCuentaService.enlazarProcedimientoPorHabitacion(usuario.getClinica().getId(), habConCuenta, p);
        }
        if (!p.isJornadaMedica()) {
            agendaNotificacionService.notificarCirugia(p);
        }

        ra.addFlashAttribute("success", "Procedimiento agendado correctamente.");
        return "redirect:" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
    }

    // =========================================================
    // Editar Procedimiento
    // =========================================================
    @GetMapping("/procedimiento/{id}/editar")
    public String editarProcedimiento(
            @PathVariable Long id,
            @RequestParam(required = false) String returnTo,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId).orElseThrow();

        GmHabitacion habitacionSeleccionada = null;
        if (p.getHabitacionId() != null) {
            try {
                habitacionSeleccionada = gmHabitacionService.getOrThrow(p.getHabitacionId());
            } catch (Exception ignored) {
            }
        }

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        List<Doctor> doctoresAgenda = doctorRepository.findByActivoTrueOrderByNombreAsc();

        Integer pacienteEdad = buildPacienteProcedimientoEdad(p, habitacionSeleccionada);

        Paciente pacienteRegistrado = p.getPaciente();
        if (pacienteRegistrado == null && p.getPacienteDpiSnapshot() != null && !p.getPacienteDpiSnapshot().isBlank()) {
            pacienteRegistrado = buscarPacientePorDpiEnClinica(clinicaId, p.getPacienteDpiSnapshot());
        }

        String tipoPacienteSel = (pacienteRegistrado != null) ? "REGISTRADO" : "NUEVO";

        model.addAttribute("p", p);
        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));

        model.addAttribute("pacientes", pacientes);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));

        model.addAttribute("tipoPacienteSel", tipoPacienteSel);
        model.addAttribute("pacienteSelectedId", pacienteRegistrado != null ? pacienteRegistrado.getId() : null);
        model.addAttribute("pacienteSelectedLabel", pacienteRegistrado != null
                ? joinNombre(safeTrim(pacienteRegistrado.getNombres()), safeTrim(pacienteRegistrado.getApellidos()))
                : "");
        model.addAttribute("pacienteNombresSel", pacienteRegistrado != null
                ? safeTrim(pacienteRegistrado.getNombres())
                : buildPacienteProcedimientoNombres(p, habitacionSeleccionada));
        model.addAttribute("pacienteApellidosSel", pacienteRegistrado != null
                ? safeTrim(pacienteRegistrado.getApellidos())
                : buildPacienteProcedimientoApellidos(p, habitacionSeleccionada));
        model.addAttribute("pacienteNombreSel", joinNombre(
                pacienteRegistrado != null ? safeTrim(pacienteRegistrado.getNombres()) : buildPacienteProcedimientoNombres(p, habitacionSeleccionada),
                pacienteRegistrado != null ? safeTrim(pacienteRegistrado.getApellidos()) : buildPacienteProcedimientoApellidos(p, habitacionSeleccionada)
        ));
        model.addAttribute("pacienteEdadSel", pacienteEdad);
        model.addAttribute("pacienteTelefonoSel", pacienteRegistrado != null ? safeTrim(pacienteRegistrado.getTelefono()) : "");
        model.addAttribute("pacienteDpiSel", p.getPacienteDpiSnapshot());
        model.addAttribute("pacienteCorreoSel", pacienteRegistrado != null ? safeTrim(pacienteRegistrado.getEmail()) : "");

        model.addAttribute("habitaciones", buildHabitacionesProcedimientoOptions(p.getHabitacionId()));
        model.addAttribute("habitacionesDisponibles", gmHabitacionService.listarDisponibles());

        model.addAttribute("habitacionSeleccionadaId", p.getHabitacionId());
        model.addAttribute("asignarHabitacion", p.getHabitacionId() != null);

        model.addAttribute("pacienteHabitacionMeta", buildPacienteHabitacionMeta(habitacionSeleccionada));
        model.addAttribute("diagnosticoProcedimiento", nz(p.getTituloCirugiaSnapshot()));
        Long cirujanoDoctorIdSel = p.getCirujanoDoctor() != null ? p.getCirujanoDoctor().getId() : null;
        if (cirujanoDoctorIdSel == null) {
            cirujanoDoctorIdSel = resolverDoctorIdPorNombre(p.getCirujano(), doctoresAgenda);
        }
        model.addAttribute("doctoresAgenda", doctoresAgenda);
        model.addAttribute("cirujanoDoctorIdSel", cirujanoDoctorIdSel);
        model.addAttribute("jornadaMedicaSel", p.isJornadaMedica());

        return "citas/nuevo-procedimiento";
    }

    @PostMapping("/procedimiento/{id}/editar")
    public String actualizarProcedimiento(
            @PathVariable Long id,
            @RequestParam(required = false) String tipoPaciente,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) String pacienteNombres,
            @RequestParam(required = false) String pacienteApellidos,
            @RequestParam(required = false) String pacienteNombre,
            @RequestParam(required = false) String pacienteEdad,
            @RequestParam(required = false) String pacienteTelefono,
            @RequestParam(required = false) String pacienteDpi,
            @RequestParam(required = false) String pacienteCorreo,
            @RequestParam(required = false) String asignarHabitacion,
            @RequestParam(required = false) Long habitacionId,
            @RequestParam String quirofano,
            @RequestParam String fecha,
            @RequestParam String hora,
            @RequestParam Double duracionHoras,
            @RequestParam String diagnostico,
            @RequestParam(required = false) Long cirujanoDoctorId,
            @RequestParam(required = false) String cirujano,
            @RequestParam(required = false) String primerAyudante,
            @RequestParam(required = false) String segundoAyudante,
            @RequestParam(required = false) String anestesiologo,
            @RequestParam(required = false) String enfermeria,
            @RequestParam(required = false, defaultValue = "false") boolean jornadaMedica,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId).orElseThrow();

        Paciente paciente;
        try {
            paciente = resolverPacienteConsulta(
                    usuario.getClinica(),
                    tipoPaciente,
                    pacienteId,
                    pacienteNombres,
                    pacienteApellidos,
                    pacienteNombre,
                    pacienteEdad,
                    pacienteTelefono,
                    pacienteDpi,
                    pacienteCorreo
            );
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/citas/procedimiento/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        boolean asignar = isAsignarHabitacionEnabled(asignarHabitacion);
        Long habitacionRelacionadaId = asignar ? habitacionId : null;

        String diagnosticoFinal = safeTrim(diagnostico);
        if (diagnosticoFinal == null) {
            ra.addFlashAttribute("error", "Debes ingresar el diagnóstico / procedimiento de la cirugía.");
            return "redirect:/citas/procedimiento/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        if (asignar && habitacionRelacionadaId == null) {
            ra.addFlashAttribute("error", "Debes seleccionar una habitación cuando el switch está encendido.");
            return "redirect:/citas/procedimiento/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        GmHabitacion hab = null;
        if (habitacionRelacionadaId != null) {
            hab = gmHabitacionService.getOrThrow(habitacionRelacionadaId);
        }

        LocalDate d = LocalDate.parse(fecha, ISO_DATE);
        LocalTime t = LocalTime.parse(hora);
        LocalDateTime fh = LocalDateTime.of(d, t);

        int minutos = (int) Math.round(duracionHoras * 60);

        if (tieneChoqueProcedimiento(usuario.getClinica().getId(), fh, minutos, quirofano, habitacionRelacionadaId, id)) {
            ra.addFlashAttribute("error", "Choque de horario: ya existe un procedimiento en ese rango para el mismo quirófano o la misma habitación.");
            return "redirect:/citas/procedimiento/" + id + "/editar?returnTo=" + safeReturnTo(returnTo, "/citas/calendario?view=dia");
        }

        p.setPaciente(paciente);
        p.setHabitacionId(habitacionRelacionadaId);
        p.setQuirofano(safeTrim(quirofano) == null ? "-" : safeTrim(quirofano));
        p.setFechaHora(fh);
        p.setDuracionMinutos(minutos);

        Doctor cirujanoDoctor = resolverDoctorActivoOrNull(cirujanoDoctorId);
        String cirujanoAgenda = cirujanoDoctor != null
                ? normalizarDoctor(cirujanoDoctor.getNombre())
                : safeTrim(cirujano);
        p.setCirujanoDoctor(cirujanoDoctor);
        p.setCirujano(cirujanoAgenda);
        p.setPrimerAyudante(safeTrim(primerAyudante));
        p.setSegundoAyudante(safeTrim(segundoAyudante));
        p.setAnestesiologo(safeTrim(anestesiologo));
        p.setEnfermeria(safeTrim(enfermeria));
        p.setJornadaMedica(jornadaMedica);

        p.setTituloCirugiaSnapshot(diagnosticoFinal);
        p.setPacienteNombreSnapshot(joinNombre(
                safeTrim(paciente.getNombres()),
                safeTrim(paciente.getApellidos())
        ));
        p.setPacienteEdadSnapshot(
                paciente.getEdadCalculada() != null ? paciente.getEdadCalculada() : paciente.getEdad()
        );
        p.setPacienteDpiSnapshot(normalizarDpiPaciente(paciente.getDpi()));

        completarSnapshotPacienteDesdeHabitacionSiHaceFalta(p, hab);

        procedimientoRepository.save(p);
        if (habitacionRelacionadaId != null && hab != null) {
            GmHabitacion habConCuenta = gmHabitacionService.asegurarCuentaActivaUuid(habitacionRelacionadaId);
            notaOperatoriaCuentaService.enlazarProcedimientoPorHabitacion(usuario.getClinica().getId(), habConCuenta, p);
        }

        ra.addFlashAttribute("success", "Procedimiento actualizado.");
        return redirectTo(returnTo, "/citas/calendario?view=dia");
    }

    @PostMapping("/procedimiento/{id}/eliminar")
    public String eliminarProcedimiento(
            @PathVariable Long id,
            @RequestParam(required = false) String returnTo,
            Principal principal,
            RedirectAttributes ra
    ) {
        Usuario usuario = usuarioActual(principal);
        if (!usuario.esAdmin()) {
            ra.addFlashAttribute("error", "No es posible esta accion sin Administrador.");
            return redirectTo(returnTo, "/cirugias");
        }
        Long clinicaId = usuario.getClinica().getId();

        CalProcedimiento p = procedimientoRepository.findByIdAndClinica_Id(id, clinicaId).orElseThrow();

        // Primero eliminar entradas hijas para evitar violación de FK
        notaEntryRepository.deleteByProcedimiento_Id(p.getId());

        // Luego eliminar el procedimiento
        procedimientoRepository.delete(p);

        ra.addFlashAttribute("success", "Procedimiento eliminado.");
        return redirectTo(returnTo, "/citas/calendario?view=dia");
    }

    // =========================================================
    // Mappers
    // =========================================================
    private CalendarItem toItemConsulta(Cita c) {
        LocalDateTime fh = c.getFechaHora();
        String paciente = "-";
        if (c.getPaciente() != null) {
            String nombre = (nz(c.getPaciente().getNombres()) + " " + nz(c.getPaciente().getApellidos())).trim();

            Integer edad = null;
            try {
                edad = (c.getPaciente().getEdadCalculada() != null)
                        ? c.getPaciente().getEdadCalculada()
                        : c.getPaciente().getEdad();
            } catch (Exception ignored) {
            }

            paciente = (edad != null && edad > 0)
                    ? (nombre + " · " + edad + "a")
                    : nombre;
        }

        String motivo = (c.getMotivo() != null && !c.getMotivo().isBlank()) ? c.getMotivo() : "Consulta";
        Long pacienteId = c.getPaciente() != null ? c.getPaciente().getId() : null;

        Doctor doctorAgendaRef = c.getDoctorAgenda();

        String doctorAgenda = "";
        if (doctorAgendaRef != null) {
            doctorAgenda = normalizarDoctor(doctorAgendaRef.getNombre());
        }
        if (doctorAgenda.isBlank()) {
            doctorAgenda = nz(c.getDoctorAsignado()).trim();
        }
        if (doctorAgenda.isBlank() && c.getDoctor() != null) {
            doctorAgenda = nz(c.getDoctor().getNombreCompleto()).trim();
        }

        String colorClass = computeColorClass("consulta", fh);
        String doctorBadgeStyle = buildDoctorBadgeStyle(doctorAgendaRef);
        String doctorEspecialidad = doctorAgendaRef != null ? safeTrim(doctorAgendaRef.getEspecialidadLabel()) : null;

        Integer durMin = (c.getDuracionMinutos() != null && c.getDuracionMinutos() > 0)
                ? c.getDuracionMinutos()
                : 60;

        return new CalendarItem(
                c.getId(),
                "consulta",
                fh,
                paciente,
                motivo,
                "-",
                "-",
                null,
                null,
                null,
                null,
                null,
                doctorAgenda,
                doctorEspecialidad,
                doctorBadgeStyle,
                pacienteId,
                null,
                colorClass,
                0,
                50,
                durMin,
                0,
                1,
                0,
                100,
                false
        );
    }

    private CalendarItem toItemProcedimiento(CalProcedimiento p) {
        LocalDateTime fh = p.getFechaHora();

        String paciente = "(Sin paciente asignado)";
        if (p.getPacienteNombreSnapshot() != null && !p.getPacienteNombreSnapshot().isBlank()) {
            String nombre = p.getPacienteNombreSnapshot().trim();
            Integer edad = p.getPacienteEdadSnapshot();
            paciente = (edad != null && edad > 0) ? (nombre + " · " + edad + "a") : nombre;
        }

        String diagnostico = "Procedimiento";
        if (p.getTituloCirugiaSnapshot() != null && !p.getTituloCirugiaSnapshot().isBlank()) {
            diagnostico = p.getTituloCirugiaSnapshot().trim();
        }

        String habitacion = "#" + p.getHabitacionId();
        String quirofano = nz(p.getQuirofano());
        Doctor cirujanoDoctorRef = p.getCirujanoDoctor();
        String cirujanoAgenda = safeTrim(p.getCirujano());
        if (cirujanoDoctorRef != null) {
            cirujanoAgenda = normalizarDoctor(cirujanoDoctorRef.getNombre());
        }

        try {
            GmHabitacion h = gmHabitacionService.getOrThrow(p.getHabitacionId());

            if (h.getNombre() != null && !h.getNombre().isBlank()) {
                habitacion = h.getNombre().trim();
            }

            // Solo fallback de paciente, nunca del diagnóstico/título
            if ((p.getPacienteNombreSnapshot() == null || p.getPacienteNombreSnapshot().isBlank())
                    && h.getPacienteNombre() != null && !h.getPacienteNombre().isBlank()) {
                String nombre = h.getPacienteNombre().trim();

                Integer edad = null;
                try {
                    Object v = invokeGetter(h, "getPacienteEdad");
                    if (v instanceof Integer) edad = (Integer) v;
                    else if (v != null) edad = Integer.parseInt(String.valueOf(v));
                } catch (Exception ignored) {
                }

                paciente = (edad != null && edad > 0)
                        ? (nombre + " · " + edad + "a")
                        : nombre;
            }
        } catch (Exception ignored) {
        }

        String colorClass = computeColorClass("procedimiento", fh);
        String doctorBadgeStyle = buildDoctorBadgeStyle(cirujanoDoctorRef);
        String doctorEspecialidad = cirujanoDoctorRef != null ? safeTrim(cirujanoDoctorRef.getEspecialidadLabel()) : null;

        Integer durMin = (p.getDuracionMinutos() != null && p.getDuracionMinutos() > 0)
                ? p.getDuracionMinutos()
                : 90;

        return new CalendarItem(
                p.getId(),
                "procedimiento",
                fh,
                paciente,
                diagnostico,
                habitacion,
                quirofano,
                cirujanoAgenda,
                safeTrim(p.getPrimerAyudante()),
                safeTrim(p.getSegundoAyudante()),
                safeTrim(p.getAnestesiologo()),
                safeTrim(p.getEnfermeria()),
                cirujanoAgenda,
                doctorEspecialidad,
                doctorBadgeStyle,
                p.getPaciente() != null ? p.getPaciente().getId() : null,
                p.getHabitacionId(),
                colorClass,
                0,
                50,
                durMin,
                0,
                1,
                0,
                100,
                false
        );
    }

    // =========================================================
    // PRO: Snapshots históricos desde habitación
    // - Si la habitación NO tiene paciente (vacía), NO pisamos snapshot existente.
    // =========================================================
    private void completarSnapshotPacienteDesdeHabitacionSiHaceFalta(CalProcedimiento p, GmHabitacion hab) {
        if (p == null || hab == null) return;

        String nombreActual = safeTrim(p.getPacienteNombreSnapshot());
        Integer edadActual = p.getPacienteEdadSnapshot();
        String dpiActual = safeTrim(p.getPacienteDpiSnapshot());

        String habNombre = safeTrim(hab.getPacienteNombre());
        Integer habEdad = tryGetInteger(hab, "getPacienteEdad");
        String habDpi = tryGetString(hab, "getPacienteDpi");

        if (nombreActual == null && habNombre != null) {
            p.setPacienteNombreSnapshot(habNombre);
        }

        if ((edadActual == null || edadActual <= 0) && habEdad != null && habEdad > 0) {
            p.setPacienteEdadSnapshot(habEdad);
        }

        if (dpiActual == null && habDpi != null) {
            p.setPacienteDpiSnapshot(habDpi);
        }
    }

    private List<HabitacionProcedimientoOption> buildHabitacionesProcedimientoOptions(Long selectedHabitacionId) {
        List<HabitacionProcedimientoOption> out = new ArrayList<>();

        for (GmHabitacion h : gmHabitacionService.listar()) {
            if (h == null || h.getId() == null) {
                continue;
            }

            String nombre = safeTrim(h.getNombre());
            if (nombre == null) {
                nombre = "Habitación";
            }

            String pacienteNombre = safeTrim(h.getPacienteNombre());
            String estadoTexto = (h.getEstado() != null) ? h.getEstado().name() : "";
            boolean disponible = "DISPONIBLE".equalsIgnoreCase(estadoTexto);

            String label;
            if (disponible) {
                label = nombre + " — 🟥 Sin Paciente";
            } else if (pacienteNombre != null) {
                label = nombre + " — 🟩 Ocupada por: " + pacienteNombre;
            } else if (!estadoTexto.isBlank()) {
                label = nombre + " — " + capitalizeWords(estadoTexto.replace('_', ' '));
            } else {
                label = nombre;
            }

            out.add(new HabitacionProcedimientoOption(
                    h.getId(),
                    nombre,
                    label,
                    estadoTexto,
                    pacienteNombre,
                    disponible
            ));
        }

        out.sort(Comparator
                .comparingInt((HabitacionProcedimientoOption x) -> extractHabitacionOrder(x.getNombre(), x.getId()))
                .thenComparing(x -> x.getNombre(), String.CASE_INSENSITIVE_ORDER));

        return out;
    }

    private String buildPacienteHabitacionMeta(GmHabitacion habitacion) {
        if (habitacion == null) {
            return "Selecciona una habitación para ver a quién pertenece.";
        }

        String estadoTexto = (habitacion.getEstado() != null) ? habitacion.getEstado().name() : "";
        String pacienteNombre = safeTrim(habitacion.getPacienteNombre());

        if ("DISPONIBLE".equalsIgnoreCase(estadoTexto)) {
            return "Esta habitación está disponible en este momento.";
        }

        if (pacienteNombre != null) {
            return "Paciente actualmente asignado a esta habitación.";
        }

        if (!estadoTexto.isBlank()) {
            return "Estado actual de la habitación: " + capitalizeWords(estadoTexto.replace('_', ' ')) + ".";
        }

        return "No hay información adicional de la habitación seleccionada.";
    }

    private String capitalizeWords(String value) {
        String s = safeTrim(value);
        if (s == null) {
            return "";
        }

        String[] parts = s.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder out = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0)))
                    .append(part.substring(1));
        }

        return out.toString();
    }

    private int extractHabitacionOrder(String nombre, Long id) {
        String base = safeTrim(nombre);
        if (base != null) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(base);
            if (matcher.find()) {
                try {
                    return Integer.parseInt(matcher.group(1));
                } catch (Exception ignored) {
                }
            }
        }
        return id != null ? id.intValue() : Integer.MAX_VALUE;
    }

    private Integer tryGetInteger(Object target, String method) {
        try {
            Object v = invokeGetter(target, method);
            if (v == null) return null;
            if (v instanceof Integer) return (Integer) v;
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
            return null;
        }
    }

    private String tryGetString(Object target, String method) {
        try {
            Object v = invokeGetter(target, method);
            if (v == null) return null;
            String s = String.valueOf(v).trim();
            return s.isBlank() ? null : s;
        } catch (Exception ignored) {
            return null;
        }
    }

    // =========================================================
    // Layout: Día (posiciones + choques en columnas)
    // =========================================================
    private List<CalendarItem> layoutDay(List<CalendarItem> rawItems, int startHour, int endHour, int pxPerMin) {
        List<CalendarItem> items = new ArrayList<>(rawItems);
        items.sort(Comparator.comparing(CalendarItem::getFechaHora));

        List<LocalDateTime> lanesEnd = new ArrayList<>();

        List<CalendarItem> assigned = new ArrayList<>();
        for (CalendarItem it : items) {
            LocalDateTime start = it.getFechaHora();
            LocalDateTime end = start.plusMinutes(Math.max(1, it.getDuracionMinutos()));

            int lane = -1;
            for (int i = 0; i < lanesEnd.size(); i++) {
                LocalDateTime laneEnd = lanesEnd.get(i);
                if (laneEnd == null || !start.isBefore(laneEnd)) {
                    lane = i;
                    break;
                }
            }
            if (lane == -1) {
                lane = lanesEnd.size();
                lanesEnd.add(end);
            } else {
                lanesEnd.set(lane, end);
            }

            assigned.add(it.withLane(lane));
        }

        int laneCount = Math.max(1, lanesEnd.size());

        List<CalendarItem> out = new ArrayList<>();
        int slotWidth = (int) Math.floor(100.0 / laneCount);

        for (CalendarItem it : assigned) {
            CalendarItem pos = it.withPositionForDay(startHour, pxPerMin);

            int widthPct = slotWidth;
            int leftPct = it.getLaneIndex() * slotWidth;

            if (it.getLaneIndex() == laneCount - 1) {
                widthPct = 100 - (slotWidth * (laneCount - 1));
            }

            boolean conflict = laneCount > 1;

            out.add(pos.withLaneMeta(laneCount, leftPct, widthPct, conflict));
        }

        return out;
    }

    private List<String> buildTimeSlots30m(int startHour, int endHour) {
        int safeStart = Math.max(0, Math.min(23, startHour));
        int safeEnd = Math.max(safeStart + 1, Math.min(24, endHour));

        int slots = (safeEnd - safeStart) * 2;
        List<String> out = new ArrayList<>(slots);

        LocalTime t = LocalTime.of(safeStart, 0);
        for (int i = 0; i < slots; i++) {
            out.add(t.format(HHMM));
            t = t.plusMinutes(30);
        }
        return out;
    }

    private List<String> buildHourLabels(int startHour, int endHour) {
        int safeStart = Math.max(0, Math.min(23, startHour));
        int safeEnd = Math.max(safeStart + 1, Math.min(24, endHour));

        List<String> hours = new ArrayList<>(safeEnd - safeStart);
        for (int h = safeStart; h < safeEnd; h++) {
            hours.add(String.format("%02d:00", h));
        }
        return hours;
    }

    // =========================================================
    // Choques de horario (consulta/procedimiento)
    // =========================================================
    private boolean tieneChoqueConsulta(Long clinicaId, LocalDateTime start, int durMin, Long excludeCitaId) {
        LocalDateTime end = start.plusMinutes(Math.max(1, durMin));
        Range day = new Range(start.toLocalDate().atStartOfDay(), start.toLocalDate().atTime(LocalTime.MAX));

        List<Cita> citas = citaRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, day.start, day.endInclusive
        );
        for (Cita c : citas) {
            if (excludeCitaId != null && c.getId() != null && c.getId().equals(excludeCitaId)) continue;

            LocalDateTime s2 = c.getFechaHora();
            int d2 = (c.getDuracionMinutos() != null && c.getDuracionMinutos() > 0) ? c.getDuracionMinutos() : 60;
            LocalDateTime e2 = s2.plusMinutes(d2);

            if (overlap(start, end, s2, e2)) return true;
        }

        List<CalProcedimiento> procs = procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, day.start, day.endInclusive
        );
        for (CalProcedimiento p : procs) {
            LocalDateTime s2 = p.getFechaHora();
            int d2 = (p.getDuracionMinutos() != null && p.getDuracionMinutos() > 0) ? p.getDuracionMinutos() : 90;
            LocalDateTime e2 = s2.plusMinutes(d2);

            if (overlap(start, end, s2, e2)) return true;
        }

        return false;
    }

    private boolean tieneChoqueProcedimiento(
            Long clinicaId,
            LocalDateTime start,
            int durMin,
            String quirofano,
            Long habitacionId,
            Long excludeProcId
    ) {
        LocalDateTime end = start.plusMinutes(Math.max(1, durMin));
        Range day = new Range(start.toLocalDate().atStartOfDay(), start.toLocalDate().atTime(LocalTime.MAX));

        String q = safeTrim(quirofano);

        List<CalProcedimiento> procs = procedimientoRepository.findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
                clinicaId, day.start, day.endInclusive
        );

        for (CalProcedimiento p : procs) {
            if (excludeProcId != null && p.getId() != null && p.getId().equals(excludeProcId)) continue;

            LocalDateTime s2 = p.getFechaHora();
            int d2 = (p.getDuracionMinutos() != null && p.getDuracionMinutos() > 0) ? p.getDuracionMinutos() : 90;
            LocalDateTime e2 = s2.plusMinutes(d2);

            if (!overlap(start, end, s2, e2)) continue;

            if (sameQuirofano(q, p.getQuirofano())) return true;

            if (habitacionId != null && p.getHabitacionId() != null && habitacionId.equals(p.getHabitacionId()))
                return true;
        }

        return false;
    }

    private boolean sameQuirofano(String a, String b) {
        String x = safeTrim(a);
        String y = safeTrim(b);
        if (x.isBlank() || y.isBlank()) return false;
        return x.equalsIgnoreCase(y);
    }

    private boolean overlap(LocalDateTime aStart, LocalDateTime aEnd, LocalDateTime bStart, LocalDateTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    // =========================================================
    // Colores por proximidad (procedimiento vs consulta)
    // =========================================================
    private static String computeColorClass(String tipo, LocalDateTime fh) {
        Duration d = Duration.between(LocalDateTime.now(), fh);
        long minutes = d.toMinutes();

        if (minutes <= 0) return tipo.equals("consulta") ? "ev-consulta-red" : "ev-proc-red";

        long hours = minutes / 60;

        if (hours <= 3) return tipo.equals("consulta") ? "ev-consulta-red" : "ev-proc-red";

        if (hours >= 12 && hours <= 23) return tipo.equals("consulta") ? "ev-consulta-yellow" : "ev-proc-yellow";

        if (hours >= 24) return tipo.equals("consulta") ? "ev-consulta-green" : "ev-proc-green";

        return tipo.equals("consulta") ? "ev-consulta-yellow" : "ev-proc-yellow";
    }

    private String buildDoctorBadgeStyle(Doctor doctor) {
        if (doctor == null || doctor.getColorAgenda() == null) {
            return null;
        }
        String bg = resolveDoctorColorHex(doctor.getColorAgenda());
        return "background:" + bg + ";color:#ffffff;border-color:" + bg + ";";
    }

    private String resolveDoctorColorHex(Doctor.ColorAgenda colorAgenda) {
        if (colorAgenda == null) {
            return "#1f3a5f";
        }
        return switch (colorAgenda) {
            case AZUL_OSCURO -> "#1f3a5f";
            case VERDE_OSCURO -> "#1f5b45";
            case MORADO_OSCURO -> "#4a2f5f";
            case VINO -> "#6b2338";
            case NARANJA_QUEMADO -> "#8a4b1f";
            case TEAL_OSCURO -> "#0f5c5c";
            case GRIS_GRAFITO -> "#374151";
        };
    }

    // =========================================================
    // Helpers
    // =========================================================
    private boolean isAsignarHabitacionEnabled(String value) {
        if (value == null) return false;
        String s = value.trim().toLowerCase(Locale.ROOT);
        return "true".equals(s) || "on".equals(s) || "1".equals(s);
    }

    private String buildPacienteProcedimientoNombres(CalProcedimiento procedimiento, GmHabitacion habitacion) {
        String[] parts = splitPacienteNombreSnapshot(buildPacienteProcedimientoNombreCompleto(procedimiento, habitacion));
        return parts[0] == null ? "" : parts[0];
    }

    private String buildPacienteProcedimientoApellidos(CalProcedimiento procedimiento, GmHabitacion habitacion) {
        String[] parts = splitPacienteNombreSnapshot(buildPacienteProcedimientoNombreCompleto(procedimiento, habitacion));
        return parts[1] == null ? "" : parts[1];
    }

    private String buildPacienteProcedimientoNombreCompleto(CalProcedimiento procedimiento, GmHabitacion habitacion) {
        if (procedimiento != null) {
            String nombre = safeTrim(procedimiento.getPacienteNombreSnapshot());
            if (nombre != null) {
                return nombre;
            }
        }

        if (habitacion != null) {
            String nombreHabitacion = safeTrim(habitacion.getPacienteNombre());
            if (nombreHabitacion != null) {
                return nombreHabitacion;
            }
        }

        return "";
    }

    private String[] splitPacienteNombreSnapshot(String fullName) {
        String name = safeTrim(fullName);
        if (name == null) {
            return new String[]{null, null};
        }
        String[] parts = name.split("\\s+");
        if (parts.length == 1) {
            return new String[]{parts[0], null};
        }
        int cut = Math.max(1, parts.length / 2);
        String nombres = String.join(" ", Arrays.copyOfRange(parts, 0, cut)).trim();
        String apellidos = String.join(" ", Arrays.copyOfRange(parts, cut, parts.length)).trim();
        return new String[]{safeTrim(nombres), safeTrim(apellidos)};
    }

    private Integer buildPacienteProcedimientoEdad(CalProcedimiento procedimiento, GmHabitacion habitacion) {
        if (procedimiento != null && procedimiento.getPacienteEdadSnapshot() != null && procedimiento.getPacienteEdadSnapshot() > 0) {
            return procedimiento.getPacienteEdadSnapshot();
        }

        if (habitacion != null) {
            Integer edad = tryGetInteger(habitacion, "getPacienteEdad");
            if (edad != null && edad > 0) {
                return edad;
            }
        }

        return null;
    }

    private String buildPacientesJson(List<Paciente> pacientes) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Paciente p : pacientes) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.getId());
            row.put("nombres", safeTrim(p.getNombres()));
            row.put("apellidos", safeTrim(p.getApellidos()));
            row.put("nombre", (nz(p.getNombres()) + " " + nz(p.getApellidos())).trim());
            row.put("edad", (p.getEdadCalculada() != null ? p.getEdadCalculada() : p.getEdad()));
            row.put("dpi", safeTrim(p.getDpi()));
            row.put("telefono", safeTrim(p.getTelefono()));
            row.put("correo", safeTrim(p.getEmail()));
            out.add(row);
        }
        try {
            return new ObjectMapper().writeValueAsString(out);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private String renderNuevaConsultaForm(
            Model model,
            Principal principal,
            String returnTo,
            String tipoPaciente,
            Long pacienteSelectedId,
            String pacienteSelectedLabel,
            String pacienteNombres,
            String pacienteApellidos,
            String pacienteEdad,
            String pacienteTelefono,
            String pacienteDpi,
            String pacienteCorreo,
            String fecha,
            String hora,
            Integer duracionMinutos,
            String tipoConsulta,
            Long doctorAsignadoId,
            String doctorAsignado,
            String doctorSuplente,
            boolean jornadaMedica,
            String motivo,
            String error
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        model.addAttribute("pacientes", pacientes);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));
        model.addAttribute("doctoresAgenda", doctorRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));

        Paciente seleccionado = (pacienteSelectedId != null)
                ? pacienteRepository.findByIdAndClinica_Id(pacienteSelectedId, clinicaId).orElse(null)
                : null;

        String label = safeTrim(pacienteSelectedLabel);
        if (label == null && seleccionado != null) {
            label = buildPacienteLabel(seleccionado);
        }

        model.addAttribute("tipoPacienteSel", safeTrim(tipoPaciente) != null ? safeTrim(tipoPaciente).toUpperCase(Locale.ROOT) : "NUEVO");
        model.addAttribute("pacienteSelectedId", seleccionado != null ? seleccionado.getId() : pacienteSelectedId);
        model.addAttribute("pacienteSelectedLabel", nz(label));

        model.addAttribute("pacienteNombresSel", nz(pacienteNombres));
        model.addAttribute("pacienteApellidosSel", nz(pacienteApellidos));
        model.addAttribute("pacienteNombreSel", joinNombre(nz(pacienteNombres), nz(pacienteApellidos)));
        model.addAttribute("pacienteEdadSel", parseIntegerOrNull(pacienteEdad));
        model.addAttribute("pacienteTelefonoSel", nz(pacienteTelefono));
        model.addAttribute("pacienteDpiSel", nz(pacienteDpi));
        model.addAttribute("pacienteCorreoSel", nz(pacienteCorreo));

        model.addAttribute("fechaSel", nz(fecha));
        model.addAttribute("horaSel", nz(hora));
        model.addAttribute("duracionMinutosSel", duracionMinutos);
        model.addAttribute("tipoConsultaSel", nz(tipoConsulta));
        model.addAttribute("doctorAsignadoIdSel", doctorAsignadoId);
        model.addAttribute("doctorAsignadoSel", nz(doctorAsignado));
        model.addAttribute("doctorSuplenteSel", nz(doctorSuplente));
        model.addAttribute("jornadaMedicaSel", jornadaMedica);
        model.addAttribute("motivoSel", nz(motivo));

        model.addAttribute("error", error);
        return "citas/nueva-consulta";
    }

    private String renderNuevoProcedimientoForm(
            Model model,
            Principal principal,
            String returnTo,
            String tipoPaciente,
            Long pacienteSelectedId,
            String pacienteSelectedLabel,
            String pacienteNombres,
            String pacienteApellidos,
            String pacienteEdad,
            String pacienteTelefono,
            String pacienteDpi,
            String pacienteCorreo,
            String asignarHabitacion,
            Long habitacionId,
            String quirofano,
            String fecha,
            String hora,
            Double duracionHoras,
            String diagnostico,
            Long cirujanoDoctorId,
            String cirujano,
            String primerAyudante,
            String segundoAyudante,
            String anestesiologo,
            String enfermeria,
            boolean jornadaMedica,
            String error
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        model.addAttribute("pacientes", pacientes);
        model.addAttribute("pacientesJson", buildPacientesJson(pacientes));
        List<Doctor> doctoresAgenda = doctorRepository.findByActivoTrueOrderByNombreAsc();
        model.addAttribute("doctoresAgenda", doctoresAgenda);
        model.addAttribute("returnTo", safeReturnTo(returnTo, "/citas/calendario?view=dia"));

        Paciente seleccionado = (pacienteSelectedId != null)
                ? pacienteRepository.findByIdAndClinica_Id(pacienteSelectedId, clinicaId).orElse(null)
                : null;

        String label = safeTrim(pacienteSelectedLabel);
        if (label == null && seleccionado != null) {
            label = buildPacienteLabel(seleccionado);
        }

        GmHabitacion habitacionSeleccionada = null;
        if (habitacionId != null) {
            try {
                habitacionSeleccionada = gmHabitacionService.getOrThrow(habitacionId);
            } catch (Exception ignored) {
            }
        }

        model.addAttribute("p", null);
        model.addAttribute("tipoPacienteSel", safeTrim(tipoPaciente) != null ? safeTrim(tipoPaciente).toUpperCase(Locale.ROOT) : "NUEVO");
        model.addAttribute("pacienteSelectedId", seleccionado != null ? seleccionado.getId() : pacienteSelectedId);
        model.addAttribute("pacienteSelectedLabel", nz(label));

        model.addAttribute("pacienteNombresSel", nz(pacienteNombres));
        model.addAttribute("pacienteApellidosSel", nz(pacienteApellidos));
        model.addAttribute("pacienteNombreSel", joinNombre(nz(pacienteNombres), nz(pacienteApellidos)));
        model.addAttribute("pacienteEdadSel", parseIntegerOrNull(pacienteEdad));
        model.addAttribute("pacienteTelefonoSel", nz(pacienteTelefono));
        model.addAttribute("pacienteDpiSel", nz(pacienteDpi));
        model.addAttribute("pacienteCorreoSel", nz(pacienteCorreo));

        boolean asignar = isAsignarHabitacionEnabled(asignarHabitacion);

        model.addAttribute("habitaciones", buildHabitacionesProcedimientoOptions(habitacionId));
        model.addAttribute("habitacionesDisponibles", gmHabitacionService.listarDisponibles());
        model.addAttribute("habitacionSeleccionadaId", habitacionId);
        model.addAttribute("asignarHabitacion", asignar);
        model.addAttribute("pacienteHabitacionMeta", buildPacienteHabitacionMeta(habitacionSeleccionada));

        model.addAttribute("diagnosticoProcedimiento", nz(diagnostico));
        model.addAttribute("duracionHoras", duracionHoras != null ? duracionHoras : 2D);

        model.addAttribute("error", error);

        model.addAttribute("quirofanoSel", nz(quirofano));
        model.addAttribute("fechaSel", nz(fecha));
        model.addAttribute("horaSel", nz(hora));
        model.addAttribute("cirujanoDoctorIdSel", cirujanoDoctorId);
        model.addAttribute("cirujanoSel", nz(cirujano));
        model.addAttribute("primerAyudanteSel", nz(primerAyudante));
        model.addAttribute("segundoAyudanteSel", nz(segundoAyudante));
        model.addAttribute("anestesiologoSel", nz(anestesiologo));
        model.addAttribute("enfermeriaSel", nz(enfermeria));
        model.addAttribute("jornadaMedicaSel", jornadaMedica);

        return "citas/nuevo-procedimiento";
    }

    private boolean esErrorPacienteDuplicado(String error) {
        String txt = nz(error).toLowerCase(Locale.ROOT);
        return txt.contains("paciente registrado")
                || txt.contains("evitar duplicados")
                || txt.contains("ya existe un paciente");
    }

    private String buildPacienteLabel(Paciente paciente) {
        if (paciente == null) {
            return "";
        }
        return joinNombre(
                safeTrim(paciente.getNombres()),
                safeTrim(paciente.getApellidos())
        );
    }

    private String buildPacienteEdadTexto(Paciente paciente) {
        if (paciente == null) {
            return "";
        }
        Integer edad = paciente.getEdadCalculada() != null ? paciente.getEdadCalculada() : paciente.getEdad();
        return edad != null ? String.valueOf(edad) : "";
    }

    private Paciente resolverPacienteConsulta(
            Clinica clinica,
            String tipoPaciente,
            Long pacienteId,
            String pacienteNombres,
            String pacienteApellidos,
            String pacienteNombre,
            String pacienteEdad,
            String pacienteTelefono,
            String pacienteDpi,
            String pacienteCorreo
    ) {
        String modo = safeTrim(tipoPaciente);
        if (modo == null) {
            modo = "REGISTRADO";
        } else {
            modo = modo.toUpperCase(Locale.ROOT);
        }

        if ("REGISTRADO".equals(modo)) {
            Paciente existente = (pacienteId == null)
                    ? null
                    : pacienteRepository.findByIdAndClinica_Id(pacienteId, clinica.getId()).orElse(null);

            if (existente == null) {
                throw new IllegalArgumentException("Selecciona un paciente registrado.");
            }

            return existente;
        }

        String nombres = safeTrim(pacienteNombres);
        String apellidos = safeTrim(pacienteApellidos);

        // Compatibilidad temporal con payload legado que solo enviaba pacienteNombre.
        if (nombres == null && apellidos == null) {
            String legacyNombreCompleto = safeTrim(pacienteNombre);
            if (legacyNombreCompleto != null) {
                log.warn("Payload legado detectado en /citas: pacienteNombre sin campos separados.");
                String[] legacy = partirNombreCompletoLegacy(legacyNombreCompleto);
                nombres = legacy[0];
                apellidos = legacy[1];
            }
        }

        if (nombres == null || apellidos == null) {
            throw new IllegalArgumentException("Debes ingresar nombres y apellidos del paciente.");
        }

        Integer edad = parseIntegerOrNull(pacienteEdad);
        if (edad == null || edad < 0) {
            throw new IllegalArgumentException("Debes ingresar la edad del paciente.");
        }

        String dpi = normalizarDpiPaciente(pacienteDpi);
        String telefono = safeTrim(pacienteTelefono);
        String correo = safeTrim(pacienteCorreo);

        Paciente duplicado = buscarPacienteDuplicadoEnClinica(
                clinica.getId(),
                nombres,
                apellidos,
                edad,
                dpi,
                telefono,
                correo
        );

        if (duplicado != null) {
            throw new IllegalArgumentException(buildMensajeDuplicadoPaciente(duplicado));
        }

        Paciente nuevo = new Paciente();
        nuevo.setClinica(clinica);
        nuevo.setNombres(nombres);
        nuevo.setApellidos(apellidos);
        nuevo.setEdad(edad);
        nuevo.setTelefono(telefono);
        nuevo.setDpi(dpi);
        nuevo.setEmail(correo);

        return pacienteRepository.save(nuevo);
    }

    private Paciente buscarPacientePorDpiEnClinica(Long clinicaId, String dpiNormalizado) {
        if (dpiNormalizado == null) return null;

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        for (Paciente p : pacientes) {
            String actual = normalizarDpiPaciente(p.getDpi());
            if (actual != null && actual.equals(dpiNormalizado)) {
                return p;
            }
        }
        return null;
    }

    private Paciente buscarPacienteDuplicadoEnClinica(
            Long clinicaId,
            String nombres,
            String apellidos,
            Integer edad,
            String dpi,
            String telefono,
            String correo
    ) {
        String dpiNorm = normalizarDpiPaciente(dpi);
        if (dpiNorm != null) {
            Paciente porDpi = buscarPacientePorDpiEnClinica(clinicaId, dpiNorm);
            if (porDpi != null) {
                return porDpi;
            }
        }

        String nombreNorm = normalizarTextoComparacion(joinNombre(nombres, apellidos));
        String telefonoNorm = normalizarTelefonoPaciente(telefono);
        String correoNorm = normalizarTextoComparacion(correo);

        if (nombreNorm == null) {
            return null;
        }

        List<Paciente> pacientes = pacienteRepository.findByClinica_IdOrderByNombresAsc(clinicaId);
        for (Paciente p : pacientes) {
            if (p == null) continue;

            String nombreActual = normalizarTextoComparacion(joinNombre(
                    safeTrim(p.getNombres()),
                    safeTrim(p.getApellidos())
            ));

            if (nombreActual == null || !nombreActual.equals(nombreNorm)) {
                continue;
            }

            if (edad != null && edad >= 0) {
                Integer edadActual = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
                if (edadActual != null && edadActual.equals(edad)) {
                    return p;
                }
            }

            String telefonoActual = normalizarTelefonoPaciente(p.getTelefono());
            if (telefonoNorm != null && telefonoActual != null && telefonoNorm.equals(telefonoActual)) {
                return p;
            }

            String correoActual = normalizarTextoComparacion(p.getEmail());
            if (correoNorm != null && correoActual != null && correoNorm.equals(correoActual)) {
                return p;
            }
        }

        return null;
    }

    private String buildMensajeDuplicadoPaciente(Paciente existente) {
        String nombre = joinNombre(
                safeTrim(existente.getNombres()),
                safeTrim(existente.getApellidos())
        );

        String dpi = normalizarDpiPaciente(existente.getDpi());

        if (dpi != null) {
            return "Ya existe un paciente registrado con este DPI (" + dpi + "). Cambia a “Paciente registrado” y selecciónalo.";
        }

        return "Ya existe un paciente muy similar en módulo Pacientes"
                + (nombre != null && !nombre.isBlank() ? ": " + nombre : "")
                + ". Cambia a “Paciente registrado” y selecciónalo para evitar duplicados.";
    }

    private String normalizarTextoComparacion(String valor) {
        String limpio = safeTrim(valor);
        if (limpio == null) {
            return null;
        }

        String normalizado = java.text.Normalizer.normalize(limpio, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();

        return normalizado.isBlank() ? null : normalizado;
    }

    private String normalizarTelefonoPaciente(String telefono) {
        String limpio = safeTrim(telefono);
        if (limpio == null) {
            return null;
        }

        String soloDigitos = limpio.replaceAll("\\D+", "");
        return soloDigitos.isBlank() ? null : soloDigitos;
    }

    private String joinNombre(String nombres, String apellidos) {
        String n = safeTrim(nombres);
        String a = safeTrim(apellidos);

        if (n == null && a == null) return "";
        if (n == null) return a;
        if (a == null) return n;

        return (n + " " + a).trim();
    }

    private String normalizarDpiPaciente(String dpi) {
        String s = safeTrim(dpi);
        if (s == null) return null;

        s = s.replaceAll("\\s+", "");
        if (s.isBlank()) return null;

        return s;
    }

    private String[] partirNombreCompletoLegacy(String nombreCompleto) {
        String limpio = safeTrim(nombreCompleto);
        if (limpio == null) {
            return new String[]{null, null};
        }

        String[] partes = limpio.split("\\s+");
        if (partes.length == 1) {
            return new String[]{partes[0], null};
        }

        int corte = Math.max(1, partes.length / 2);

        String nombres = String.join(" ", Arrays.copyOfRange(partes, 0, corte)).trim();
        String apellidos = String.join(" ", Arrays.copyOfRange(partes, corte, partes.length)).trim();
        return new String[]{safeTrim(nombres), safeTrim(apellidos)};
    }

    private Integer parseIntegerOrNull(String raw) {
        String s = safeTrim(raw);
        if (s == null) return null;

        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return null;
        }
    }

    private Object invokeGetter(Object target, String methodName) throws Exception {
        return target.getClass().getMethod(methodName).invoke(target);
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String normalizeView(String v) {
        if (v == null) return "semana";
        String s = v.trim().toLowerCase(Locale.ROOT);
        if (s.equals("week")) s = "semana";
        if (s.equals("month")) s = "mes";
        if (!s.equals("dia") && !s.equals("semana") && !s.equals("mes")) return "semana";
        return s;
    }

    private static LocalDate prevBase(String view, LocalDate base) {
        return switch (view) {
            case "semana" -> base.minusWeeks(1);
            case "mes" -> base.minusMonths(1);
            default -> base.minusDays(1);
        };
    }

    private static LocalDate nextBase(String view, LocalDate base) {
        return switch (view) {
            case "semana" -> base.plusWeeks(1);
            case "mes" -> base.plusMonths(1);
            default -> base.plusDays(1);
        };
    }

    private static Range computeRange(String view, LocalDate base) {
        if ("semana".equals(view)) {
            LocalDate startD = base.with(DayOfWeek.MONDAY);
            LocalDate endD = startD.plusDays(7).minusDays(1);
            return new Range(startD.atStartOfDay(), endD.atTime(LocalTime.MAX));
        }
        if ("mes".equals(view)) {
            LocalDate startD = base.withDayOfMonth(1);
            LocalDate endD = base.with(TemporalAdjusters.lastDayOfMonth());
            return new Range(startD.atStartOfDay(), endD.atTime(LocalTime.MAX));
        }
        return new Range(base.atStartOfDay(), base.atTime(LocalTime.MAX));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String safeTrim(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private String safeReturnTo(String returnTo, String fallback) {
        if (returnTo != null && returnTo.startsWith("/")) return returnTo;
        return fallback;
    }

    private Doctor resolverDoctorActivoOrNull(Long doctorId) {
        if (doctorId == null) {
            return null;
        }
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        return (doctor != null && doctor.isActivo()) ? doctor : null;
    }

    private Long resolverDoctorIdPorNombre(String nombreDoctor, List<Doctor> doctores) {
        String objetivo = normalizarDoctorComparable(nombreDoctor);
        if (objetivo == null || doctores == null || doctores.isEmpty()) {
            return null;
        }
        for (Doctor doctor : doctores) {
            if (doctor == null || doctor.getId() == null) {
                continue;
            }
            if (objetivo.equals(normalizarDoctorComparable(doctor.getNombre()))) {
                return doctor.getId();
            }
        }
        return null;
    }

    private String normalizarDoctorComparable(String value) {
        String s = safeTrim(value);
        if (s == null) {
            return null;
        }
        s = s.replaceFirst("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
        return s.isBlank() ? null : s;
    }

    private String normalizarDoctor(String value) {
        String s = nz(value).trim();
        if (s.isBlank()) {
            return "";
        }

        s = s.replaceFirst("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = s.replaceAll("\\s+", " ").trim();

        if (s.isBlank()) {
            return "";
        }

        String[] partes = s.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder out = new StringBuilder();

        for (String parte : partes) {
            if (parte.isBlank()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(parte.charAt(0)))
                    .append(parte.substring(1));
        }

        return "Dr. " + out;
    }

    private String redirectTo(String returnTo, String fallback) {
        String target = safeReturnTo(returnTo, fallback);
        return "redirect:" + target;
    }

    private int normalizarDuracionConsulta(Integer value) {
        if (value == null) {
            return 60;
        }

        return switch (value) {
            case 15, 30, 45, 60 -> value;
            default -> 60;
        };
    }

    private record Range(LocalDateTime start, LocalDateTime endInclusive) {
    }

    // =========================================================
    // ViewModel
    // =========================================================
    public static class HabitacionProcedimientoOption {
        private final Long id;
        private final String nombre;
        private final String label;
        private final String estadoTexto;
        private final String pacienteNombre;
        private final boolean disponible;

        public HabitacionProcedimientoOption(
                Long id,
                String nombre,
                String label,
                String estadoTexto,
                String pacienteNombre,
                boolean disponible
        ) {
            this.id = id;
            this.nombre = nombre;
            this.label = label;
            this.estadoTexto = estadoTexto;
            this.pacienteNombre = pacienteNombre;
            this.disponible = disponible;
        }

        public Long getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }

        public String getLabel() {
            return label;
        }

        public String getEstadoTexto() {
            return estadoTexto;
        }

        public String getPacienteNombre() {
            return pacienteNombre;
        }

        public boolean isDisponible() {
            return disponible;
        }
    }

    public static class CalendarItem {
        private final Long id;
        private final String tipo;
        private final LocalDateTime fechaHora;

        private final String paciente;
        private final String diagnostico;
        private final String habitacion;
        private final String quirofano;
        private final String cirujano;
        private final String primerAyudante;
        private final String segundoAyudante;
        private final String anestesiologo;
        private final String enfermeria;
        private final String doctor;
        private final String doctorEspecialidad;
        private final String doctorBadgeStyle;

        private final Long pacienteId;
        private final Long habitacionId;

        private final String colorClass;

        private final int top;
        private final int height;

        private final Integer duracionMinutos;

        private final int laneIndex;
        private final int laneCount;
        private final int leftPct;
        private final int widthPct;
        private final boolean conflict;

        public CalendarItem(
                Long id,
                String tipo,
                LocalDateTime fechaHora,
                String paciente,
                String diagnostico,
                String habitacion,
                String quirofano,
                String cirujano,
                String primerAyudante,
                String segundoAyudante,
                String anestesiologo,
                String enfermeria,
                String doctor,
                String doctorEspecialidad,
                String doctorBadgeStyle,
                Long pacienteId,
                Long habitacionId,
                String colorClass,
                int top,
                int height,
                Integer duracionMinutos,
                int laneIndex,
                int laneCount,
                int leftPct,
                int widthPct,
                boolean conflict
        ) {
            this.id = id;
            this.tipo = tipo;
            this.fechaHora = fechaHora;
            this.paciente = paciente;
            this.diagnostico = diagnostico;
            this.habitacion = habitacion;
            this.quirofano = quirofano;
            this.cirujano = cirujano;
            this.primerAyudante = primerAyudante;
            this.segundoAyudante = segundoAyudante;
            this.anestesiologo = anestesiologo;
            this.enfermeria = enfermeria;
            this.doctor = doctor;
            this.doctorEspecialidad = doctorEspecialidad;
            this.doctorBadgeStyle = doctorBadgeStyle;
            this.pacienteId = pacienteId;
            this.habitacionId = habitacionId;
            this.colorClass = colorClass;
            this.top = top;
            this.height = height;
            this.duracionMinutos = duracionMinutos;
            this.laneIndex = laneIndex;
            this.laneCount = laneCount;
            this.leftPct = leftPct;
            this.widthPct = widthPct;
            this.conflict = conflict;
        }

        public CalendarItem withPositionForDay(int startHour, int pxPerMin) {
            int minutesFromStart = (fechaHora.getHour() * 60 + fechaHora.getMinute()) - (startHour * 60);
            if (minutesFromStart < 0) minutesFromStart = 0;

            int durationMin = (duracionMinutos != null && duracionMinutos > 0)
                    ? duracionMinutos
                    : ("procedimiento".equals(tipo) ? 90 : 60);

            int newTop = minutesFromStart * pxPerMin;
            int newHeight = Math.max(38, durationMin * pxPerMin);

            return new CalendarItem(
                    id, tipo, fechaHora, paciente, diagnostico,
                    habitacion, quirofano, cirujano, primerAyudante, segundoAyudante, anestesiologo, enfermeria,
                    doctor, doctorEspecialidad, doctorBadgeStyle, pacienteId, habitacionId,
                    colorClass, newTop, newHeight,
                    durationMin,
                    laneIndex, laneCount, leftPct, widthPct, conflict
            );
        }

        public CalendarItem withLane(int laneIdx) {
            return new CalendarItem(
                    id, tipo, fechaHora, paciente, diagnostico,
                    habitacion, quirofano, cirujano, primerAyudante, segundoAyudante, anestesiologo, enfermeria,
                    doctor, doctorEspecialidad, doctorBadgeStyle, pacienteId, habitacionId,
                    colorClass, top, height,
                    duracionMinutos,
                    laneIdx, laneCount, leftPct, widthPct, conflict
            );
        }

        public CalendarItem withLaneMeta(int laneCount, int leftPct, int widthPct, boolean conflict) {
            return new CalendarItem(
                    id, tipo, fechaHora, paciente, diagnostico,
                    habitacion, quirofano, cirujano, primerAyudante, segundoAyudante, anestesiologo, enfermeria,
                    doctor, doctorEspecialidad, doctorBadgeStyle, pacienteId, habitacionId,
                    colorClass, top, height,
                    duracionMinutos,
                    laneIndex, laneCount, leftPct, widthPct, conflict
            );
        }

        public Long getId() {
            return id;
        }

        public String getTipo() {
            return tipo;
        }

        public LocalDateTime getFechaHora() {
            return fechaHora;
        }

        public String getPaciente() {
            return paciente;
        }

        public String getDiagnostico() {
            return diagnostico;
        }

        public String getHabitacion() {
            return habitacion;
        }

        public String getQuirofano() {
            return quirofano;
        }

        public String getCirujano() {
            return cirujano;
        }

        public String getPrimerAyudante() {
            return primerAyudante;
        }

        public String getSegundoAyudante() {
            return segundoAyudante;
        }

        public String getAnestesiologo() {
            return anestesiologo;
        }

        public String getEnfermeria() {
            return enfermeria;
        }

        public String getDoctor() {
            return doctor;
        }

        public String getDoctorEspecialidad() {
            return doctorEspecialidad;
        }

        public String getDoctorBadgeStyle() {
            return doctorBadgeStyle;
        }

        public Long getPacienteId() {
            return pacienteId;
        }

        public Long getHabitacionId() {
            return habitacionId;
        }

        public String getColorClass() {
            return colorClass;
        }

        public int getTop() {
            return top;
        }

        public int getHeight() {
            return height;
        }

        public Integer getDuracionMinutos() {
            return duracionMinutos;
        }

        public int getLaneIndex() {
            return laneIndex;
        }

        public int getLaneCount() {
            return laneCount;
        }

        public int getLeftPct() {
            return leftPct;
        }

        public int getWidthPct() {
            return widthPct;
        }

        public boolean isConflict() {
            return conflict;
        }

        public String getHoraLabel() {
            return fechaHora != null ? fechaHora.toLocalTime().format(HHMM) : "";
        }
    }
}
