package com.medident.medident.controllers;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPageEventHelper;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.ConsentimientoInformado;
import com.medident.medident.repositories.ConsentimientoInformadoRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Controller
public class CertificacionController {

    private final ConsentimientoInformadoRepository consentimientoRepo;

    public CertificacionController(ConsentimientoInformadoRepository consentimientoRepo) {
        this.consentimientoRepo = consentimientoRepo;
    }

    @GetMapping("/certificaciones")
    public String verCertificaciones(Model model) {
        return "certificaciones/lista";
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

    // ==============================
    // ✅ CONSENTIMIENTOS INFORMADOS
    // ==============================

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

            String safeNombre = nombre.trim();
            String filename = (archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "documento");
            String contentType = (archivo.getContentType() != null ? archivo.getContentType() : "application/octet-stream");

            ConsentimientoInformado doc = new ConsentimientoInformado(
                    safeNombre,
                    filename,
                    contentType,
                    archivo.getBytes()
            );
            consentimientoRepo.save(doc);

            return "redirect:/certificaciones/consentimientos?ok=Documento+agregado";
        } catch (Exception e) {
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+guardar";
        }
    }

    @PostMapping("/certificaciones/consentimientos/{id}/editar")
    public String editarConsentimiento(@PathVariable("id") Long id,
                                       @RequestParam("nombre") String nombre,
                                       @RequestParam(value = "archivo", required = false) MultipartFile archivo) {
        try {
            ConsentimientoInformado doc = consentimientoRepo.findById(id).orElse(null);
            if (doc == null) return "redirect:/certificaciones/consentimientos?error=Documento+no+encontrado";

            if (nombre == null || nombre.trim().isEmpty()) {
                return "redirect:/certificaciones/consentimientos?error=Nombre+requerido";
            }

            doc.setNombre(nombre.trim());

            if (archivo != null && !archivo.isEmpty()) {
                doc.setOriginalFilename(archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "documento");
                doc.setContentType(archivo.getContentType() != null ? archivo.getContentType() : "application/octet-stream");
                doc.setData(archivo.getBytes());
            }

            consentimientoRepo.save(doc);
            return "redirect:/certificaciones/consentimientos?ok=Documento+actualizado";
        } catch (Exception e) {
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+actualizar";
        }
    }

    @GetMapping("/certificaciones/consentimientos/{id}/descargar")
    public ResponseEntity<byte[]> descargarConsentimiento(@PathVariable("id") Long id) {
        ConsentimientoInformado doc = consentimientoRepo.findById(id).orElse(null);
        if (doc == null) return ResponseEntity.notFound().build();

        String filename = (doc.getOriginalFilename() != null && !doc.getOriginalFilename().isBlank())
                ? doc.getOriginalFilename()
                : "consentimiento.pdf";

        MediaType mt;
        try {
            mt = MediaType.parseMediaType(doc.getContentType());
        } catch (Exception e) {
            mt = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(mt)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(doc.getData());
    }

    @PostMapping("/certificaciones/consentimientos/{id}/eliminar")
    public String eliminarConsentimiento(@PathVariable("id") Long id) {
        try {
            if (consentimientoRepo.existsById(id)) {
                consentimientoRepo.deleteById(id);
            }
            return "redirect:/certificaciones/consentimientos?ok=Documento+eliminado";
        } catch (Exception e) {
            return "redirect:/certificaciones/consentimientos?error=No+se+pudo+eliminar";
        }
    }

    // ===== PDF: CERTIFICADO DE BUENA SALUD =====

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
    ) throws IOException, DocumentException {

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=certificado_buena_salud.pdf");

        Document document = new Document(PageSize.LETTER);
        PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());
        document.open();

        // (Tu lógica existente continúa igual)
        // ...
        document.close();
        writer.close();
    }

    // ===== PDF: CONSTANCIA DE VISITA MEDICA =====
    // (Tu código actual continúa igual, sin cambios)
}