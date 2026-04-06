package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CorreoService {

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String provider;
    private final String from;
    private final String resendApiKey;
    private final String resendBaseUrl;
    private final String resendFromEmail;
    private final String resendFromName;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public CorreoService(ObjectProvider<JavaMailSender> mailSenderProvider,
                         @Value("${medident.mail.enabled:false}") boolean mailEnabled,
                         @Value("${medident.mail.provider:smtp}") String provider,
                         @Value("${medident.mail.from:no-reply@medident.local}") String from,
                         @Value("${medident.resend.api-key:}") String resendApiKey,
                         @Value("${medident.resend.base-url:https://api.resend.com}") String resendBaseUrl,
                         @Value("${medident.resend.from-email:no-reply@notificaciones.multimedicaquiche.com}") String resendFromEmail,
                         @Value("${medident.resend.from-name:Multimedica Quiche}") String resendFromName,
                         ObjectMapper objectMapper) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.provider = provider == null ? "smtp" : provider.trim().toLowerCase(Locale.ROOT);
        this.from = from;
        this.resendApiKey = resendApiKey == null ? "" : resendApiKey.trim();
        this.resendBaseUrl = resendBaseUrl == null ? "https://api.resend.com" : resendBaseUrl.trim();
        this.resendFromEmail = resendFromEmail == null ? "" : resendFromEmail.trim();
        this.resendFromName = resendFromName == null ? "" : resendFromName.trim();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public CorreoResultado enviarConAdjunto(String para,
                                            String asunto,
                                            String cuerpoTexto,
                                            String nombreAdjunto,
                                            byte[] adjunto,
                                            String mimeType) {
        List<CorreoAdjunto> adjuntos = new ArrayList<>();
        if (adjunto != null && adjunto.length > 0) {
            adjuntos.add(new CorreoAdjunto(
                    (nombreAdjunto == null || nombreAdjunto.isBlank()) ? "adjunto.bin" : nombreAdjunto,
                    adjunto,
                    (mimeType == null || mimeType.isBlank()) ? "application/octet-stream" : mimeType
            ));
        }
        return enviarConAdjuntos(para, asunto, cuerpoTexto, null, adjuntos);
    }

    public CorreoResultado enviarConAdjuntos(String para,
                                             String asunto,
                                             String cuerpoTexto,
                                             List<CorreoAdjunto> adjuntos) {
        return enviarConAdjuntos(para, asunto, cuerpoTexto, null, adjuntos);
    }

    public CorreoResultado enviarConAdjuntos(String para,
                                             String asunto,
                                             String cuerpoTexto,
                                             String cuerpoHtml,
                                             List<CorreoAdjunto> adjuntos) {

        if (para == null || para.isBlank()) {
            return new CorreoResultado(false, "Correo destino vacio.");
        }

        if (!mailEnabled) {
            return new CorreoResultado(false, "Envio de correo desactivado (medident.mail.enabled=false).");
        }

        try {
            if ("resend".equalsIgnoreCase(provider)) {
                return enviarConResend(para.trim(), asunto, cuerpoTexto, cuerpoHtml, adjuntos);
            }
            return enviarConSmtp(para.trim(), asunto, cuerpoTexto, cuerpoHtml, adjuntos);
        } catch (Exception ex) {
            return new CorreoResultado(false, "Error al enviar correo: " + ex.getMessage());
        }
    }

    private CorreoResultado enviarConSmtp(String para,
                                          String asunto,
                                          String cuerpoTexto,
                                          String cuerpoHtml,
                                          List<CorreoAdjunto> adjuntos) throws Exception {
        if (mailSender == null) {
            return new CorreoResultado(false, "JavaMailSender no disponible en la aplicacion.");
        }

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(from);
        helper.setTo(para);
        helper.setSubject(asunto == null ? "Notificacion" : asunto);
        String texto = cuerpoTexto == null ? "" : cuerpoTexto;
        if (cuerpoHtml != null && !cuerpoHtml.isBlank()) {
            helper.setText(texto, cuerpoHtml);
        } else {
            helper.setText(texto, false);
        }

        if (adjuntos != null) {
            for (CorreoAdjunto adjunto : adjuntos) {
                if (adjunto == null || adjunto.contenido() == null || adjunto.contenido().length == 0) {
                    continue;
                }
                helper.addAttachment(
                        adjunto.nombreArchivo(),
                        new ByteArrayResource(adjunto.contenido()),
                        adjunto.mimeType()
                );
            }
        }

        mailSender.send(message);
        return new CorreoResultado(true, "OK");
    }

    private CorreoResultado enviarConResend(String para,
                                            String asunto,
                                            String cuerpoTexto,
                                            String cuerpoHtml,
                                            List<CorreoAdjunto> adjuntos) throws Exception {
        if (resendApiKey.isBlank()) {
            return new CorreoResultado(false, "RESEND_API_KEY no configurada.");
        }
        if (resendFromEmail.isBlank()) {
            return new CorreoResultado(false, "RESEND_FROM_EMAIL no configurado.");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", buildResendFrom());
        payload.put("to", List.of(para));
        payload.put("subject", asunto == null ? "Notificacion" : asunto);
        payload.put("text", cuerpoTexto == null ? "" : cuerpoTexto);
        if (cuerpoHtml != null && !cuerpoHtml.isBlank()) {
            payload.put("html", cuerpoHtml);
        }

        List<Map<String, Object>> attachments = new ArrayList<>();
        if (adjuntos != null) {
            for (CorreoAdjunto adjunto : adjuntos) {
                if (adjunto == null || adjunto.contenido() == null || adjunto.contenido().length == 0) {
                    continue;
                }
                Map<String, Object> a = new LinkedHashMap<>();
                a.put("filename", adjunto.nombreArchivo());
                a.put("content", Base64.getEncoder().encodeToString(adjunto.contenido()));
                a.put("type", adjunto.mimeType());
                attachments.add(a);
            }
        }
        if (!attachments.isEmpty()) {
            payload.put("attachments", attachments);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(normalizeResendBaseUrl() + "/emails"))
                .header("Authorization", "Bearer " + resendApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(payload),
                        StandardCharsets.UTF_8
                ))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return new CorreoResultado(true, "OK");
        }
        return new CorreoResultado(false, "Resend HTTP " + response.statusCode() + ": " + response.body());
    }

    private String normalizeResendBaseUrl() {
        String base = resendBaseUrl == null ? "https://api.resend.com" : resendBaseUrl.trim();
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1);
        }
        return base;
    }

    private String buildResendFrom() {
        if (resendFromName == null || resendFromName.isBlank()) {
            return resendFromEmail;
        }
        return resendFromName + " <" + resendFromEmail + ">";
    }

    public record CorreoAdjunto(String nombreArchivo, byte[] contenido, String mimeType) {}

    public record CorreoResultado(boolean enviado, String detalle) {
    }
}
