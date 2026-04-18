package com.medident.medident.services;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.medident.medident.model.NominaPagoHistorial;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class NominaBoletaPdfService {

    public byte[] generarBoleta(NominaPagoHistorial item) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 20, 24);
            PdfWriter.getInstance(document, out);
            document.open();

            PdfEstiloInstitucional.addLogoSiDisponible(document, 130, 54, Element.ALIGN_LEFT);

            var titleFont = PdfEstiloInstitucional.titulo(16);
            var textFont = PdfEstiloInstitucional.subtitulo(10);
            var headerFont = PdfEstiloInstitucional.encabezadoTabla(10);
            var cellFont = PdfEstiloInstitucional.normal(10);
            var totalFont = PdfEstiloInstitucional.negrita(12);

            Paragraph title = new Paragraph("Boleta de Pago", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Periodo: " + item.getPeriodoDesde() + " a " + item.getPeriodoHasta()
                            + " | Confirmacion: " + formatDateTime(item.getFechaConfirmacion()),
                    textFont
            );
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable info = new PdfPTable(new float[]{1.3f, 2.7f});
            info.setWidthPercentage(100f);
            addInfoRow(info, "Nombre", safe(item.getPersonalNombre()), cellFont);
            addInfoRow(info, "Puesto", safe(item.getPuesto()), cellFont);
            addInfoRow(info, "Correo", safe(item.getCorreo()), cellFont);
            addInfoRow(info, "Metodo", safe(item.getMetodoCalculo()), cellFont);
            document.add(info);

            Paragraph sep = new Paragraph(" ");
            sep.setSpacingBefore(6f);
            document.add(sep);

            PdfPTable table = new PdfPTable(new float[]{3.2f, 1.2f});
            table.setWidthPercentage(100f);
            addPdfHeader(table, "Concepto", headerFont);
            addPdfHeader(table, "Monto", headerFont);

            addPdfCell(table, "Sueldo base", cellFont, Element.ALIGN_LEFT);
            addPdfCell(table, formatMoney(item.getSueldoBase()), cellFont, Element.ALIGN_RIGHT);

            addPdfCell(table, "Bono", cellFont, Element.ALIGN_LEFT);
            addPdfCell(table, formatMoney(item.getBono()), cellFont, Element.ALIGN_RIGHT);

            addPdfCell(table, "Horas extra", cellFont, Element.ALIGN_LEFT);
            addPdfCell(table, formatMoney(item.getHorasExtra()), cellFont, Element.ALIGN_RIGHT);

            addPdfCell(table, "Descuentos", cellFont, Element.ALIGN_LEFT);
            addPdfCell(table, formatMoney(item.getDescuentos()), cellFont, Element.ALIGN_RIGHT);

            if (item.getTurnosPagados() != null && item.getTurnosPagados() > 0) {
                addPdfCell(table, "Turnos pagados", cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, String.valueOf(item.getTurnosPagados()), cellFont, Element.ALIGN_RIGHT);

                addPdfCell(table, "Monto por turno", cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, formatMoney(item.getMontoPorTurno()), cellFont, Element.ALIGN_RIGHT);
            }

            document.add(table);

            Paragraph total = new Paragraph("Total neto: " + formatMoney(item.getTotalNeto()), totalFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(10f);
            document.add(total);

            Paragraph estadoBoleta = new Paragraph(
                    item.isBoletaEnviada() ? "Estado boleta: Enviada" : "Estado boleta: Pendiente de envio",
                    textFont
            );
            estadoBoleta.setAlignment(Element.ALIGN_RIGHT);
            estadoBoleta.setSpacingBefore(3f);
            document.add(estadoBoleta);

            document.close();
            return out.toByteArray();
        }
    }

    public String construirNombreArchivo(NominaPagoHistorial item) {
        String nombre = safe(item.getPersonalNombre()).replaceAll("[^a-zA-Z0-9]+", "_");
        if (nombre.isBlank()) {
            nombre = "personal";
        }
        return "boleta_nomina_" + nombre + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".pdf";
    }

    private void addPdfHeader(PdfPTable table, String text, com.itextpdf.text.Font font) {
        table.addCell(PdfEstiloInstitucional.celdaHeader(text, font, Element.ALIGN_CENTER));
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int align) {
        table.addCell(PdfEstiloInstitucional.celdaDato(text, font, align, null));
    }

    private void addInfoRow(PdfPTable table, String label, String value, com.itextpdf.text.Font font) {
        PdfPCell c1 = PdfEstiloInstitucional.celdaInfoLabel(label, font);
        PdfPCell c2 = PdfEstiloInstitucional.celdaDato(value, font, Element.ALIGN_LEFT, null);

        table.addCell(c1);
        table.addCell(c2);
    }

    private String formatDateTime(LocalDateTime value) {
        if (value == null) return "";
        return value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    private String formatMoney(BigDecimal value) {
        BigDecimal amount = (value == null ? BigDecimal.ZERO : value);
        return "Q. " + amount.setScale(2, RoundingMode.HALF_UP);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
