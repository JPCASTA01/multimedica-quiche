package com.medident.medident.controllers;

import com.medident.medident.model.Cita;
import com.medident.medident.model.Paciente;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.CitaRepository;
import com.medident.medident.repositories.UsuarioRepository;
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
import org.springframework.data.jpa.domain.Specification;
import org.springframework.core.io.ClassPathResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/citas")
public class ConsultasController {
    private static final int DEFAULT_PAGE_SIZE = 25;
    private static final DateTimeFormatter DATE_FILTER_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATE_VIEW_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_VIEW_FORMAT = DateTimeFormatter.ofPattern("h:mma", Locale.forLanguageTag("es-GT"));
    private static final DateTimeFormatter DATE_TIME_EXPORT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mma");
    private static final List<String> TIPO_OPTIONS = List.of("PRIMERA", "RE_CONSULTA");

    private final CitaRepository citaRepository;
    private final UsuarioRepository usuarioRepository;

    public ConsultasController(CitaRepository citaRepository, UsuarioRepository usuarioRepository) {
        this.citaRepository = citaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/consultas")
    public String consultas(
            @RequestParam(required = false) String q,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) String cf0,
            @RequestParam(required = false) String cf1,
            @RequestParam(required = false) String cf2,
            @RequestParam(required = false) String cf3,
            @RequestParam(required = false) String cf4,
            @RequestParam(required = false) String cf5,
            @RequestParam(required = false) String cf6,
            @RequestParam(required = false) String cf7,
            Model model,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        Long clinicaId = usuario.getClinica().getId();

        String query = safeTrim(q);
        List<String> columnFilters = normalizeColumnFilters(cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7);
        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.DESC, "fechaHora"));

        Page<Cita> citasPage = buscarConsultasPaginadas(clinicaId, query, fecha, columnFilters, pageable);
        List<ConsultaRow> rows = citasPage.getContent().stream().map(this::toRow).toList();
        List<DoctorOption> doctorOptions = buildDoctorOptions(rows);

        model.addAttribute("activeKey", "citas");
        model.addAttribute("q", query);
        model.addAttribute("fecha", fecha);
        model.addAttribute("rows", rows);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, citasPage.getTotalPages()));
        model.addAttribute("totalItems", citasPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildConsultasQuerySuffix(query, fecha, columnFilters));
        model.addAttribute("doctorOptions", doctorOptions);
        model.addAttribute("tipoOptions", TIPO_OPTIONS);
        for (int i = 0; i < columnFilters.size(); i++) {
            model.addAttribute("cf" + i, columnFilters.get(i));
        }

        model.addAttribute("backHref", "/citas/calendario?view=dia");
        model.addAttribute("nuevaConsultaHref", "/citas/nueva-consulta?returnTo=/citas/consultas");
        model.addAttribute("pacienteAtencionBase", "/pacientes");

        return "citas/consultas";
    }

    private Page<Cita> buscarConsultasPaginadas(Long clinicaId,
                                                String q,
                                                LocalDate fecha,
                                                List<String> columnFilters,
                                                Pageable pageable) {
        LocalDate fechaFiltro = fecha;
        String cf0 = safeTrim(columnFilters.get(0));
        if (!cf0.isBlank()) {
            try {
                fechaFiltro = LocalDate.parse(cf0);
            } catch (Exception ignored) {
            }
        }

        Specification<Cita> spec = (root, query, cb) -> cb.equal(root.get("clinica").get("id"), clinicaId);

        if (fechaFiltro != null) {
            LocalDateTime inicio = fechaFiltro.atStartOfDay();
            LocalDateTime fin = fechaFiltro.plusDays(1).atStartOfDay().minusNanos(1);
            spec = spec.and((root, query, cb) -> cb.between(root.get("fechaHora"), inicio, fin));
        }

        String queryText = safeTrim(q);
        if (!queryText.isBlank()) {
            String like = "%" + queryText.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("paciente").get("nombres")), like),
                    cb.like(cb.lower(root.get("paciente").get("apellidos")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("paciente").get("telefono"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("motivo"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("doctorAsignado"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("doctorSuplente"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("doctor").get("nombreCompleto"), "")), like)
            ));
        }

        String cf1 = safeTrim(columnFilters.get(1));
        if (!cf1.isBlank()) {
            String like = "%" + cf1.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("paciente").get("nombres")), like),
                    cb.like(cb.lower(root.get("paciente").get("apellidos")), like)
            ));
        }

        String cf2 = safeTrim(columnFilters.get(2));
        if (!cf2.isBlank()) {
            try {
                Integer edad = Integer.parseInt(cf2);
                spec = spec.and((root, query, cb) -> cb.equal(root.get("paciente").get("edad"), edad));
            } catch (Exception ignored) {
            }
        }

        String cf3 = safeTrim(columnFilters.get(3));
        if (!cf3.isBlank()) {
            String like = "%" + cf3.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("paciente").get("telefono"), "")), like));
        }

        String cf4 = safeTrim(columnFilters.get(4));
        if (!cf4.isBlank()) {
            String like = "%" + cf4.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("motivo"), "")), like));
        }

        String cf5 = safeTrim(columnFilters.get(5)).toUpperCase(Locale.ROOT);
        if ("PRIMERA".equals(cf5)) {
            spec = spec.and((root, query, cb) -> cb.like(cb.upper(cb.coalesce(root.get("motivo"), "")), "PRIMERA_CONSULTA - %"));
        } else if ("RE_CONSULTA".equals(cf5)) {
            spec = spec.and((root, query, cb) -> cb.like(cb.upper(cb.coalesce(root.get("motivo"), "")), "RECONSULTA - %"));
        }

        String cf6 = safeTrim(columnFilters.get(6));
        if (!cf6.isBlank()) {
            String like = "%" + cf6.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(cb.coalesce(root.get("doctorAsignado"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("doctor").get("nombreCompleto"), "")), like)
            ));
        }

        String cf7 = safeTrim(columnFilters.get(7));
        if (!cf7.isBlank()) {
            String like = "%" + cf7.toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(cb.coalesce(root.get("doctorSuplente"), "")), like));
        }

        return citaRepository.findAll(spec, pageable);
    }

    private String buildConsultasQuerySuffix(String q, LocalDate fecha, List<String> columnFilters) {
        StringBuilder out = new StringBuilder();
        appendQueryParam(out, "q", safeTrim(q));
        if (fecha != null) {
            appendQueryParam(out, "fecha", fecha.toString());
        }
        for (int i = 0; i < columnFilters.size(); i++) {
            appendQueryParam(out, "cf" + i, safeTrim(columnFilters.get(i)));
        }
        return out.toString();
    }

    private void appendQueryParam(StringBuilder out, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        out.append("&")
                .append(key)
                .append("=")
                .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    @GetMapping("/consultas/excel")
    public ResponseEntity<byte[]> exportarConsultasExcel(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) String cf0,
            @RequestParam(required = false) String cf1,
            @RequestParam(required = false) String cf2,
            @RequestParam(required = false) String cf3,
            @RequestParam(required = false) String cf4,
            @RequestParam(required = false) String cf5,
            @RequestParam(required = false) String cf6,
            @RequestParam(required = false) String cf7,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        List<ConsultaRow> rows = filtrarRows(
                loadRows(usuario.getClinica().getId()),
                safeTrim(q),
                fecha,
                normalizeColumnFilters(cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7)
        );

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Consultas");
            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            var titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 15);
            titleStyle.setFont(titleFont);

            CellStyle infoStyle = workbook.createCellStyle();
            infoStyle.setAlignment(HorizontalAlignment.LEFT);
            infoStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            var infoFont = workbook.createFont();
            infoFont.setFontHeightInPoints((short) 10);
            infoStyle.setFont(infoFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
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
                drawing.createPicture(anchor, pictureIndex).resize(0.9);
            } catch (Exception ignored) {
            }

            int rowIndex = 0;
            var titleRow = sheet.createRow(rowIndex++);
            titleRow.createCell(0).setCellValue("Multimedica Quiche - Listado de Consultas");
            titleRow.getCell(0).setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            var subtitleRow = sheet.createRow(rowIndex++);
            subtitleRow.createCell(0).setCellValue("Exportado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mma")));
            subtitleRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 7));

            var filtersRow = sheet.createRow(rowIndex++);
            filtersRow.createCell(0).setCellValue(buildExportSummary(safeTrim(q), fecha, rows.size()));
            filtersRow.getCell(0).setCellStyle(infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 7));

            rowIndex++;

            String[] headers = {"Fecha", "Nombre", "Edad", "Telefono", "Motivo", "Tipo", "Dr. Asignado", "Dr. Suplente"};
            var headerRow = sheet.createRow(rowIndex++);
            for (int i = 0; i < headers.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (ConsultaRow row : rows) {
                var excelRow = sheet.createRow(rowIndex++);
                createCell(excelRow, 0, formatFechaHora(row.getFechaHora()), centeredTextStyle);
                createCell(excelRow, 1, safeText(row.getPacienteNombre()), textStyle);
                createCell(excelRow, 2, row.getEdad() == null ? "-" : String.valueOf(row.getEdad()), centeredTextStyle);
                createCell(excelRow, 3, safeText(row.getTelefono()), centeredTextStyle);
                createCell(excelRow, 4, safeText(row.getMotivo3()), textStyle);
                createCell(excelRow, 5, safeText(row.getTipo()), centeredTextStyle);
                createCell(excelRow, 6, safeText(row.getDoctorAsignado()), textStyle);
                createCell(excelRow, 7, safeText(row.getDoctorSuplente()), textStyle);
            }

            sheet.createFreezePane(0, 5);
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 16000));
            }

            workbook.write(out);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=consultas-filtradas.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/consultas/pdf")
    public ResponseEntity<byte[]> exportarConsultasPdf(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) String cf0,
            @RequestParam(required = false) String cf1,
            @RequestParam(required = false) String cf2,
            @RequestParam(required = false) String cf3,
            @RequestParam(required = false) String cf4,
            @RequestParam(required = false) String cf5,
            @RequestParam(required = false) String cf6,
            @RequestParam(required = false) String cf7,
            Principal principal
    ) {
        Usuario usuario = usuarioActual(principal);
        List<ConsultaRow> rows = filtrarRows(
                loadRows(usuario.getClinica().getId()),
                safeTrim(q),
                fecha,
                normalizeColumnFilters(cf0, cf1, cf2, cf3, cf4, cf5, cf6, cf7)
        );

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

            var titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BaseColor.BLACK);
            var subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.DARK_GRAY);
            var headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, BaseColor.WHITE);
            var cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, BaseColor.BLACK);

            Paragraph title = new Paragraph("Multimedica Quiche - Listado de Consultas", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(buildExportSummary(safeTrim(q), fecha, rows.size()), subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 2.2f, 0.8f, 1.2f, 1.6f, 1.1f, 1.8f, 1.8f});
            table.setWidthPercentage(100f);
            addPdfHeader(table, "Fecha", headerFont);
            addPdfHeader(table, "Nombre", headerFont);
            addPdfHeader(table, "Edad", headerFont);
            addPdfHeader(table, "Telefono", headerFont);
            addPdfHeader(table, "Motivo", headerFont);
            addPdfHeader(table, "Tipo", headerFont);
            addPdfHeader(table, "Dr. Asignado", headerFont);
            addPdfHeader(table, "Dr. Suplente", headerFont);

            for (ConsultaRow row : rows) {
                addPdfCell(table, formatFechaHora(row.getFechaHora()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getPacienteNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, row.getEdad() == null ? "-" : String.valueOf(row.getEdad()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getTelefono()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getMotivo3()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getTipo()), cellFont, Element.ALIGN_CENTER);
                addPdfCell(table, safeText(row.getDoctorAsignado()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, safeText(row.getDoctorSuplente()), cellFont, Element.ALIGN_LEFT);
            }

            document.add(table);

            Paragraph footer = new Paragraph(
                    "Generado el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mma")),
                    subtitleFont
            );
            footer.setAlignment(Element.ALIGN_RIGHT);
            footer.setSpacingBefore(8f);
            document.add(footer);

            document.close();
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=consultas-filtradas.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    public static class DoctorOption {
        private final String key;
        private final String label;

        public DoctorOption(String key, String label) {
            this.key = key == null ? "" : key;
            this.label = label == null ? "" : label;
        }

        public String getKey() {
            return key;
        }

        public String getLabel() {
            return label;
        }
    }

    public static class ConsultaRow {
        private Long citaId;

        private Long pacienteId;
        private String pacienteNombre;
        private Integer edad;
        private String telefono;

        private String motivo3;
        private String tipo;

        private String doctorAsignado;
        private String doctorSuplente;
        private String doctorAsignadoNorm;
        private String doctorSuplenteNorm;

        private LocalDateTime fechaHora;

        public Long getCitaId() { return citaId; }
        public Long getPacienteId() { return pacienteId; }
        public String getPacienteNombre() { return pacienteNombre; }
        public Integer getEdad() { return edad; }
        public String getTelefono() { return telefono; }
        public String getMotivo3() { return motivo3; }
        public String getTipo() { return tipo; }
        public String getDoctorAsignado() { return doctorAsignado; }
        public String getDoctorSuplente() { return doctorSuplente; }
        public String getDoctorAsignadoNorm() { return doctorAsignadoNorm; }
        public String getDoctorSuplenteNorm() { return doctorSuplenteNorm; }
        public LocalDateTime getFechaHora() { return fechaHora; }
    }

    private ConsultaRow toRow(Cita c) {
        ConsultaRow r = new ConsultaRow();

        r.citaId = c.getId();
        r.fechaHora = c.getFechaHora();

        Paciente p = c.getPaciente();
        if (p != null) {
            r.pacienteId = p.getId();

            String nombre = (safeTrim(p.getNombres()) + " " + safeTrim(p.getApellidos())).trim();
            r.pacienteNombre = nombre.isBlank() ? "-" : nombre;

            Integer edad = null;
            try {
                edad = (p.getEdadCalculada() != null) ? p.getEdadCalculada() : p.getEdad();
            } catch (Exception ignored) {}
            r.edad = edad;

            r.telefono = safeTrim(p.getTelefono());
        } else {
            r.pacienteNombre = "-";
            r.telefono = "";
        }

        String motivoRaw = safeTrim(c.getMotivo());

        String tipo = "PRIMERA";
        String motivoSinPrefijo = motivoRaw;

        if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("PRIMERA_CONSULTA - ")) {
            tipo = "PRIMERA";
            motivoSinPrefijo = motivoRaw.substring("PRIMERA_CONSULTA - ".length()).trim();
        } else if (motivoRaw.toUpperCase(Locale.ROOT).startsWith("RECONSULTA - ")) {
            tipo = "RE_CONSULTA";
            motivoSinPrefijo = motivoRaw.substring("RECONSULTA - ".length()).trim();
        }

        r.tipo = tipo;
        r.motivo3 = firstWords(motivoSinPrefijo, 3);

        String doctorAsignado = normalizarNombreDoctor(
                safeTrim(c.getDoctorAsignado()).isBlank()
                        ? (c.getDoctor() != null ? c.getDoctor().getNombreCompleto() : "")
                        : c.getDoctorAsignado()
        );

        String doctorSuplente = normalizarNombreDoctor(c.getDoctorSuplente());

        r.doctorAsignado = doctorAsignado.isBlank() ? "-" : doctorAsignado;
        r.doctorSuplente = doctorSuplente;
        r.doctorAsignadoNorm = normalizarDoctorKey(doctorAsignado);
        r.doctorSuplenteNorm = normalizarDoctorKey(doctorSuplente);

        return r;
    }

    private List<ConsultaRow> loadRows(Long clinicaId) {
        List<Cita> citas = citaRepository.findByClinica_IdOrderByFechaHoraDesc(clinicaId);
        List<ConsultaRow> rows = new ArrayList<>();
        for (Cita cita : citas) {
            rows.add(toRow(cita));
        }
        return rows;
    }

    private List<DoctorOption> buildDoctorOptions(List<ConsultaRow> source) {
        Map<String, String> doctorOptionsMap = new LinkedHashMap<>();
        for (ConsultaRow row : source) {
            if (!row.getDoctorAsignadoNorm().isBlank()) {
                doctorOptionsMap.putIfAbsent(row.getDoctorAsignadoNorm(), row.getDoctorAsignado());
            }
            if (!row.getDoctorSuplenteNorm().isBlank()) {
                doctorOptionsMap.putIfAbsent(row.getDoctorSuplenteNorm(), row.getDoctorSuplente());
            }
        }

        List<DoctorOption> doctorOptions = new ArrayList<>();
        for (Map.Entry<String, String> entry : doctorOptionsMap.entrySet()) {
            doctorOptions.add(new DoctorOption(entry.getKey(), entry.getValue()));
        }
        return doctorOptions;
    }

    private List<ConsultaRow> filtrarRows(List<ConsultaRow> source, String q, LocalDate fecha, List<String> columnFilters) {
        List<ConsultaRow> out = new ArrayList<>();
        String generalQuery = normalizeFilterValue(q);

        for (ConsultaRow row : source) {
            if (fecha != null && (row.getFechaHora() == null || !fecha.equals(row.getFechaHora().toLocalDate()))) {
                continue;
            }
            if (!generalQuery.isBlank() && !consultaSearchBlob(row).contains(generalQuery)) {
                continue;
            }
            if (!matchesColumnFilters(row, columnFilters)) {
                continue;
            }
            out.add(row);
        }
        return out;
    }

    private boolean matchesColumnFilters(ConsultaRow row, List<String> filters) {
        if (!normalizeFilterValue(filters.get(0)).isBlank()) {
            if (row.getFechaHora() == null || !row.getFechaHora().toLocalDate().format(DATE_FILTER_FORMAT).equals(filters.get(0))) {
                return false;
            }
        }
        if (!matchesNormalized(row.getPacienteNombre(), filters.get(1))) return false;
        if (!matchesNormalized(row.getEdad() == null ? "" : String.valueOf(row.getEdad()), filters.get(2))) return false;
        if (!matchesNormalized(row.getTelefono(), filters.get(3))) return false;
        if (!matchesNormalized(row.getMotivo3(), filters.get(4))) return false;
        if (!matchesNormalized(row.getTipo(), filters.get(5))) return false;
        if (!matchesNormalized(row.getDoctorAsignado(), filters.get(6))) return false;
        return matchesNormalized(row.getDoctorSuplente(), filters.get(7));
    }

    private boolean matchesNormalized(String value, String filter) {
        String normalizedFilter = normalizeFilterValue(filter);
        if (normalizedFilter.isBlank()) {
            return true;
        }
        return normalizeFilterValue(value).contains(normalizedFilter);
    }

    private String consultaSearchBlob(ConsultaRow row) {
        return normalizeFilterValue(String.join(" ",
                safeText(row.getPacienteNombre()),
                safeText(row.getMotivo3()),
                safeText(row.getTipo()),
                safeText(row.getTelefono()),
                safeText(row.getDoctorAsignado()),
                safeText(row.getDoctorSuplente()),
                row.getFechaHora() == null ? "" : row.getFechaHora().format(DATE_VIEW_FORMAT)
        ));
    }

    private List<String> normalizeColumnFilters(String... values) {
        List<String> out = new ArrayList<>();
        Arrays.stream(values).forEach(value -> out.add(safeTrim(value)));
        return out;
    }

    private String normalizeFilterValue(String value) {
        String normalized = safeTrim(value);
        if (normalized.isBlank()) {
            return "";
        }
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "")
                .replaceAll("\\s+", " ")
                .trim();
        return normalized;
    }

    private String buildExportSummary(String q, LocalDate fecha, int total) {
        String fechaTexto = fecha != null ? fecha.format(DATE_VIEW_FORMAT) : "Todas las fechas";
        String busquedaTexto = safeTrim(q).isBlank() ? "Sin busqueda general" : "Busqueda: " + safeTrim(q);
        return fechaTexto + " | " + busquedaTexto + " | Registros: " + total;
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
        cell.setBackgroundColor(new BaseColor(11, 31, 58));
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
        String trimmed = safeTrim(value);
        return trimmed.isBlank() ? "-" : trimmed;
    }

    private static String firstWords(String text, int maxWords) {
        String s = safeTrim(text);
        if (s.isBlank()) return "-";

        String[] parts = s.split("\\s+");
        int n = Math.min(parts.length, Math.max(1, maxWords));

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(parts[i]);
        }
        return out.toString().trim().isBlank() ? "-" : out.toString();
    }

    private static String normalizarNombreDoctor(String raw) {
        String s = safeTrim(raw);
        if (s.isBlank()) return "";

        s = s.replaceAll("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = s.replaceAll("\\s+", " ").trim();

        if (s.isBlank()) return "";

        String[] parts = s.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder out = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                out.append(part.substring(1));
            }
        }

        return out.isEmpty() ? "" : "Dr. " + out;
    }

    private static String normalizarDoctorKey(String raw) {
        String s = safeTrim(raw);
        if (s.isBlank()) return "";

        s = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        s = s.toLowerCase(Locale.ROOT);
        s = s.replaceAll("(?i)^\\s*(doctor|doctora|dr\\.?|dra\\.?)\\s+", "");
        s = s.replaceAll("[^a-z0-9\\s]", " ");
        s = s.replaceAll("\\s+", " ").trim();

        return s;
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioRepository.findByUsername(principal.getName()).orElseThrow();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
