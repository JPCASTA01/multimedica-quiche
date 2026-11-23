package com.medident.medident.services.pdf;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

public final class PdfEstiloInstitucional {

    public static final BaseColor COLOR_TITULO = BaseColor.BLACK;
    public static final BaseColor COLOR_SUBTITULO = BaseColor.DARK_GRAY;
    public static final BaseColor COLOR_BANNER = new BaseColor(48, 78, 108);
    public static final BaseColor COLOR_HEADER_TABLA = new BaseColor(82, 116, 98);
    public static final BaseColor COLOR_HEADER_TABLA_BORDE = new BaseColor(63, 94, 77);
    public static final BaseColor COLOR_BORDE_TABLA = new BaseColor(220, 226, 233);
    public static final BaseColor COLOR_LABEL_INFO = new BaseColor(245, 247, 250);
    public static final BaseColor COLOR_CELDA_RESALTADA = new BaseColor(248, 250, 252);

    private PdfEstiloInstitucional() {
    }

    public static Font titulo(int size) {
        return FontFactory.getFont(FontFactory.HELVETICA_BOLD, size, COLOR_TITULO);
    }

    public static Font subtitulo(int size) {
        return FontFactory.getFont(FontFactory.HELVETICA, size, COLOR_SUBTITULO);
    }

    public static Font encabezadoTabla(int size) {
        return FontFactory.getFont(FontFactory.HELVETICA_BOLD, size, BaseColor.WHITE);
    }

    public static Font normal(int size) {
        return FontFactory.getFont(FontFactory.HELVETICA, size, BaseColor.BLACK);
    }

    public static Font negrita(int size) {
        return FontFactory.getFont(FontFactory.HELVETICA_BOLD, size, BaseColor.BLACK);
    }

    public static void addLogoSiDisponible(Document document, float maxWidth, float maxHeight, int align) {
        try {
            Image logo = Image.getInstance(readLogoPngBytes());
            logo.scaleToFit(maxWidth, maxHeight);
            logo.setAlignment(align);
            document.add(logo);
        } catch (Exception ignored) {
        }
    }

    public static byte[] readLogoPngBytes() throws IOException {
        try (var stream = new ClassPathResource("static/img/logo-multimedica-quiche.png").getInputStream()) {
            return stream.readAllBytes();
        }
    }

    public static PdfPCell celdaHeader(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBackgroundColor(COLOR_HEADER_TABLA);
        cell.setBorderColor(COLOR_HEADER_TABLA_BORDE);
        cell.setPadding(6f);
        return cell;
    }

    public static PdfPCell celdaDato(String text, Font font, int alignment, BaseColor backgroundColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderColor(COLOR_BORDE_TABLA);
        cell.setPadding(5f);
        if (backgroundColor != null) {
            cell.setBackgroundColor(backgroundColor);
        }
        return cell;
    }

    public static PdfPCell celdaInfoLabel(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6f);
        cell.setBackgroundColor(COLOR_LABEL_INFO);
        cell.setBorderColor(COLOR_BORDE_TABLA);
        return cell;
    }
}
