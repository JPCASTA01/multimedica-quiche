package com.medident.medident.manual;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.services.IcsService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EnviarUnCorreoAgendaDemo {

    public static void main(String[] args) throws Exception {
        String apiKey = System.getenv("RESEND_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY no esta configurada.");
        }

        String destino = "josecasta.ozaeta@gmail.com";
        String from = "Multimedica Quiche <no-reply@notificaciones.multimedicaquiche.com>";

        IcsService icsService = new IcsService("America/Guatemala", "Multimedica Quiche");
        LocalDateTime inicio = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        byte[] ics = icsService.construirEvento(
                "Consulta",
                "Paciente Demo",
                inicio,
                45,
                "Consulta de control"
        );

        String googleUrl = "https://calendar.google.com/calendar/render?action=TEMPLATE"
                + "&text=Multimedica+Quiche+-+Consulta"
                + "&dates=20260407T160000Z%2F20260407T164500Z"
                + "&details=Paciente%3A+Paciente+Demo%0AUbicacion%3A+Multimedica+Quiche"
                + "&location=Multimedica+Quiche";

        String text = "Estimado(a) Doctor(a) Juan Perez,\n\n"
                + "Le recordamos que tiene una atencion medica programada en Multimedica Quiche.\n\n"
                + "Detalle de la programacion:\n\n"
                + "* Paciente: Paciente Demo\n"
                + "* Tipo de atencion: Consulta\n"
                + "* Fecha: 07/04/2026\n"
                + "* Hora: 10:00\n"
                + "* Ubicacion: Multimedica Quiche\n\n"
                + "Agregar a calendario:\n"
                + "- Google Calendar: " + googleUrl + "\n"
                + "- Apple Calendar: abrir el adjunto .ics\n\n"
                + "Atentamente,\nMultimedica Quiche";

        String html = "<div style=\"font-family:Arial,Helvetica,sans-serif;color:#1f2937;font-size:15px;line-height:1.55;\">"
                + "<p>Estimado(a) Doctor(a) Juan Perez,</p>"
                + "<p>Le recordamos que tiene una atencion medica programada en <b>Multimedica Quiche</b>.</p>"
                + "<ul>"
                + "<li><b>Paciente:</b> Paciente Demo</li>"
                + "<li><b>Tipo de atencion:</b> Consulta</li>"
                + "<li><b>Fecha:</b> 07/04/2026</li>"
                + "<li><b>Hora:</b> 10:00</li>"
                + "<li><b>Ubicacion:</b> Multimedica Quiche</li>"
                + "</ul>"
                + "<p><a href=\"" + googleUrl + "\" style=\"background:#14532d;color:#fff;text-decoration:none;padding:10px 16px;border-radius:8px;display:inline-block;font-weight:700;\">Agregar a Google Calendar</a></p>"
                + "<p>Para Apple Calendar, abra el archivo adjunto <b>.ics</b>.</p>"
                + "<p>Atentamente,<br><b>Multimedica Quiche</b></p>"
                + "</div>";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", from);
        payload.put("to", List.of(destino));
        payload.put("subject", "Prueba unica - Agenda Multimedica Quiche");
        payload.put("text", text);
        payload.put("html", html);

        Map<String, Object> adj = new LinkedHashMap<>();
        adj.put("filename", "consulta_demo_actualizada.ics");
        adj.put("content", Base64.getEncoder().encodeToString(ics));
        adj.put("type", "text/calendar; charset=UTF-8; method=REQUEST");
        payload.put("attachments", List.of(adj));

        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.resend.com/emails"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Error Resend " + response.statusCode() + ": " + response.body());
        }
        System.out.println("Correo enviado a " + destino);
    }
}
