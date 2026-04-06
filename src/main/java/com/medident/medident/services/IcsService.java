package com.medident.medident.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class IcsService {

    private static final DateTimeFormatter ICS_LOCAL = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter ICS_UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final String PROD_ID = "-//Multimedica Quiche//Agenda//ES";

    private final ZoneId zoneId;
    private final String ubicacionDefecto;

    public IcsService(@Value("${spring.jackson.time-zone:America/Guatemala}") String zone,
                      @Value("${medident.agenda.ubicacion-default:Multimedica Quiche}") String ubicacionDefecto) {
        this.zoneId = ZoneId.of(zone);
        this.ubicacionDefecto = (ubicacionDefecto == null || ubicacionDefecto.isBlank())
                ? "Multimedica Quiche"
                : ubicacionDefecto.trim();
    }

    public byte[] construirEvento(String tipoAtencion,
                                  String nombrePaciente,
                                  LocalDateTime inicio,
                                  int duracionMinutos,
                                  String descripcion) {
        LocalDateTime fin = inicio.plusMinutes(Math.max(1, duracionMinutos));
        ZonedDateTime now = ZonedDateTime.now(zoneId);

        String summary = "Multimedica Quiche - " + (tipoAtencion == null ? "Atencion medica" : tipoAtencion);
        StringBuilder desc = new StringBuilder();
        if (descripcion != null && !descripcion.isBlank()) {
            desc.append(descripcion.trim()).append("\\n\\n");
        }
        desc.append("Paciente: ").append(nombrePaciente == null ? "-" : nombrePaciente.trim()).append("\\n");
        desc.append("Lugar: ").append(ubicacionDefecto);

        String uid = UUID.randomUUID() + "@medident.local";
        String content = "BEGIN:VCALENDAR\r\n"
                + "PRODID:" + PROD_ID + "\r\n"
                + "VERSION:2.0\r\n"
                + "CALSCALE:GREGORIAN\r\n"
                + "METHOD:REQUEST\r\n"
                + "BEGIN:VEVENT\r\n"
                + "UID:" + uid + "\r\n"
                + "DTSTAMP:" + now.withZoneSameInstant(ZoneId.of("UTC")).format(ICS_UTC) + "\r\n"
                + "DTSTART;TZID=" + zoneId.getId() + ":" + inicio.format(ICS_LOCAL) + "\r\n"
                + "DTEND;TZID=" + zoneId.getId() + ":" + fin.format(ICS_LOCAL) + "\r\n"
                + "SUMMARY:" + escape(summary) + "\r\n"
                + "DESCRIPTION:" + escape(desc.toString()) + "\r\n"
                + "LOCATION:" + escape(ubicacionDefecto) + "\r\n"
                + "STATUS:CONFIRMED\r\n"
                + "END:VEVENT\r\n"
                + "END:VCALENDAR\r\n";
        return content.getBytes(StandardCharsets.UTF_8);
    }

    public String construirNombreArchivo(String prefijo, Long id) {
        String tipo = (prefijo == null || prefijo.isBlank()) ? "evento" : prefijo.trim().toLowerCase();
        return tipo + "_" + (id == null ? "sin_id" : id) + ".ics";
    }

    private String escape(String v) {
        if (v == null) {
            return "";
        }
        return v
                .replace("\\", "\\\\")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace(";", "\\;")
                .replace(",", "\\,");
    }
}
