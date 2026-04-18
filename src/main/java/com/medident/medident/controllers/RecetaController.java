package com.medident.medident.controllers;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.Doctor;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Receta;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.DoctorRepository;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.RecetaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
public class RecetaController {

    private static final float MM_TO_POINTS = 72f / 25.4f;
    private static final Locale LOCALE_GT = new Locale("es", "GT");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", LOCALE_GT);
    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final RecetaRepository recetaRepository;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final DoctorRepository doctorRepository;

    public RecetaController(RecetaRepository recetaRepository,
                            PacienteRepository pacienteRepository,
                            UsuarioRepository usuarioRepository,
                            DoctorRepository doctorRepository) {
        this.recetaRepository = recetaRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.doctorRepository = doctorRepository;
    }

    @GetMapping("/recetas")
    public String recetasInicio(Model model) {
        model.addAttribute("hoy", LocalDate.now());
        return "recetas/index";
    }

    @GetMapping("/recetas/nueva")
    public String nuevaRecetaLibre(@RequestParam(value = "paciente", required = false) String pacienteSugerido,
                                   Model model) {
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("pacienteSugerido", trimToEmpty(pacienteSugerido));
        return "recetas/nueva";
    }

    @GetMapping("/pacientes/{id}/recetas/nueva")
    public String nuevaRecetaDesdePaciente(@PathVariable Long id) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        String nombrePaciente = trimToEmpty(paciente.getNombres() + " " + paciente.getApellidos());
        String encoded = UriUtils.encodeQueryParam(nombrePaciente, StandardCharsets.UTF_8);
        return "redirect:/recetas/nueva?paciente=" + encoded;
    }

    @PostMapping("/recetas/libre")
    public void generarRecetaLibre(@RequestParam(value = "doctorId", required = false) Long doctorId,
                                   @RequestParam(value = "doctorNombre", required = false) String doctorNombreManual,
                                   @RequestParam("nombrePaciente") String nombrePaciente,
                                   @RequestParam(value = "edadPaciente", required = false) String edadPaciente,
                                   @RequestParam(value = "documentoPaciente", required = false) String documentoPaciente,
                                   @RequestParam("diagnostico") String diagnostico,
                                   @RequestParam("indicaciones") String indicaciones,
                                   @RequestParam(value = "observaciones", required = false) String observaciones,
                                   @RequestParam(value = "proximaCita", required = false) String proximaCitaStr,
                                   HttpServletResponse response)
            throws IOException, DocumentException {

        LocalDate proximaCita = parseLocalDateOrNull(proximaCitaStr);
        LocalDate fechaEmision = LocalDate.now();

        DoctorProfile doctorProfile;
        String doctorManual = safe(doctorNombreManual);
        if (!doctorManual.isBlank()) {
            doctorProfile = new DoctorProfile(doctorManual, "", "", "");
        } else if (doctorId != null) {
            Doctor doctor = doctorRepository.findById(doctorId)
                    .filter(Doctor::isActivo)
                    .orElseThrow(() -> new RuntimeException("Doctor no encontrado o inactivo"));
            doctorProfile = new DoctorProfile(
                    safe(doctor.getNombre()),
                    safe(doctor.getEspecialidad()),
                    safe(doctor.getColegiado()),
                    safe(doctor.getClinica())
            );
        } else {
            throw new RuntimeException("Debes ingresar el nombre del doctor");
        }

        generarPdfReceta(
                response,
                doctorProfile,
                safe(nombrePaciente),
                safe(edadPaciente),
                safe(documentoPaciente),
                safe(diagnostico),
                safe(indicaciones),
                safe(observaciones),
                fechaEmision,
                proximaCita
        );
    }

    @PostMapping("/pacientes/{id}/recetas")
    public String guardarReceta(@PathVariable Long id,
                                @RequestParam("contenido") String contenido,
                                @RequestParam(name = "proximaCita", required = false) String proximaCitaStr) {

        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        String username = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        Usuario doctor = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Doctor no encontrado"));

        Receta receta = new Receta();
        receta.setPaciente(paciente);
        receta.setDoctor(doctor);
        receta.setContenido(contenido);
        receta.setFechaCreacion(LocalDate.now());
        receta.setProximaCita(parseLocalDateOrNull(proximaCitaStr));

        receta = recetaRepository.save(receta);
        return "redirect:/recetas/" + receta.getId() + "/pdf";
    }

    @GetMapping("/recetas/{id}/pdf")
    public void verPdf(@PathVariable Long id, HttpServletResponse response)
            throws IOException, DocumentException {

        Receta receta = recetaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Receta no encontrada"));

        String nombrePaciente = safe(receta.getPaciente().getNombres() + " " + receta.getPaciente().getApellidos());
        String nombreDoctor = receta.getDoctor() != null ? safe(receta.getDoctor().getNombreCompleto()) : "Doctor";

        DoctorProfile doctorProfile = new DoctorProfile(nombreDoctor, "", "", "");

        generarPdfReceta(
                response,
                doctorProfile,
                nombrePaciente,
                "",
                "",
                "",
                safe(receta.getContenido()),
                "",
                receta.getFechaCreacion() != null ? receta.getFechaCreacion() : LocalDate.now(),
                receta.getProximaCita()
        );
    }

    private void generarPdfReceta(HttpServletResponse response,
                                  DoctorProfile doctor,
                                  String nombrePaciente,
                                  String edadPaciente,
                                  String documentoPaciente,
                                  String diagnostico,
                                  String indicaciones,
                                  String observaciones,
                                  LocalDate fechaEmision,
                                  LocalDate proximaCita)
            throws IOException, DocumentException {

        String filename = "Receta - " + sanitizeFilenamePart(nombrePaciente) + " - " + FECHA_CORTA.format(fechaEmision) + ".pdf";
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");

        response.reset();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "inline; filename=\"receta-medica.pdf\"; filename*=UTF-8''" + encodedFilename);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, 52f, 52f, 58f, 52f);
        PdfWriter writer = PdfWriter.getInstance(document, baos);

        document.open();
        dibujarMarco(writer, document);
        agregarLogo(document);
        document.add(Chunk.NEWLINE);

        Font tituloFont = new Font(Font.FontFamily.HELVETICA, 16f, Font.BOLD, PdfEstiloInstitucional.COLOR_BANNER);
        Font textoFont = PdfEstiloInstitucional.normal(11);
        Font textoBold = PdfEstiloInstitucional.negrita(11);
        Font seccionFont = new Font(Font.FontFamily.HELVETICA, 11f, Font.BOLD, PdfEstiloInstitucional.COLOR_HEADER_TABLA);
        Font footerFont = PdfEstiloInstitucional.subtitulo(9);

        Paragraph titulo = new Paragraph("RECETA MEDICA", tituloFont);
        titulo.setAlignment(Element.ALIGN_CENTER);
        titulo.setSpacingAfter(8f);
        document.add(titulo);

        Paragraph fecha = new Paragraph("Fecha de emision: " + FECHA_LARGA.format(fechaEmision), textoFont);
        fecha.setAlignment(Element.ALIGN_RIGHT);
        fecha.setSpacingAfter(8f);
        document.add(fecha);

        PdfPTable datosPaciente = new PdfPTable(2);
        datosPaciente.setWidthPercentage(100f);
        datosPaciente.setWidths(new float[]{1f, 1f});
        datosPaciente.setSpacingAfter(8f);
        datosPaciente.addCell(infoCell("Paciente", nombrePaciente, textoBold, textoFont));
        datosPaciente.addCell(infoCell("Documento", fallback(documentoPaciente), textoBold, textoFont));
        datosPaciente.addCell(infoCell("Edad", fallback(edadPaciente), textoBold, textoFont));
        datosPaciente.addCell(infoCell("Proxima cita", proximaCita != null
                ? proximaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                : "Sin definir", textoBold, textoFont));
        document.add(datosPaciente);

        document.add(bloqueSeccion("Diagnostico", fallback(diagnostico), seccionFont, textoFont));
        document.add(Chunk.NEWLINE);
        document.add(bloqueSeccion("Prescripcion e indicaciones", fallback(indicaciones), seccionFont, textoFont));

        if (!observaciones.isBlank()) {
            document.add(Chunk.NEWLINE);
            document.add(bloqueSeccion("Observaciones", observaciones, seccionFont, textoFont));
        }
        document.add(bloqueFirma(doctor, textoFont, textoBold));

        Paragraph footer = new Paragraph("Documento generado desde Multimedica Quiche", footerFont);
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);

        document.close();

        byte[] pdf = baos.toByteArray();
        response.setContentLength(pdf.length);
        response.getOutputStream().write(pdf);
        response.getOutputStream().flush();
    }

    private PdfPCell infoCell(String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setPaddingTop(8f);
        cell.setPaddingBottom(8f);
        cell.setPaddingLeft(10f);
        cell.setPaddingRight(10f);
        cell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);

        Paragraph pLabel = new Paragraph(label, labelFont);
        pLabel.setSpacingAfter(3f);
        cell.addElement(pLabel);
        cell.addElement(new Paragraph(value, valueFont));

        return cell;
    }

    private PdfPTable bloqueSeccion(String titulo, String contenido, Font tituloFont, Font contenidoFont) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100f);

        PdfPCell tituloCell = new PdfPCell(new Phrase(titulo, tituloFont));
        tituloCell.setPadding(8f);
        tituloCell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        tituloCell.setBackgroundColor(PdfEstiloInstitucional.COLOR_LABEL_INFO);
        table.addCell(tituloCell);

        PdfPCell contenidoCell = new PdfPCell(new Phrase(contenido, contenidoFont));
        contenidoCell.setPaddingTop(8f);
        contenidoCell.setPaddingBottom(9f);
        contenidoCell.setPaddingLeft(10f);
        contenidoCell.setPaddingRight(10f);
        contenidoCell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        contenidoCell.setLeading(0f, 1.35f);
        table.addCell(contenidoCell);

        return table;
    }

    private PdfPTable bloqueFirma(DoctorProfile doctor, Font textoFont, Font textoBold) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100f);
        table.setSpacingBefore(4f);
        table.setSpacingAfter(12f);

        Font tituloFirmaFont = new Font(Font.FontFamily.HELVETICA, 10.5f, Font.BOLD, PdfEstiloInstitucional.COLOR_HEADER_TABLA);

        PdfPCell tituloCell = new PdfPCell(new Phrase("Firma y sello del medico", tituloFirmaFont));
        tituloCell.setBorder(Rectangle.NO_BORDER);
        tituloCell.setPaddingBottom(4f);
        table.addCell(tituloCell);

        PdfPCell espacioLibre = new PdfPCell(new Phrase(" "));
        espacioLibre.setBorder(Rectangle.NO_BORDER);
        espacioLibre.setMinimumHeight(38f);
        table.addCell(espacioLibre);

        PdfPCell lineaCell = new PdfPCell(new Phrase("______________________________________________", textoFont));
        lineaCell.setBorder(Rectangle.NO_BORDER);
        lineaCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        lineaCell.setPaddingTop(10f);
        table.addCell(lineaCell);

        PdfPCell nombreCell = new PdfPCell(new Phrase(doctor.nombre(), textoBold));
        nombreCell.setBorder(Rectangle.NO_BORDER);
        nombreCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        nombreCell.setPaddingTop(2f);
        table.addCell(nombreCell);

        StringBuilder detalle = new StringBuilder();
        if (!doctor.especialidad().isBlank()) {
            detalle.append(doctor.especialidad());
        }
        if (!doctor.colegiado().isBlank()) {
            if (!detalle.isEmpty()) {
                detalle.append(" | ");
            }
            detalle.append("Colegiado ").append(doctor.colegiado());
        }
        if (!doctor.clinica().isBlank()) {
            if (!detalle.isEmpty()) {
                detalle.append(" | ");
            }
            detalle.append(doctor.clinica());
        }

        PdfPCell detalleCell = new PdfPCell(new Phrase(detalle.isEmpty() ? "Multimedica Quiche" : detalle.toString(), textoFont));
        detalleCell.setBorder(Rectangle.NO_BORDER);
        detalleCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        detalleCell.setPaddingTop(1f);
        table.addCell(detalleCell);

        return table;
    }

    private void dibujarMarco(PdfWriter writer, Document document) {
        PdfContentByte canvas = writer.getDirectContent();
        canvas.saveState();
        canvas.setColorStroke(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        canvas.setLineWidth(0.25f * MM_TO_POINTS);

        float padding = 14f;
        Rectangle page = document.getPageSize();
        canvas.rectangle(
                page.getLeft() + padding,
                page.getBottom() + padding,
                page.getWidth() - (padding * 2f),
                page.getHeight() - (padding * 2f)
        );
        canvas.stroke();
        canvas.restoreState();
    }

    private void agregarLogo(Document document) throws IOException, DocumentException {
        boolean agregado = intentarAgregarLogo(document, "/static/img/logo-multimedica-quiche.webp");
        if (!agregado) {
            intentarAgregarLogo(document, "/static/img/logo-multimedica-quiche.png");
        }
    }

    private boolean intentarAgregarLogo(Document document, String classpath) {
        try (InputStream logoStream = getClass().getResourceAsStream(classpath)) {
            if (logoStream == null) {
                return false;
            }

            Image logo = Image.getInstance(logoStream.readAllBytes());
            logo.scaleToFit(170f, 62f);
            logo.setAlignment(Element.ALIGN_CENTER);
            document.add(logo);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private LocalDate parseLocalDateOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return LocalDate.parse(raw);
    }

    private String fallback(String value) {
        String clean = safe(value);
        return clean.isBlank() ? "-" : clean;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String sanitizeFilenamePart(String value) {
        String clean = safe(value).replaceAll("[\\\\/:*?\"<>|]", " ");
        clean = clean.replaceAll("\\s+", " ").trim();
        return clean.isBlank() ? "Paciente" : clean;
    }

    private record DoctorProfile(String nombre, String especialidad, String colegiado, String clinica) {
    }
}
