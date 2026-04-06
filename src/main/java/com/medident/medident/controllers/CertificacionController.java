package com.medident.medident.controllers;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.ConsentimientoInformado;
import com.medident.medident.repositories.ConsentimientoInformadoRepository;
import com.medident.medident.services.ConsentimientoStorageService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
public class CertificacionController {

    private static final Logger log = LoggerFactory.getLogger(CertificacionController.class);

    private final ConsentimientoInformadoRepository consentimientoRepo;
    private final ConsentimientoStorageService consentimientoStorageService;

    public CertificacionController(ConsentimientoInformadoRepository consentimientoRepo,
                                   ConsentimientoStorageService consentimientoStorageService) {
        this.consentimientoRepo = consentimientoRepo;
        this.consentimientoStorageService = consentimientoStorageService;
    }

    @GetMapping("/certificaciones")
    public String verCertificaciones(Model model) {
        return "certificaciones/lista";
    }

    @GetMapping("/certificaciones/receta")
    public String redirigirRecetas() {
        return "redirect:/recetas";
    }

    @GetMapping("/certificaciones/buena-salud")
    public String certificadoBuenaSalud(Model model) {
        model.addAttribute("doctorNombre", "");
        model.addAttribute("doctorColegiado", "");
        model.addAttribute("doctorUniversidad", "");
        model.addAttribute("ubicacion", "");

        model.addAttribute("pacienteNombre", "");
        model.addAttribute("pacienteEdad", "");
        model.addAttribute("pacienteDpi", "");

        model.addAttribute("pa", "");
        model.addAttribute("fc", "");
        model.addAttribute("fr", "");
        model.addAttribute("so2", "");
        model.addAttribute("to", "");
        return "certificaciones/certificado-buena-salud";
    }

    @GetMapping("/certificaciones/visita-medica")
    public String certificadoVisitaMedica(Model model) {
        model.addAttribute("doctorNombre", "");
        model.addAttribute("doctorColegiado", "");
        model.addAttribute("doctorUniversidad", "");
        model.addAttribute("ubicacion", "");

        model.addAttribute("pacienteNombre", "");
        model.addAttribute("pacienteEdad", "");
        model.addAttribute("pacienteDpi", "");
        model.addAttribute("motivoVisita", "");
        return "certificaciones/certificado-visita-medica";
    }

    @GetMapping("/certificaciones/consentimientos")
    public String verConsentimientos(Model model,
                                     @RequestParam(value = "ok", required = false) String ok,
                                     @RequestParam(value = "error", required = false) String error) {
        model.addAttribute("docs", consentimientoRepo.findAll());
        model.addAttribute("ok", ok);
        model.addAttribute("error", error);
        return "certificaciones/consentimientos";
    }

    @PostMapping("/certificaciones/consentimientos")
    public String agregarConsentimiento(@RequestParam("nombre") String nombre,
                                        @RequestParam("archivo") MultipartFile archivo) {
        try {
            if (nombre == null || nombre.trim().isEmpty()) {
                return "redirect:/certificaciones/consentimientos?error=Nombre+requerido";
            }
            if (archivo == null || archivo.isEmpty()) {
                return "redirect:/certificaciones/consentimientos?error=Archivo+requerido";
            }

            consentimientoStorageService.crear(nombre, archivo);
            return "redirect:/certificaciones/consentimientos?ok=Documento+agregado";
        } catch (Exception e) {
            log.error("Error al agregar consentimiento informado", e);
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+guardar";
        }
    }

    @PostMapping("/certificaciones/consentimientos/{id}/editar")
    public String editarConsentimiento(@PathVariable("id") Long id,
                                       @RequestParam("nombre") String nombre,
                                       @RequestParam(value = "archivo", required = false) MultipartFile archivo) {
        try {
            consentimientoStorageService.editar(id, nombre, archivo);
            return "redirect:/certificaciones/consentimientos?ok=Documento+actualizado";
        } catch (Exception e) {
            log.error("Error al editar consentimiento informado con id {}", id, e);
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+actualizar";
        }
    }

    @GetMapping("/certificaciones/consentimientos/{id}/descargar")
    public ResponseEntity<byte[]> descargarConsentimiento(@PathVariable("id") Long id) {
        try {
            ConsentimientoInformado doc = consentimientoRepo.findById(id).orElse(null);
            if (doc == null) {
                return ResponseEntity.notFound().build();
            }

            String filename = (doc.getOriginalFilename() != null && !doc.getOriginalFilename().isBlank())
                    ? doc.getOriginalFilename()
                    : "consentimiento.pdf";

            MediaType mediaType;
            try {
                mediaType = MediaType.parseMediaType(doc.getContentType());
            } catch (Exception e) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            byte[] bytes = consentimientoStorageService.descargar(doc);

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(bytes);

        } catch (Exception e) {
            log.error("Error al descargar consentimiento informado con id {}", id, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/certificaciones/consentimientos/{id}/eliminar")
    public String eliminarConsentimiento(@PathVariable("id") Long id) {
        try {
            consentimientoStorageService.eliminar(id);
            return "redirect:/certificaciones/consentimientos?ok=Documento+eliminado";
        } catch (Exception e) {
            log.error("Error al eliminar consentimiento informado con id {}", id, e);
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+eliminar";
        }
    }

    @PostMapping("/certificaciones/buena-salud/pdf")
    public void generarPdfBuenaSalud(
            @RequestParam("doctorNombre") String doctorNombre,
            @RequestParam("doctorColegiado") String doctorColegiado,
            @RequestParam("doctorUniversidad") String doctorUniversidad,
            @RequestParam("ubicacion") String ubicacion,
            @RequestParam("pacienteNombre") String pacienteNombre,
            @RequestParam("pacienteEdad") String pacienteEdad,
            @RequestParam("pacienteDpi") String pacienteDpi,
            @RequestParam("pa") String pa,
            @RequestParam("fc") String fc,
            @RequestParam("fr") String fr,
            @RequestParam("so2") String so2,
            @RequestParam("to") String to,
            HttpServletResponse response
    ) throws IOException {

        String doctorNombreSafe = safe(doctorNombre);
        String doctorColegiadoSafe = safe(doctorColegiado);
        String doctorUniversidadSafe = safe(doctorUniversidad);
        String ubicacionSafe = safe(ubicacion);
        String pacienteNombreSafe = safe(pacienteNombre);
        String pacienteEdadSafe = safe(pacienteEdad);
        String pacienteDpiSafe = safe(pacienteDpi);
        String paSafe = safe(pa);
        String fcSafe = safe(fc);
        String frSafe = safe(fr);
        String so2Safe = safe(so2);
        String toSafe = safe(to);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 56f, 56f, 72f, 64f);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 15, Font.BOLD);
            Font fontSubtitulo = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            Font fontTexto = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);
            Font fontTextoBold = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            Font fontSmall = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, BaseColor.DARK_GRAY);

            Paragraph titulo = new Paragraph("CERTIFICADO DE BUENA SALUD", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(18f);
            document.add(titulo);

            String fechaEmision = LocalDate.now().format(fechaFormatoLargo());

            Paragraph fecha = new Paragraph(ubicacionSafe + ", " + fechaEmision, fontTexto);
            fecha.setAlignment(Element.ALIGN_RIGHT);
            fecha.setSpacingAfter(20f);
            document.add(fecha);

            Paragraph saludo = new Paragraph("A QUIEN INTERESE:", fontSubtitulo);
            saludo.setSpacingAfter(16f);
            document.add(saludo);

            Paragraph cuerpo = new Paragraph(
                    "Por este medio hago constar que yo, " + doctorNombreSafe
                            + ", colegiado No. " + doctorColegiadoSafe
                            + ", egresado de " + doctorUniversidadSafe
                            + ", he evaluado al paciente " + pacienteNombreSafe
                            + ", de " + pacienteEdadSafe + " años de edad, identificado con DPI "
                            + pacienteDpiSafe + ".",
                    fontTexto
            );
            cuerpo.setAlignment(Element.ALIGN_JUSTIFIED);
            cuerpo.setLeading(0f, 1.45f);
            cuerpo.setSpacingAfter(14f);
            document.add(cuerpo);

            Paragraph conclusion = new Paragraph(
                    "Luego de realizar la evaluación clínica correspondiente y revisar sus signos vitales, "
                            + "se concluye que al momento del examen se encuentra en buen estado general de salud, "
                            + "sin evidencia clínica aparente que contraindique sus actividades habituales.",
                    fontTexto
            );
            conclusion.setAlignment(Element.ALIGN_JUSTIFIED);
            conclusion.setLeading(0f, 1.45f);
            conclusion.setSpacingAfter(18f);
            document.add(conclusion);

            Paragraph subtituloSignos = new Paragraph("Signos vitales", fontSubtitulo);
            subtituloSignos.setSpacingAfter(10f);
            document.add(subtituloSignos);

            PdfPTable tabla = new PdfPTable(5);
            tabla.setWidthPercentage(100f);
            tabla.setWidths(new float[]{2.1f, 1.4f, 1.4f, 1.4f, 1.4f});
            tabla.setSpacingAfter(20f);

            agregarCeldaHeader(tabla, "P/A", fontTextoBold);
            agregarCeldaHeader(tabla, "F.C.", fontTextoBold);
            agregarCeldaHeader(tabla, "F.R.", fontTextoBold);
            agregarCeldaHeader(tabla, "SO2", fontTextoBold);
            agregarCeldaHeader(tabla, "T°", fontTextoBold);

            agregarCeldaValor(tabla, paSafe, fontTexto);
            agregarCeldaValor(tabla, fcSafe, fontTexto);
            agregarCeldaValor(tabla, frSafe, fontTexto);
            agregarCeldaValor(tabla, so2Safe, fontTexto);
            agregarCeldaValor(tabla, toSafe, fontTexto);

            document.add(tabla);

            Paragraph nota = new Paragraph(
                    "Y para los usos legales y administrativos que al interesado convengan, "
                            + "extiendo, firmo y sello la presente constancia.",
                    fontTexto
            );
            nota.setAlignment(Element.ALIGN_JUSTIFIED);
            nota.setLeading(0f, 1.45f);
            nota.setSpacingAfter(42f);
            document.add(nota);

            agregarFirmaDoctor(document, doctorNombreSafe, doctorColegiadoSafe, doctorUniversidadSafe, fontTexto, fontTextoBold);

            Paragraph pie = new Paragraph("Documento generado desde MEDIDENT - Multimédica Quiché", fontSmall);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
            escribirPdfEnRespuesta(response, baos.toByteArray(), "certificado_buena_salud.pdf");

        } catch (Exception e) {
            if (document.isOpen()) {
                document.close();
            }
            log.error("Error al generar PDF de buena salud", e);
            escribirErrorPdf(response, "No se pudo generar el PDF de buena salud.");
        }
    }

    @PostMapping("/certificaciones/visita-medica/pdf")
    public void generarPdfVisitaMedica(
            @RequestParam("doctorNombre") String doctorNombre,
            @RequestParam("doctorColegiado") String doctorColegiado,
            @RequestParam("doctorUniversidad") String doctorUniversidad,
            @RequestParam("ubicacion") String ubicacion,
            @RequestParam("pacienteNombre") String pacienteNombre,
            @RequestParam("pacienteEdad") String pacienteEdad,
            @RequestParam("pacienteDpi") String pacienteDpi,
            @RequestParam("motivoVisita") String motivoVisita,
            HttpServletResponse response
    ) throws IOException {

        String doctorNombreSafe = safe(doctorNombre);
        String doctorColegiadoSafe = safe(doctorColegiado);
        String doctorUniversidadSafe = safe(doctorUniversidad);
        String ubicacionSafe = safe(ubicacion);
        String pacienteNombreSafe = safe(pacienteNombre);
        String pacienteEdadSafe = safe(pacienteEdad);
        String pacienteDpiSafe = safe(pacienteDpi);
        String motivoVisitaSafe = safe(motivoVisita);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 56f, 56f, 72f, 64f);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 15, Font.BOLD);
            Font fontSubtitulo = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            Font fontTexto = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);
            Font fontTextoBold = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            Font fontSmall = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, BaseColor.DARK_GRAY);

            Paragraph titulo = new Paragraph("CONSTANCIA DE VISITA MEDICA", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(18f);
            document.add(titulo);

            String fechaEmision = LocalDate.now().format(fechaFormatoLargo());

            Paragraph fecha = new Paragraph(ubicacionSafe + ", " + fechaEmision, fontTexto);
            fecha.setAlignment(Element.ALIGN_RIGHT);
            fecha.setSpacingAfter(20f);
            document.add(fecha);

            Paragraph saludo = new Paragraph("A QUIEN INTERESE:", fontSubtitulo);
            saludo.setSpacingAfter(16f);
            document.add(saludo);

            Paragraph cuerpo = new Paragraph(
                    "Por este medio hago constar que yo, " + doctorNombreSafe
                            + ", colegiado No. " + doctorColegiadoSafe
                            + ", egresado de " + doctorUniversidadSafe
                            + ", atendí al paciente " + pacienteNombreSafe
                            + ", de " + pacienteEdadSafe + " años de edad, identificado con DPI "
                            + pacienteDpiSafe + ", quien acudió a evaluación médica en esta fecha.",
                    fontTexto
            );
            cuerpo.setAlignment(Element.ALIGN_JUSTIFIED);
            cuerpo.setLeading(0f, 1.45f);
            cuerpo.setSpacingAfter(16f);
            document.add(cuerpo);

            Paragraph motivoTitulo = new Paragraph("Motivo de la visita", fontSubtitulo);
            motivoTitulo.setSpacingAfter(10f);
            document.add(motivoTitulo);

            PdfPTable tablaMotivo = new PdfPTable(1);
            tablaMotivo.setWidthPercentage(100f);
            tablaMotivo.setSpacingAfter(18f);

            PdfPCell motivoCell = new PdfPCell(new Phrase(motivoVisitaSafe, fontTexto));
            motivoCell.setPaddingTop(12f);
            motivoCell.setPaddingBottom(12f);
            motivoCell.setPaddingLeft(12f);
            motivoCell.setPaddingRight(12f);
            motivoCell.setBorderColor(new BaseColor(180, 190, 205));
            motivoCell.setLeading(0f, 1.35f);
            motivoCell.setHorizontalAlignment(Element.ALIGN_JUSTIFIED);
            tablaMotivo.addCell(motivoCell);

            document.add(tablaMotivo);

            Paragraph conclusion = new Paragraph(
                    "Y para los usos legales y administrativos que al interesado convengan, "
                            + "se extiende la presente constancia de visita médica.",
                    fontTexto
            );
            conclusion.setAlignment(Element.ALIGN_JUSTIFIED);
            conclusion.setLeading(0f, 1.45f);
            conclusion.setSpacingAfter(42f);
            document.add(conclusion);

            agregarFirmaDoctor(document, doctorNombreSafe, doctorColegiadoSafe, doctorUniversidadSafe, fontTexto, fontTextoBold);

            Paragraph pie = new Paragraph("Documento generado desde MEDIDENT - Multimédica Quiché", fontSmall);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
            escribirPdfEnRespuesta(response, baos.toByteArray(), "constancia_visita_medica.pdf");

        } catch (Exception e) {
            if (document.isOpen()) {
                document.close();
            }
            log.error("Error al generar PDF de visita medica", e);
            escribirErrorPdf(response, "No se pudo generar el PDF de visita medica.");
        }
    }

    private void agregarFirmaDoctor(Document document,
                                    String doctorNombre,
                                    String doctorColegiado,
                                    String doctorUniversidad,
                                    Font fontTexto,
                                    Font fontTextoBold) throws Exception {

        Paragraph firmaLinea = new Paragraph("__________________________________", fontTexto);
        firmaLinea.setAlignment(Element.ALIGN_CENTER);
        firmaLinea.setSpacingAfter(6f);
        document.add(firmaLinea);

        Paragraph firmaDoctor = new Paragraph(doctorNombre, fontTextoBold);
        firmaDoctor.setAlignment(Element.ALIGN_CENTER);
        firmaDoctor.setSpacingAfter(4f);
        document.add(firmaDoctor);

        Paragraph firmaDetalle = new Paragraph(
                "Médico y Cirujano\nColegiado No. " + doctorColegiado + "\n" + doctorUniversidad,
                fontTexto
        );
        firmaDetalle.setAlignment(Element.ALIGN_CENTER);
        firmaDetalle.setLeading(0f, 1.35f);
        firmaDetalle.setSpacingAfter(18f);
        document.add(firmaDetalle);
    }

    private void agregarCeldaHeader(PdfPTable tabla, String texto, Font font) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, font));
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setBackgroundColor(new BaseColor(230, 238, 248));
        celda.setBorderColor(new BaseColor(180, 190, 205));
        celda.setPaddingTop(8f);
        celda.setPaddingBottom(8f);
        tabla.addCell(celda);
    }

    private void agregarCeldaValor(PdfPTable tabla, String texto, Font font) {
        PdfPCell celda = new PdfPCell(new Phrase(safe(texto), font));
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setBorderColor(new BaseColor(180, 190, 205));
        celda.setPaddingTop(10f);
        celda.setPaddingBottom(10f);
        tabla.addCell(celda);
    }

    private void escribirPdfEnRespuesta(HttpServletResponse response, byte[] pdfBytes, String nombreArchivo) throws IOException {
        response.reset();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=" + nombreArchivo);
        response.setContentLength(pdfBytes.length);
        response.getOutputStream().write(pdfBytes);
        response.getOutputStream().flush();
    }

    private void escribirErrorPdf(HttpServletResponse response, String mensaje) throws IOException {
        response.reset();
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(mensaje);
        response.getWriter().flush();
    }

    private DateTimeFormatter fechaFormatoLargo() {
        return DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", new Locale("es", "GT"));
    }

    private String safe(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
