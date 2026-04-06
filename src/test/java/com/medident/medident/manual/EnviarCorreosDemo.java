package com.medident.medident.manual;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.NominaPagoHistorial;
import com.medident.medident.services.IcsService;
import com.medident.medident.services.NominaBoletaPdfService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EnviarCorreosDemo {

    private static final String DESTINO = "josecasta.ozaeta@gmail.com";
    private static final String RESEND_BASE_URL = "https://api.resend.com";
    private static final String FROM_EMAIL = "no-reply@notificaciones.multimedicaquiche.com";
    private static final String FROM_NAME = "Multimedica Quiche";

    public static void main(String[] args) throws Exception {
        String apiKey = System.getenv("RESEND_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY no esta configurada en el entorno.");
        }

        ObjectMapper mapper = new ObjectMapper();
        HttpClient httpClient = HttpClient.newHttpClient();
        IcsService icsService = new IcsService("America/Guatemala", "Multimedica Quiche");
        NominaBoletaPdfService boletaPdfService = new NominaBoletaPdfService();

        LocalDateTime inicioConsulta = LocalDateTime.now().plusDays(1).withHour(9).withMinute(30).withSecond(0).withNano(0);
        LocalDateTime inicioCirugia = LocalDateTime.now().plusDays(2).withHour(14).withMinute(0).withSecond(0).withNano(0);

        byte[] icsConsulta = icsService.construirEvento(
                "Consulta",
                "Carlos Perez",
                inicioConsulta,
                45,
                "Consulta de seguimiento"
        );

        byte[] icsCirugia = icsService.construirEvento(
                "Cirugia",
                "Ana Lopez",
                inicioCirugia,
                120,
                "Apendicectomia laparoscopica"
        );

        NominaPagoHistorial nomina = buildNominaDemo();
        byte[] pdfNomina = boletaPdfService.generarBoleta(nomina);

        enviarCorreo(
                httpClient,
                mapper,
                apiKey,
                DESTINO,
                "Muestra Multimedica Quiche - Recordatorio Consulta",
                cuerpoConsulta(),
                List.of(
                        adjunto("consulta_demo.ics", icsConsulta, "text/calendar; charset=UTF-8; method=REQUEST")
                )
        );

        enviarCorreo(
                httpClient,
                mapper,
                apiKey,
                DESTINO,
                "Muestra Multimedica Quiche - Recordatorio Cirugia",
                cuerpoCirugia(),
                List.of(
                        adjunto("cirugia_demo.ics", icsCirugia, "text/calendar; charset=UTF-8; method=REQUEST")
                )
        );

        enviarCorreo(
                httpClient,
                mapper,
                apiKey,
                DESTINO,
                "Muestra Multimedica Quiche - Boleta de Nomina",
                cuerpoNomina(),
                List.of(
                        adjunto("boleta_nomina_demo.pdf", pdfNomina, "application/pdf")
                )
        );

        System.out.println("Correos de muestra enviados a " + DESTINO);
    }

    private static void enviarCorreo(HttpClient httpClient,
                                     ObjectMapper mapper,
                                     String apiKey,
                                     String destino,
                                     String asunto,
                                     String cuerpo,
                                     List<Map<String, Object>> attachments) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", FROM_NAME + " <" + FROM_EMAIL + ">");
        payload.put("to", List.of(destino));
        payload.put("subject", asunto);
        payload.put("text", cuerpo);
        if (attachments != null && !attachments.isEmpty()) {
            payload.put("attachments", attachments);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(RESEND_BASE_URL + "/emails"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Resend error " + response.statusCode() + ": " + response.body());
        }
        System.out.println("OK -> " + asunto);
    }

    private static Map<String, Object> adjunto(String nombre, byte[] contenido, String tipo) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("filename", nombre);
        out.put("content", Base64.getEncoder().encodeToString(contenido));
        out.put("type", tipo);
        return out;
    }

    private static NominaPagoHistorial buildNominaDemo() {
        NominaPagoHistorial item = new NominaPagoHistorial();
        item.setPersonalNombre("Maria Gonzalez");
        item.setCorreo(DESTINO);
        item.setPuesto("Enfermeria");
        item.setPeriodoDesde(LocalDate.now().withDayOfMonth(1));
        item.setPeriodoHasta(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()));
        item.setFechaConfirmacion(LocalDateTime.now());
        item.setSueldoBase(new java.math.BigDecimal("4500.00"));
        item.setBono(new java.math.BigDecimal("350.00"));
        item.setHorasExtra(new java.math.BigDecimal("120.00"));
        item.setDescuentos(new java.math.BigDecimal("85.50"));
        item.setTurnosPagados(2);
        item.setMontoPorTurno(new java.math.BigDecimal("250.00"));
        item.setTotalNeto(new java.math.BigDecimal("5384.50"));
        item.setMetodoCalculo("Mensual");
        item.setBoletaEnviada(false);
        return item;
    }

    private static String cuerpoConsulta() {
        return "Estimado(a) Doctor(a) Juan Perez,\n\n"
                + "Le recordamos que tiene una atencion medica programada en Multimedica Quiche.\n\n"
                + "Detalle de la programacion:\n\n"
                + "* Paciente: Carlos Perez\n"
                + "* Tipo de atencion: Consulta\n"
                + "* Fecha: 06/04/2026\n"
                + "* Hora: 09:30\n"
                + "* Ubicacion: Multimedica Quiche\n\n"
                + "Le recomendamos agregar esta actividad a su agenda para una mejor organizacion.\n\n"
                + "Gracias por su atencion.\n\n"
                + "Atentamente,\n"
                + "Multimedica Quiche";
    }

    private static String cuerpoCirugia() {
        return "Estimado(a) Doctor(a) Laura Gomez,\n\n"
                + "Le recordamos que tiene una atencion medica programada en Multimedica Quiche.\n\n"
                + "Detalle de la programacion:\n\n"
                + "* Paciente: Ana Lopez\n"
                + "* Tipo de atencion: Cirugia\n"
                + "* Fecha: 07/04/2026\n"
                + "* Hora: 14:00\n"
                + "* Ubicacion: Multimedica Quiche\n\n"
                + "Le recomendamos agregar esta actividad a su agenda para una mejor organizacion.\n\n"
                + "Gracias por su atencion.\n\n"
                + "Atentamente,\n"
                + "Multimedica Quiche";
    }

    private static String cuerpoNomina() {
        return "Estimado(a) Maria Gonzalez,\n\n"
                + "Adjunto encontrara su boleta de pago correspondiente al periodo abril 2026.\n\n"
                + "Le recomendamos revisar el documento adjunto y conservarlo para su control personal.\n\n"
                + "Ante cualquier duda o aclaracion, puede comunicarse con administracion.\n\n"
                + "Atentamente,\n"
                + "Multimedica Quiche";
    }
}
