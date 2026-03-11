package com.medident.medident.controllers;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Receta;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.PacienteRepository;
import com.medident.medident.repositories.RecetaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
public class RecetaController {

    private final RecetaRepository recetaRepository;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;

    public RecetaController(RecetaRepository recetaRepository,
                            PacienteRepository pacienteRepository,
                            UsuarioRepository usuarioRepository) {
        this.recetaRepository = recetaRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ===== FORMULARIO DESDE PACIENTE (PACIENTE REGISTRADO) =====

    @GetMapping("/pacientes/{id}/recetas/nueva")
    public String nuevaReceta(@PathVariable Long id, Model model) {

        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        Receta receta = new Receta();
        receta.setPaciente(paciente);
        receta.setFechaCreacion(LocalDate.now());

        model.addAttribute("paciente", paciente);
        model.addAttribute("receta", receta);
        model.addAttribute("modoLibre", false); // viene desde paciente

        return "recetas/nueva";
    }

    // ===== FORMULARIO DESDE INICIO (PACIENTE NO REGISTRADO / LIBRE) =====

    @GetMapping("/recetas/nueva")
    public String nuevaRecetaLibre(Model model) {

        Receta receta = new Receta();
        receta.setFechaCreacion(LocalDate.now());

        // en este modo no hay paciente ligado en BD
        model.addAttribute("paciente", null);
        model.addAttribute("receta", receta);
        model.addAttribute("modoLibre", true); // viene desde inicio

        return "recetas/nueva";
    }

    // ===== GUARDAR RECETA NORMAL (PACIENTE REGISTRADO, SE GUARDA EN BD) =====

    @PostMapping("/pacientes/{id}/recetas")
    public String guardarReceta(@PathVariable Long id,
                                @RequestParam("contenido") String contenido,
                                @RequestParam(name = "proximaCita", required = false) String proximaCitaStr) {

        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Paciente no encontrado"));

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        Usuario doctor = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Doctor no encontrado"));

        Receta receta = new Receta();
        receta.setPaciente(paciente);
        receta.setDoctor(doctor);
        receta.setContenido(contenido);
        receta.setFechaCreacion(LocalDate.now());

        if (proximaCitaStr != null && !proximaCitaStr.isBlank()) {
            receta.setProximaCita(LocalDate.parse(proximaCitaStr));
        }

        receta = recetaRepository.save(receta);

        // Después de guardar, abrimos directamente el PDF
        return "redirect:/recetas/" + receta.getId() + "/pdf";
    }

    // ===== "RECETA RÁPIDA" DESDE INICIO (NO SE GUARDA EN BD, SOLO PDF) =====

    @PostMapping("/recetas/libre")
    public void generarRecetaLibre(@RequestParam("nombrePaciente") String nombrePaciente,
                                   @RequestParam("contenido") String contenido,
                                   @RequestParam(name = "proximaCita", required = false) String proximaCitaStr,
                                   HttpServletResponse response)
            throws IOException, DocumentException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        Usuario doctor = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Doctor no encontrado"));

        LocalDate fechaCreacion = LocalDate.now();
        LocalDate proximaCita = null;

        if (proximaCitaStr != null && !proximaCitaStr.isBlank()) {
            proximaCita = LocalDate.parse(proximaCitaStr);
        }

        // Generamos el PDF al vuelo sin guardar en BD
        generarPdfReceta(response, nombrePaciente, contenido, fechaCreacion, proximaCita);
    }

    // ===== PDF PARA RECETA GUARDADA EN BD =====

    @GetMapping("/recetas/{id}/pdf")
    public void verPdf(@PathVariable Long id, HttpServletResponse response)
            throws IOException, DocumentException {

        Receta receta = recetaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Receta no encontrada"));

        String nombrePaciente = receta.getPaciente().getNombres() + " " + receta.getPaciente().getApellidos();
        LocalDate fecha = receta.getFechaCreacion();
        LocalDate proxima = receta.getProximaCita();

        generarPdfReceta(response, nombrePaciente, receta.getContenido(), fecha, proxima);
    }

    // ===== MÉTODO COMÚN PARA GENERAR EL PDF (REUTILIZADO) =====

    private void generarPdfReceta(HttpServletResponse response,
                                  String nombrePaciente,
                                  String contenido,
                                  LocalDate fecha,
                                  LocalDate proximaCita)
            throws IOException, DocumentException {

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=receta.pdf");

        Document document = new Document(PageSize.LETTER, 50, 50, 50, 60);
        PdfWriter.getInstance(document, response.getOutputStream());
        document.open();

        Font tituloFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
        Font subTituloFont = new Font(Font.FontFamily.HELVETICA, 12, Font.NORMAL);
        Font normalFont = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);
        Font boldFont = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
        Font footerFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);

        // ENCABEZADO
        Paragraph p = new Paragraph("ORTOCLINIK", tituloFont);
        p.setAlignment(Element.ALIGN_CENTER);
        document.add(p);

        Paragraph pDoc = new Paragraph("Dr. Byron Leonel López Maldonado", subTituloFont);
        pDoc.setAlignment(Element.ALIGN_CENTER);
        document.add(pDoc);

        Paragraph pContacto = new Paragraph("Cel: 502 5337-7663    e-mail: drbloma@yahoo.com", subTituloFont);
        pContacto.setAlignment(Element.ALIGN_CENTER);
        document.add(pContacto);

        document.add(Chunk.NEWLINE);

        Paragraph pServ = new Paragraph(
                "Cirugía de trauma, tratamiento de fracturas, lesiones musculares, esqueléticas y deportivas, " +
                        "cirugía artroscópica, reemplazos articulares. SERVICIO PERSONALIZADO Y ESPECIALIZADO.",
                new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL)
        );
        pServ.setAlignment(Element.ALIGN_JUSTIFIED);
        document.add(pServ);

        document.add(Chunk.NEWLINE);

        // FECHA
        DateTimeFormatter mesFormatter = DateTimeFormatter.ofPattern("MMMM", new Locale("es", "ES"));
        String lineaFecha = String.format("GUATEMALA, %d DE %s DE %d",
                fecha.getDayOfMonth(),
                mesFormatter.format(fecha).toUpperCase(),
                fecha.getYear());

        Paragraph pFecha = new Paragraph(lineaFecha, normalFont);
        document.add(pFecha);

        // PACIENTE
        Paragraph pPaciente = new Paragraph("PACIENTE: " + nombrePaciente, normalFont);
        pPaciente.setSpacingBefore(8);
        document.add(pPaciente);

        document.add(Chunk.NEWLINE);

        // CUERPO RECETA
        Paragraph pRp = new Paragraph("Rp.", boldFont);
        pRp.setSpacingAfter(6);
        document.add(pRp);

        Paragraph pContenido = new Paragraph(contenido, normalFont);
        pContenido.setLeading(16f);
        document.add(pContenido);

        document.add(Chunk.NEWLINE);
        document.add(Chunk.NEWLINE);

        // PIE: PROXIMA CITA + FIRMA
        PdfPTable footerTable = new PdfPTable(2);
        footerTable.setWidthPercentage(100);
        footerTable.setWidths(new float[]{1f, 1f});

        // Proxima cita
        PdfPCell citaCell = new PdfPCell();
        citaCell.setBorder(Rectangle.NO_BORDER);

        citaCell.addElement(new Paragraph("PRÓXIMA CITA:", boldFont));

        if (proximaCita != null) {
            String fechaProxima = proximaCita.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            citaCell.addElement(new Paragraph(fechaProxima, normalFont));
        } else {
            citaCell.addElement(new Paragraph("__________________", normalFont));
        }

        footerTable.addCell(citaCell);

        // Firma
        PdfPCell firmaCell = new PdfPCell();
        firmaCell.setBorder(Rectangle.NO_BORDER);
        firmaCell.setHorizontalAlignment(Element.ALIGN_CENTER);

        firmaCell.addElement(new Paragraph("Firma:", normalFont));
        firmaCell.addElement(new Paragraph(" ", normalFont));
        firmaCell.addElement(new Paragraph("______________________________", normalFont));

        footerTable.addCell(firmaCell);

        document.add(footerTable);

        document.add(Chunk.NEWLINE);

        Paragraph aviso = new Paragraph("FAVOR NO CAMBIAR ESTA RECETA", footerFont);
        aviso.setAlignment(Element.ALIGN_CENTER);
        document.add(aviso);

        document.close();
    }
}
