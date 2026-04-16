package com.medident.medident.controllers;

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
import com.medident.medident.dto.AuditoriaEventoRow;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.AuditTrailService;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/general/auditoria")
public class AuditoriaController {
    private static final int DEFAULT_PAGE_SIZE = 25;

    private static final DateTimeFormatter DATE_TIME_EXPORT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mma", Locale.forLanguageTag("es-GT"));

    private final AuditTrailService auditTrailService;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaController(AuditTrailService auditTrailService,
                               UsuarioRepository usuarioRepository) {
        this.auditTrailService = auditTrailService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String usuario,
                         @RequestParam(required = false) String modulo,
                         @RequestParam(required = false) String accion,
                         @RequestParam(required = false) String entidad,
                         @RequestParam(required = false) LocalDate fecha,
                         @RequestParam(required = false) String resultado,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "25") int size,
                         Model model,
                         Authentication authentication) {
        LocalDate fechaFiltro = fecha != null ? fecha : LocalDate.now();
        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.DESC, "fechaHora", "id"));
        Page<AuditoriaEventoRow> rowsPage = auditTrailService.buscarPaginado(
                usuario, modulo, accion, entidad, fechaFiltro, resultado, pageable
        );
        List<AuditoriaEventoRow> rows = rowsPage.getContent();
        cargarUsuarioTopbar(model, authentication);

        model.addAttribute("rows", rows);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, rowsPage.getTotalPages()));
        model.addAttribute("totalItems", rowsPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildQuerySuffix(usuario, modulo, accion, entidad, fechaFiltro, resultado));
        model.addAttribute("totalRegistros", rows.size());
        model.addAttribute("usuario", usuario == null ? "" : usuario);
        model.addAttribute("modulo", modulo == null ? "" : modulo);
        model.addAttribute("accion", accion == null ? "" : accion);
        model.addAttribute("entidad", entidad == null ? "" : entidad);
        model.addAttribute("fecha", fechaFiltro);
        model.addAttribute("resultado", resultado == null ? "" : resultado);
        model.addAttribute("moduloOptions", auditTrailService.modulosDisponibles());
        model.addAttribute("accionOptions", auditTrailService.accionesDisponibles());
        model.addAttribute("entidadOptions", auditTrailService.entidadesDisponibles());
        model.addAttribute("resultadoOptions", auditTrailService.resultadosDisponibles());
        return "general/auditoria";
    }

    private String buildQuerySuffix(String usuario,
                                    String modulo,
                                    String accion,
                                    String entidad,
                                    LocalDate fecha,
                                    String resultado) {
        StringBuilder out = new StringBuilder();
        appendQueryParam(out, "usuario", usuario);
        appendQueryParam(out, "modulo", modulo);
        appendQueryParam(out, "accion", accion);
        appendQueryParam(out, "entidad", entidad);
        if (fecha != null) {
            appendQueryParam(out, "fecha", fecha.toString());
        }
        appendQueryParam(out, "resultado", resultado);
        return out.toString();
    }

    private void appendQueryParam(StringBuilder out, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        out.append("&")
                .append(key)
                .append("=")
                .append(URLEncoder.encode(value.trim(), StandardCharsets.UTF_8));
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel(@RequestParam(required = false) String usuario,
                                                @RequestParam(required = false) String modulo,
                                                @RequestParam(required = false) String accion,
                                                @RequestParam(required = false) String entidad,
                                                @RequestParam(required = false) LocalDate fecha,
                                                @RequestParam(required = false) String resultado) {
        List<AuditoriaEventoRow> rows = cargarRows(usuario, modulo, accion, entidad, fecha, resultado);

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Auditoria");
            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            var titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 15);
            titleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_GREEN.getIndex());
            titleStyle.setFont(titleFont);

            CellStyle infoStyle = workbook.createCellStyle();
            infoStyle.setAlignment(HorizontalAlignment.LEFT);
            infoStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            var infoFont = workbook.createFont();
            infoFont.setFontHeightInPoints((short) 10);
            infoFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_RED.getIndex());
            infoStyle.setFont(infoFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            var headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setBorderBottom(BorderStyle.THIN);
            textStyle.setBorderTop(BorderStyle.THIN);
            textStyle.setBorderLeft(BorderStyle.THIN);
            textStyle.setBorderRight(BorderStyle.THIN);
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            CellStyle centeredTextStyle = workbook.createCellStyle();
            centeredTextStyle.cloneStyleFrom(textStyle);
            centeredTextStyle.setAlignment(HorizontalAlignment.CENTER);

            try {
                int pictureIndex = workbook.addPicture(readLogoPngBytes(), XSSFWorkbook.PICTURE_TYPE_PNG);
                var drawing = sheet.createDrawingPatriarch();
                var anchor = workbook.getCreationHelper().createClientAnchor();
                anchor.setCol1(6);
                anchor.setRow1(0);
                anchor.setCol2(8);
                anchor.setRow2(4);
                drawing.createPicture(anchor, pictureIndex).resize(0.85);
            } catch (Exception ignored) {
            }

            int rowIndex = 0;
            var titleRow = sheet.createRow(rowIndex++);
            titleRow.createCell(0).setCellValue("Multimedica Quiche - Auditoria operativa");
            titleRow.getCell(0).setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            var subtitleRow = sheet.createRow(rowIndex++);
            subtitleRow.createCell(0).setCellValue("Exportado: " + LocalDateTime.now().format(DATE_TIME_EXPORT_FORMAT).toUpperCase(Locale.ROOT));
            subtitleRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 7));

            var filtersRow = sheet.createRow(rowIndex++);
            filtersRow.createCell(0).setCellValue(buildExportSummary(rows.size(), usuario, modulo, accion, entidad, fecha, resultado));
            filtersRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 7));

            rowIndex++;

            String[] headers = {"Fecha y hora", "Usuario", "Rol", "Modulo / Submodulo", "Accion", "Registro afectado", "Resumen", "Estado"};
            var headerRow = sheet.createRow(rowIndex++);
            for (int i = 0; i < headers.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (AuditoriaEventoRow row : rows) {
                var excelRow = sheet.createRow(rowIndex++);
                createCell(excelRow, 0, formatFechaHora(row.getFechaHora()), centeredTextStyle);
                createCell(excelRow, 1, safeText(row.getUsuarioNombre()), textStyle);
                createCell(excelRow, 2, safeText(row.getRol()), centeredTextStyle);
                createCell(excelRow, 3, safeText(row.getModuloSubmodulo()), textStyle);
                createCell(excelRow, 4, safeText(row.getAccion()), centeredTextStyle);
                createCell(excelRow, 5, safeText(row.getEntidadEtiqueta()), textStyle);
                createCell(excelRow, 6, safeText(row.getResumen()), textStyle);
                createCell(excelRow, 7, safeText(row.getResultado()), centeredTextStyle);
            }

            sheet.createFreezePane(0, 5);
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(out);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=auditoria-operativa.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf(@RequestParam(required = false) String usuario,
                                              @RequestParam(required = false) String modulo,
                                              @RequestParam(required = false) String accion,
                                              @RequestParam(required = false) String entidad,
                                              @RequestParam(required = false) LocalDate fecha,
                                              @RequestParam(required = false) String resultado) {
        List<AuditoriaEventoRow> rows = cargarRows(usuario, modulo, accion, entidad, fecha, resultado);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 22, 22, 20, 18);
            PdfWriter.getInstance(document, out);
            document.open();

            try {
                Image logo = Image.getInstance(readLogoPngBytes());
                logo.scaleToFit(120, 54);
                logo.setAlignment(Element.ALIGN_LEFT);
                document.add(logo);
            } catch (Exception ignored) {
            }

            var titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, new BaseColor(33, 69, 53));
            var subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new BaseColor(127, 29, 29));
            var headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, BaseColor.WHITE);
            var cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, BaseColor.BLACK);

            Paragraph title = new Paragraph("Multimedica Quiche - Auditoria operativa", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(buildExportSummary(rows.size(), usuario, modulo, accion, entidad, fecha, resultado), subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.35f, 1.65f, 1.0f, 1.9f, 1.3f, 1.9f, 3.1f, 0.95f});
            table.setWidthPercentage(100f);
            addPdfHeader(table, "Fecha y hora", headerFont);
            addPdfHeader(table, "Usuario", headerFont);
            addPdfHeader(table, "Rol", headerFont);
            addPdfHeader(table, "Modulo / Submodulo", headerFont);
            addPdfHeader(table, "Accion", headerFont);
            addPdfHeader(table, "Registro", headerFont);
            addPdfHeader(table, "Resumen", headerFont);
            addPdfHeader(table, "Estado", headerFont);

            for (AuditoriaEventoRow row : rows) {
                addPdfCell(table, formatFechaHora(row.getFechaHora()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getUsuarioNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getRol()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getModuloSubmodulo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getAccion()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getEntidadEtiqueta()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getResumen()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getResultado()), cellFont, Element.ALIGN_CENTER);
            }

            document.add(table);

            Paragraph footer = new Paragraph(
                    "Generado el " + LocalDateTime.now().format(DATE_TIME_EXPORT_FORMAT).toUpperCase(Locale.ROOT),
                    subtitleFont
            );
            footer.setAlignment(Element.ALIGN_RIGHT);
            footer.setSpacingBefore(8f);
            document.add(footer);

            document.close();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=auditoria-operativa.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private List<AuditoriaEventoRow> cargarRows(String usuario,
                                                String modulo,
                                                String accion,
                                                String entidad,
                                                LocalDate fecha,
                                                String resultado) {
        return auditTrailService.buscar(usuario, modulo, accion, entidad, fecha, resultado);
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }
        usuarioRepository.findByUsername(authentication.getName())
                .ifPresent(usuario -> model.addAttribute("usuarioTopbar", usuario));
    }

    private String buildExportSummary(int total,
                                      String usuario,
                                      String modulo,
                                      String accion,
                                      String entidad,
                                      LocalDate fecha,
                                      String resultado) {
        return "Registros: " + total
                + " | Usuario: " + safeText(usuario)
                + " | Modulo: " + safeText(modulo)
                + " | Accion: " + safeText(accion)
                + " | Entidad: " + safeText(entidad)
                + " | Fecha: " + (fecha == null ? "-" : fecha)
                + " | Estado: " + safeText(resultado);
    }

    private String formatFechaHora(LocalDateTime fechaHora) {
        if (fechaHora == null) {
            return "-";
        }
        return fechaHora.format(DATE_TIME_EXPORT_FORMAT).toUpperCase(Locale.ROOT);
    }

    private byte[] readLogoPngBytes() throws IOException {
        return new ClassPathResource("static/img/logo-multimedica-quiche.png").getInputStream().readAllBytes();
    }

    private void createCell(org.apache.poi.ss.usermodel.Row row, int index, String value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void addPdfHeader(PdfPTable table, String text, com.itextpdf.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBackgroundColor(new BaseColor(33, 69, 53));
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5f);
        cell.setBorderColor(new BaseColor(221, 226, 235));
        table.addCell(cell);
    }

    private String safeText(String value) {
        return (value == null || value.isBlank()) ? "-" : value.trim();
    }
}
