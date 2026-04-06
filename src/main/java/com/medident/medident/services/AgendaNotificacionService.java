package com.medident.medident.services;

import com.medident.medident.model.CalProcedimiento;
import com.medident.medident.model.Cita;
import com.medident.medident.model.Doctor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class AgendaNotificacionService {

    private static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter GOOGLE_UTC_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final CorreoService correoService;
    private final IcsService icsService;
    private final RegistroActividadService registroActividadService;
    private final String ubicacionAgenda;
    private final ZoneId zoneId;

    public AgendaNotificacionService(CorreoService correoService,
                                     IcsService icsService,
                                     RegistroActividadService registroActividadService,
                                     @Value("${medident.agenda.ubicacion-default:Multimedica Quiche}") String ubicacionAgenda,
                                     @Value("${spring.jackson.time-zone:America/Guatemala}") String zone) {
        this.correoService = correoService;
        this.icsService = icsService;
        this.registroActividadService = registroActividadService;
        this.ubicacionAgenda = (ubicacionAgenda == null || ubicacionAgenda.isBlank())
                ? "Multimedica Quiche"
                : ubicacionAgenda.trim();
        this.zoneId = ZoneId.of(zone);
    }

    public void notificarConsulta(Cita cita) {
        if (cita == null || cita.getFechaHora() == null) {
            return;
        }
        Doctor doctor = cita.getDoctorAgenda();
        String correoDoctor = doctor != null ? safe(doctor.getCorreo()) : "";
        if (correoDoctor.isBlank()) {
            registrarSinCorreo("CONSULTA", cita.getId(), doctor);
            return;
        }

        String paciente = cita.getPaciente() == null
                ? "-"
                : (safe(cita.getPaciente().getNombres()) + " " + safe(cita.getPaciente().getApellidos())).trim();

        String asunto = "Recordatorio de atencion medica - Consulta";
        String cuerpo = construirCuerpoAgendaTexto(
                doctor != null ? safe(doctor.getNombre()) : "",
                "Consulta",
                paciente,
                cita.getFechaHora().format(FECHA_FMT),
                cita.getFechaHora().format(HORA_FMT),
                buildGoogleCalendarUrl("Consulta", paciente, cita.getFechaHora(), cita.getDuracionMinutos() == null ? 60 : cita.getDuracionMinutos(), safe(cita.getMotivo()))
        );
        String cuerpoHtml = construirCuerpoAgendaHtml(
                doctor != null ? safe(doctor.getNombre()) : "",
                "Consulta",
                paciente,
                cita.getFechaHora().format(FECHA_FMT),
                cita.getFechaHora().format(HORA_FMT),
                buildGoogleCalendarUrl("Consulta", paciente, cita.getFechaHora(), cita.getDuracionMinutos() == null ? 60 : cita.getDuracionMinutos(), safe(cita.getMotivo()))
        );

        byte[] ics = icsService.construirEvento(
                "Consulta",
                paciente,
                cita.getFechaHora(),
                cita.getDuracionMinutos() == null ? 60 : cita.getDuracionMinutos(),
                safe(cita.getMotivo())
        );

        List<CorreoService.CorreoAdjunto> adjuntos = new ArrayList<>();
        adjuntos.add(new CorreoService.CorreoAdjunto(
                icsService.construirNombreArchivo("consulta", cita.getId()),
                ics,
                "text/calendar; charset=UTF-8; method=REQUEST"
        ));

        CorreoService.CorreoResultado envio = correoService.enviarConAdjuntos(correoDoctor, asunto, cuerpo, cuerpoHtml, adjuntos);
        registrarResultado("CONSULTA", cita.getId(), correoDoctor, envio);
    }

    public void notificarCirugia(CalProcedimiento procedimiento) {
        if (procedimiento == null || procedimiento.getFechaHora() == null) {
            return;
        }
        Doctor doctor = procedimiento.getCirujanoDoctor();
        String correoDoctor = doctor != null ? safe(doctor.getCorreo()) : "";
        if (correoDoctor.isBlank()) {
            registrarSinCorreo("CIRUGIA", procedimiento.getId(), doctor);
            return;
        }

        String paciente = safe(procedimiento.getPacienteNombreSnapshot());
        if (paciente.isBlank() && procedimiento.getPaciente() != null) {
            paciente = (safe(procedimiento.getPaciente().getNombres()) + " "
                    + safe(procedimiento.getPaciente().getApellidos())).trim();
        }
        if (paciente.isBlank()) {
            paciente = "-";
        }

        String asunto = "Recordatorio de atencion medica - Cirugia";
        String cuerpo = construirCuerpoAgendaTexto(
                doctor != null ? safe(doctor.getNombre()) : "",
                "Cirugia",
                paciente,
                procedimiento.getFechaHora().format(FECHA_FMT),
                procedimiento.getFechaHora().format(HORA_FMT),
                buildGoogleCalendarUrl("Cirugia", paciente, procedimiento.getFechaHora(), procedimiento.getDuracionMinutos() == null ? 90 : procedimiento.getDuracionMinutos(), safe(procedimiento.getTituloCirugiaSnapshot()))
        );
        String cuerpoHtml = construirCuerpoAgendaHtml(
                doctor != null ? safe(doctor.getNombre()) : "",
                "Cirugia",
                paciente,
                procedimiento.getFechaHora().format(FECHA_FMT),
                procedimiento.getFechaHora().format(HORA_FMT),
                buildGoogleCalendarUrl("Cirugia", paciente, procedimiento.getFechaHora(), procedimiento.getDuracionMinutos() == null ? 90 : procedimiento.getDuracionMinutos(), safe(procedimiento.getTituloCirugiaSnapshot()))
        );

        byte[] ics = icsService.construirEvento(
                "Cirugia",
                paciente,
                procedimiento.getFechaHora(),
                procedimiento.getDuracionMinutos() == null ? 90 : procedimiento.getDuracionMinutos(),
                safe(procedimiento.getTituloCirugiaSnapshot())
        );

        List<CorreoService.CorreoAdjunto> adjuntos = new ArrayList<>();
        adjuntos.add(new CorreoService.CorreoAdjunto(
                icsService.construirNombreArchivo("cirugia", procedimiento.getId()),
                ics,
                "text/calendar; charset=UTF-8; method=REQUEST"
        ));

        CorreoService.CorreoResultado envio = correoService.enviarConAdjuntos(correoDoctor, asunto, cuerpo, cuerpoHtml, adjuntos);
        registrarResultado("CIRUGIA", procedimiento.getId(), correoDoctor, envio);
    }

    private String construirCuerpoAgendaTexto(String nombreDoctor,
                                              String tipoAtencion,
                                              String paciente,
                                              String fecha,
                                              String hora,
                                              String googleCalendarUrl) {
        String saludo = (nombreDoctor == null || nombreDoctor.isBlank())
                ? "Estimado(a) Doctor(a),"
                : "Estimado(a) Doctor(a) " + nombreDoctor + ",";
        return saludo + "\n\n"
                + "Le recordamos que tiene una atencion medica programada en Multimedica Quiche.\n\n"
                + "Detalle de la programacion:\n\n"
                + "* Paciente: " + paciente + "\n"
                + "* Tipo de atencion: " + tipoAtencion + "\n"
                + "* Fecha: " + fecha + "\n"
                + "* Hora: " + hora + "\n"
                + "* Ubicacion: " + ubicacionAgenda + "\n\n"
                + "Agregar a calendario:\n"
                + "- Google Calendar: " + googleCalendarUrl + "\n"
                + "- Apple Calendar: abrir el adjunto .ics\n\n"
                + "Le recomendamos agregar esta actividad a su agenda para una mejor organizacion.\n\n"
                + "Gracias por su atencion.\n\n"
                + "Atentamente,\nMultimedica Quiche";
    }

    private String construirCuerpoAgendaHtml(String nombreDoctor,
                                             String tipoAtencion,
                                             String paciente,
                                             String fecha,
                                             String hora,
                                             String googleCalendarUrl) {
        String saludo = (nombreDoctor == null || nombreDoctor.isBlank())
                ? "Estimado(a) Doctor(a),"
                : "Estimado(a) Doctor(a) " + escapeHtml(nombreDoctor) + ",";

        return "<div style=\"font-family:Arial,Helvetica,sans-serif;color:#1f2937;font-size:15px;line-height:1.55;\">"
                + "<p>" + saludo + "</p>"
                + "<p>Le recordamos que tiene una atencion medica programada en <b>Multimedica Quiche</b>.</p>"
                + "<p><b>Detalle de la programacion:</b></p>"
                + "<ul>"
                + "<li><b>Paciente:</b> " + escapeHtml(paciente) + "</li>"
                + "<li><b>Tipo de atencion:</b> " + escapeHtml(tipoAtencion) + "</li>"
                + "<li><b>Fecha:</b> " + escapeHtml(fecha) + "</li>"
                + "<li><b>Hora:</b> " + escapeHtml(hora) + "</li>"
                + "<li><b>Ubicacion:</b> " + escapeHtml(ubicacionAgenda) + "</li>"
                + "</ul>"
                + "<p style=\"margin-top:14px;\"><a href=\"" + googleCalendarUrl + "\" "
                + "style=\"background:#14532d;color:#fff;text-decoration:none;padding:10px 16px;border-radius:8px;display:inline-block;font-weight:700;\">Agregar a Google Calendar</a></p>"
                + "<p style=\"margin-top:10px;\">Para Apple Calendar, abra el archivo adjunto <b>.ics</b>.</p>"
                + "<p>Gracias por su atencion.</p>"
                + "<p>Atentamente,<br><b>Multimedica Quiche</b></p>"
                + "</div>";
    }

    private String buildGoogleCalendarUrl(String tipoAtencion,
                                          String paciente,
                                          java.time.LocalDateTime inicio,
                                          int duracionMinutos,
                                          String descripcion) {
        int duracion = Math.max(1, duracionMinutos);
        ZonedDateTime start = inicio.atZone(zoneId);
        ZonedDateTime end = start.plusMinutes(duracion);

        String text = "Multimedica Quiche - " + tipoAtencion;
        String details = (descripcion == null || descripcion.isBlank() ? "" : descripcion.trim() + "\n\n")
                + "Paciente: " + paciente + "\nUbicacion: " + ubicacionAgenda;

        String dates = start.withZoneSameInstant(ZoneId.of("UTC")).format(GOOGLE_UTC_FMT)
                + "/" + end.withZoneSameInstant(ZoneId.of("UTC")).format(GOOGLE_UTC_FMT);

        return "https://calendar.google.com/calendar/render?action=TEMPLATE"
                + "&text=" + encode(text)
                + "&dates=" + encode(dates)
                + "&details=" + encode(details)
                + "&location=" + encode(ubicacionAgenda);
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void registrarSinCorreo(String tipo, Long entidadId, Doctor doctor) {
        String nombre = doctor == null ? "Doctor no asignado" : safe(doctor.getNombre());
        registroActividadService.registrar(
                null,
                "NOTIFICACIONES",
                "AGENDA_" + tipo + "_OMITIDO",
                tipo,
                entidadId,
                "Envio omitido por doctor sin correo: " + nombre,
                RegistroActividadService.RESULTADO_ERROR,
                null
        );
    }

    private void registrarResultado(String tipo,
                                    Long entidadId,
                                    String correo,
                                    CorreoService.CorreoResultado envio) {
        registroActividadService.registrar(
                null,
                "NOTIFICACIONES",
                "AGENDA_" + tipo + "_ENVIO",
                tipo,
                entidadId,
                "Destino: " + correo + " | Detalle: " + (envio == null ? "-" : safe(envio.detalle())),
                (envio != null && envio.enviado())
                        ? RegistroActividadService.RESULTADO_OK
                        : RegistroActividadService.RESULTADO_ERROR,
                null
        );
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
