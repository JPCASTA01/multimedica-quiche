package com.medident.medident.controllers;

import com.medident.medident.dto.RegistroActividadAccesoRow;
import com.medident.medident.dto.UsuarioSesionActivaRow;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.RegistroActividadService;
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
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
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
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/general/actividad")
public class RegistroActividadController {
    private static final int DEFAULT_PAGE_SIZE = 25;
    private static final DateTimeFormatter DATE_TIME_EXPORT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mma", Locale.forLanguageTag("es-GT"));

    private final RegistroActividadService registroActividadService;
    private final UsuarioRepository usuarioRepository;
    private final long apiRateLimitAlertHigh24h;
    private final long apiRateLimitAlertCritical24h;

    public RegistroActividadController(RegistroActividadService registroActividadService,
                                       UsuarioRepository usuarioRepository,
                                       @Value("${security.api-rate-limit.alert.high-24h:50}") long apiRateLimitAlertHigh24h,
                                       @Value("${security.api-rate-limit.alert.critical-24h:120}") long apiRateLimitAlertCritical24h) {
        this.registroActividadService = registroActividadService;
        this.usuarioRepository = usuarioRepository;
        this.apiRateLimitAlertHigh24h = Math.max(1L, apiRateLimitAlertHigh24h);
        this.apiRateLimitAlertCritical24h = Math.max(this.apiRateLimitAlertHigh24h, apiRateLimitAlertCritical24h);
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String cf0,
                         @RequestParam(required = false) String cf1,
                         @RequestParam(required = false) String cf2,
                         @RequestParam(required = false) String cf3,
                         @RequestParam(required = false) String cf4,
                         @RequestParam(required = false) String cf5,
                         @RequestParam(required = false) String cf6,
                         @RequestParam(required = false) String cf7,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "25") int size,
                         Model model,
                         Authentication authentication) {

        List<String> columnFilters = registroActividadService.normalizarColumnFilters(
                cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7
        );
        String fechaFiltro = columnFilters.isEmpty() ? "" : columnFilters.get(0);
        LocalDate fechaSeleccionada = fechaFiltro.isBlank() ? LocalDate.now() : LocalDate.parse(fechaFiltro);
        columnFilters.set(0, fechaSeleccionada.toString());
        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.DESC, "fechaHora"));
        Page<RegistroActividadAccesoRow> rowsPage =
                registroActividadService.obtenerActividadAccesoPaginada(fechaSeleccionada, columnFilters, pageable);
        List<RegistroActividadAccesoRow> rows = rowsPage.getContent();
        List<UsuarioSesionActivaRow> usuariosActivos = registroActividadService.obtenerUsuariosActivos();
        List<RegistroActividadAccesoRow> rowsForOptions = registroActividadService.obtenerActividadAcceso(fechaSeleccionada);

        cargarUsuarioTopbar(model, authentication);

        model.addAttribute("rows", rows);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, rowsPage.getTotalPages()));
        model.addAttribute("totalItems", rowsPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildQuerySuffix(columnFilters));
        model.addAttribute("usuariosActivos", usuariosActivos);
        model.addAttribute("moduloOptions", registroActividadService.modulosAccesoDisponibles(rowsForOptions));
        model.addAttribute("eventoOptions", registroActividadService.eventosAccesoDisponibles());
        model.addAttribute("estadoOptions", registroActividadService.estadosAccesoDisponibles());
        model.addAttribute("totalUsuariosActivos", usuariosActivos.size());
        model.addAttribute("totalSesionesActivas", registroActividadService.contarSesionesAbiertas(usuariosActivos));
        model.addAttribute("totalRegistros", rows.size());
        long totalApiRateLimit24h = registroActividadService.contarApiRateLimitDesde(LocalDateTime.now().minusHours(24));
        model.addAttribute("totalApiRateLimit24h", totalApiRateLimit24h);
        model.addAttribute("apiRateLimitSeverity", resolverSeveridadApiRateLimit(totalApiRateLimit24h));
        model.addAttribute("apiRateLimitHighThreshold24h", apiRateLimitAlertHigh24h);
        model.addAttribute("apiRateLimitCriticalThreshold24h", apiRateLimitAlertCritical24h);
        model.addAttribute("topApiEndpoints", topApiEndpoints(rowsForOptions, 5));
        model.addAttribute("topApiIps", topApiIps(rowsForOptions, 5));
        for (int i = 0; i < columnFilters.size(); i++) {
            model.addAttribute("cf" + i, columnFilters.get(i));
        }

        return "general/actividad";
    }

    private String buildQuerySuffix(List<String> columnFilters) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < columnFilters.size(); i++) {
            String value = columnFilters.get(i);
            if (value == null || value.isBlank()) {
                continue;
            }
            out.append("&cf")
                    .append(i)
                    .append("=")
                    .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        }
        return out.toString();
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel(@RequestParam(required = false) String cf0,
                                                @RequestParam(required = false) String cf1,
                                                @RequestParam(required = false) String cf2,
                                                @RequestParam(required = false) String cf3,
                                                @RequestParam(required = false) String cf4,
                                                @RequestParam(required = false) String cf5,
                                                @RequestParam(required = false) String cf6,
                                                @RequestParam(required = false) String cf7) {
        List<RegistroActividadAccesoRow> rows = cargarRowsFiltradas(cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7);

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Actividad acceso");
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
            titleRow.createCell(0).setCellValue("Multimedica Quiche - Registro de Actividad de Acceso");
            titleRow.getCell(0).setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            var subtitleRow = sheet.createRow(rowIndex++);
            subtitleRow.createCell(0).setCellValue("Exportado: " + LocalDateTime.now().format(DATE_TIME_EXPORT_FORMAT).toUpperCase(Locale.ROOT));
            subtitleRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 7));

            var filtersRow = sheet.createRow(rowIndex++);
            filtersRow.createCell(0).setCellValue(buildExportSummary(rows.size()));
            filtersRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 7));

            rowIndex++;

            String[] headers = {"Fecha y hora", "Usuario", "Rol", "Modulo / Submodulo", "Evento", "Detalle", "Estado", "IP"};
            var headerRow = sheet.createRow(rowIndex++);
            for (int i = 0; i < headers.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (RegistroActividadAccesoRow row : rows) {
                var excelRow = sheet.createRow(rowIndex++);
                createCell(excelRow, 0, formatFechaHora(row.getFechaHora()), centeredTextStyle);
                createCell(excelRow, 1, safeText(row.getUsuarioNombre()), textStyle);
                createCell(excelRow, 2, safeText(row.getRol()), centeredTextStyle);
                createCell(excelRow, 3, safeText(row.getModuloSubmodulo()), textStyle);
                createCell(excelRow, 4, safeText(row.getTipoEvento()), centeredTextStyle);
                createCell(excelRow, 5, safeText(row.getDetalle()), textStyle);
                createCell(excelRow, 6, safeText(row.getEstado()), centeredTextStyle);
                createCell(excelRow, 7, safeText(row.getIp()), centeredTextStyle);
            }

            sheet.createFreezePane(0, 5);
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(out);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=registro-actividad-acceso.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf(@RequestParam(required = false) String cf0,
                                              @RequestParam(required = false) String cf1,
                                              @RequestParam(required = false) String cf2,
                                              @RequestParam(required = false) String cf3,
                                              @RequestParam(required = false) String cf4,
                                              @RequestParam(required = false) String cf5,
                                              @RequestParam(required = false) String cf6,
                                              @RequestParam(required = false) String cf7) {
        List<RegistroActividadAccesoRow> rows = cargarRowsFiltradas(cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 22, 22, 20, 18);
            PdfWriter.getInstance(document, out);
            document.open();

            PdfEstiloInstitucional.addLogoSiDisponible(document, 120, 54, Element.ALIGN_LEFT);

            var titleFont = PdfEstiloInstitucional.titulo(14);
            var subtitleFont = PdfEstiloInstitucional.subtitulo(9);
            var headerFont = PdfEstiloInstitucional.encabezadoTabla(8);
            var cellFont = PdfEstiloInstitucional.normal(8);

            Paragraph title = new Paragraph("Multimedica Quiche - Registro de Actividad de Acceso", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(buildExportSummary(rows.size()), subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.45f, 1.8f, 1.2f, 2.1f, 1.1f, 3.2f, 1f, 1.2f});
            table.setWidthPercentage(100f);
            addPdfHeader(table, "Fecha y hora", headerFont);
            addPdfHeader(table, "Usuario", headerFont);
            addPdfHeader(table, "Rol", headerFont);
            addPdfHeader(table, "Modulo / Submodulo", headerFont);
            addPdfHeader(table, "Evento", headerFont);
            addPdfHeader(table, "Detalle", headerFont);
            addPdfHeader(table, "Estado", headerFont);
            addPdfHeader(table, "IP", headerFont);

            for (RegistroActividadAccesoRow row : rows) {
                addPdfCell(table, formatFechaHora(row.getFechaHora()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getUsuarioNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getRol()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getModuloSubmodulo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getTipoEvento()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getDetalle()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getEstado()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getIp()), cellFont, Element.ALIGN_CENTER);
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
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=registro-actividad-acceso.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private void cargarUsuarioTopbar(Model model, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }

        usuarioRepository.findByUsername(authentication.getName())
                .ifPresent(usuario -> model.addAttribute("usuarioTopbar", usuario));
    }

    private List<RegistroActividadAccesoRow> cargarRowsFiltradas(String cf0,
                                                                 String cf1,
                                                                 String cf2,
                                                                 String cf3,
                                                                 String cf4,
                                                                 String cf5,
                                                                 String cf6,
                                                                 String cf7) {
        List<String> columnFilters = registroActividadService.normalizarColumnFilters(
                cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7
        );
        String fechaFiltro = columnFilters.isEmpty() ? "" : columnFilters.get(0);
        LocalDate fechaSeleccionada = fechaFiltro.isBlank() ? LocalDate.now() : LocalDate.parse(fechaFiltro);
        columnFilters.set(0, fechaSeleccionada.toString());

        return registroActividadService.filtrarActividadAcceso(
                registroActividadService.obtenerActividadAcceso(fechaSeleccionada),
                columnFilters
        );
    }

    private String buildExportSummary(int total) {
        return "Enfoque: login, logout y bloqueos | Retencion: 15 dias | Registros: " + total;
    }

    private String formatFechaHora(LocalDateTime fechaHora) {
        if (fechaHora == null) {
            return "-";
        }
        return fechaHora.format(DATE_TIME_EXPORT_FORMAT).toUpperCase(Locale.ROOT);
    }

    private void createCell(org.apache.poi.ss.usermodel.Row row, int index, String value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private byte[] readLogoPngBytes() throws IOException {
        return PdfEstiloInstitucional.readLogoPngBytes();
    }

    private void addPdfHeader(PdfPTable table, String text, com.itextpdf.text.Font font) {
        table.addCell(PdfEstiloInstitucional.celdaHeader(text, font, Element.ALIGN_CENTER));
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int alignment) {
        table.addCell(PdfEstiloInstitucional.celdaDato(text, font, alignment, null));
    }

    private String safeText(String value) {
        return (value == null || value.isBlank()) ? "-" : value.trim();
    }

    private String resolverSeveridadApiRateLimit(long total24h) {
        if (total24h >= apiRateLimitAlertCritical24h) {
            return "critical";
        }
        if (total24h >= apiRateLimitAlertHigh24h) {
            return "high";
        }
        return "normal";
    }

    private List<TopCountRow> topApiEndpoints(List<RegistroActividadAccesoRow> rows, int limit) {
        Map<String, Long> counts = rows.stream()
                .filter(r -> "API_RATE_LIMIT".equalsIgnoreCase(safeText(r.getTipoEvento())))
                .map(r -> extraerEndpointDesdeDetalle(r.getDetalle()))
                .filter(v -> v != null && !v.isBlank())
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        return topRows(counts, limit);
    }

    private List<TopCountRow> topApiIps(List<RegistroActividadAccesoRow> rows, int limit) {
        Map<String, Long> counts = rows.stream()
                .filter(r -> "API_RATE_LIMIT".equalsIgnoreCase(safeText(r.getTipoEvento())))
                .map(r -> safeText(r.getIp()))
                .filter(v -> !"-".equals(v))
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        return topRows(counts, limit);
    }

    private List<TopCountRow> topRows(Map<String, Long> counts, int limit) {
        if (counts == null || counts.isEmpty()) {
            return List.of();
        }
        return counts.entrySet().stream()
                .sorted((a, b) -> {
                    int byCount = Long.compare(b.getValue(), a.getValue());
                    if (byCount != 0) return byCount;
                    return a.getKey().compareToIgnoreCase(b.getKey());
                })
                .limit(Math.max(1, limit))
                .map(e -> new TopCountRow(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    private String extraerEndpointDesdeDetalle(String detalle) {
        String d = safeText(detalle);
        if ("-".equals(d)) {
            return "";
        }
        String marker = "endpoint API:";
        int idx = d.toLowerCase(Locale.ROOT).indexOf(marker);
        if (idx < 0) {
            return d;
        }
        return d.substring(idx + marker.length()).trim();
    }

    public record TopCountRow(String label, Long total) {}
}
