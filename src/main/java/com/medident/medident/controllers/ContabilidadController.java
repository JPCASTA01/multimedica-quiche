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
import com.medident.medident.model.NominaPagoHistorial;
import com.medident.medident.repositories.NominaPagoHistorialRepository;
import com.medident.medident.services.ContabilidadHonorariosService;
import com.medident.medident.services.ContabilidadGastosInternosService;
import com.medident.medident.services.ContabilidadNominaService;
import com.medident.medident.services.ContabilidadReporteMensualService;
import com.medident.medident.services.NominaBoletaEmailService;
import com.medident.medident.services.NominaBoletaPdfService;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/contabilidad")
public class ContabilidadController {
    private static final int DEFAULT_PAGE_SIZE = 25;

    private final ContabilidadHonorariosService contabilidadHonorariosService;
    private final ContabilidadGastosInternosService contabilidadGastosInternosService;
    private final ContabilidadNominaService contabilidadNominaService;
    private final ContabilidadReporteMensualService contabilidadReporteMensualService;
    private final NominaPagoHistorialRepository nominaPagoHistorialRepository;
    private final NominaBoletaPdfService nominaBoletaPdfService;
    private final NominaBoletaEmailService nominaBoletaEmailService;

    public ContabilidadController(ContabilidadHonorariosService contabilidadHonorariosService,
                                  ContabilidadGastosInternosService contabilidadGastosInternosService,
                                  ContabilidadNominaService contabilidadNominaService,
                                  ContabilidadReporteMensualService contabilidadReporteMensualService,
                                  NominaPagoHistorialRepository nominaPagoHistorialRepository,
                                  NominaBoletaPdfService nominaBoletaPdfService,
                                  NominaBoletaEmailService nominaBoletaEmailService) {
        this.contabilidadHonorariosService = contabilidadHonorariosService;
        this.contabilidadGastosInternosService = contabilidadGastosInternosService;
        this.contabilidadNominaService = contabilidadNominaService;
        this.contabilidadReporteMensualService = contabilidadReporteMensualService;
        this.nominaPagoHistorialRepository = nominaPagoHistorialRepository;
        this.nominaBoletaPdfService = nominaBoletaPdfService;
        this.nominaBoletaEmailService = nominaBoletaEmailService;
    }

    @GetMapping
    public String index() {
        return "contabilidad/index";
    }

    @GetMapping("/reporte-mensual")
    public String reporteMensual(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "modulo", required = false, defaultValue = "gastos-medicos") String modulo,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "25") int size,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            @RequestParam(value = "tf7", required = false) String tf7,
            @RequestParam(value = "tf8", required = false) String tf8,
            @RequestParam(value = "tf9", required = false) String tf9,
            @RequestParam(value = "tf10", required = false) String tf10,
            @RequestParam(value = "tf11", required = false) String tf11,
            Model model
    ) {
        YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
        ContabilidadReporteMensualService.ReporteMensualResultado reporte =
                contabilidadReporteMensualService.generarReporte(mes, modulo, null, null);

        List<ContabilidadReporteMensualService.ReporteMensualFila> filasFiltradas = applyTableFiltersReporteMensual(
                reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11
        );
        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Page<ContabilidadReporteMensualService.ReporteMensualFila> filasPage =
                paginateRows(filasFiltradas, currentPage, pageSize);

        List<ContabilidadReporteMensualService.ReporteMensualFila> filas = filasPage.getContent();
        BigDecimal totalFiltrado = sumTotalPacienteReporteMensual(filasFiltradas);
        Map<String, String> filtrosTabla = buildTableFiltersMapReporteMensual(tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11);

        model.addAttribute("mes", reporte.mes().toString());
        model.addAttribute("anioSeleccionado", reporte.mes().getYear());
        model.addAttribute("mesSeleccionado", reporte.mes().getMonthValue());
        model.addAttribute("aniosDisponibles", buildAniosDisponibles(reporte.mes().getYear()));
        model.addAttribute("desde", reporte.desde());
        model.addAttribute("hasta", reporte.hasta());
        model.addAttribute("moduloSeleccionado", reporte.moduloSeleccionado());
        model.addAttribute("moduloTitulo", reporteMensualModuloLabel(reporte.moduloSeleccionado()));

        model.addAttribute("dashboard", reporte.dashboard());
        model.addAttribute("volumenPorTipo", reporte.volumenPorTipo());

        model.addAttribute("filas", filas);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, filasPage.getTotalPages()));
        model.addAttribute("totalItems", filasPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildReporteMensualPageQuerySuffix(reporte.mes(), reporte.moduloSeleccionado(), filtrosTabla));
        model.addAttribute("totalFiltrado", totalFiltrado);
        model.addAttribute("registrosFiltrados", filasFiltradas.size());

        model.addAttribute("excelUrl", buildReporteMensualExportUrl("excel", reporte.mes(), reporte.moduloSeleccionado(), filtrosTabla));
        model.addAttribute("pdfUrl", buildReporteMensualExportUrl("pdf", reporte.mes(), reporte.moduloSeleccionado(), filtrosTabla));
        return "contabilidad/reporte-mensual";
    }

    private Page<ContabilidadReporteMensualService.ReporteMensualFila> paginateRows(
            List<ContabilidadReporteMensualService.ReporteMensualFila> rows,
            int page,
            int size
    ) {
        List<ContabilidadReporteMensualService.ReporteMensualFila> source = rows == null ? List.of() : rows;
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, size);
        int from = Math.min((safePage - 1) * safeSize, source.size());
        int to = Math.min(from + safeSize, source.size());
        List<ContabilidadReporteMensualService.ReporteMensualFila> content = source.subList(from, to);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        return new PageImpl<>(content, pageable, source.size());
    }

    @GetMapping("/reporte-mensual/excel")
    public ResponseEntity<byte[]> exportarReporteMensualExcel(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "modulo", required = false, defaultValue = "gastos-medicos") String modulo,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            @RequestParam(value = "tf7", required = false) String tf7,
            @RequestParam(value = "tf8", required = false) String tf8,
            @RequestParam(value = "tf9", required = false) String tf9,
            @RequestParam(value = "tf10", required = false) String tf10,
            @RequestParam(value = "tf11", required = false) String tf11
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadReporteMensualService.ReporteMensualResultado reporte =
                    contabilidadReporteMensualService.generarReporte(mes, modulo, null, null);
            List<ContabilidadReporteMensualService.ReporteMensualFila> filas = applyTableFiltersReporteMensual(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11
            );
            BigDecimal totalFiltrado = sumTotalPacienteReporteMensual(filas);

            var sheetResumen = workbook.createSheet("Resumen");
            var sheetDetalle = workbook.createSheet("Detalle");
            var sheetHonorarios = workbook.createSheet("Honorarios");

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);

            CellStyle sectionTitleStyle = workbook.createCellStyle();
            sectionTitleStyle.setAlignment(HorizontalAlignment.LEFT);
            sectionTitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            sectionTitleStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            sectionTitleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font sectionTitleFont = workbook.createFont();
            sectionTitleFont.setBold(true);
            sectionTitleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            sectionTitleFont.setFontHeightInPoints((short) 11);
            sectionTitleStyle.setFont(sectionTitleFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            CellStyle greenHeaderStyle = workbook.createCellStyle();
            greenHeaderStyle.cloneStyleFrom(headerStyle);
            greenHeaderStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_GREEN.getIndex());
            greenHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle redHeaderStyle = workbook.createCellStyle();
            redHeaderStyle.cloneStyleFrom(headerStyle);
            redHeaderStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_RED.getIndex());
            redHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            moneyStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            moneyStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            moneyStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            moneyStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            CellStyle textCellStyle = workbook.createCellStyle();
            textCellStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            try {
                byte[] logo = readLogoPngBytes();
                int picIdx = workbook.addPicture(logo, XSSFWorkbook.PICTURE_TYPE_PNG);
                var drawing = sheetResumen.createDrawingPatriarch();
                var anchor = workbook.getCreationHelper().createClientAnchor();
                anchor.setCol1(5);
                anchor.setRow1(0);
                anchor.setCol2(7);
                anchor.setRow2(3);
                drawing.createPicture(anchor, picIdx).resize(1.0);
            } catch (Exception ignored) {
            }

            int rr = 0;
            var t1 = sheetResumen.createRow(rr++);
            t1.createCell(0).setCellValue("Reporte Mensual de Ingresos por Paciente");
            t1.getCell(0).setCellStyle(titleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));

            var t2 = sheetResumen.createRow(rr++);
            t2.createCell(0).setCellValue("Periodo: " + reporte.desde() + " a " + reporte.hasta());
            sheetResumen.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));

            var t3 = sheetResumen.createRow(rr++);
            t3.createCell(0).setCellValue("Modulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()));
            sheetResumen.addMergedRegion(new CellRangeAddress(2, 2, 0, 4));

            rr++;
            String[] resumeCols = {"KPI", "Valor"};
            var rh = sheetResumen.createRow(rr++);
            for (int i = 0; i < resumeCols.length; i++) {
                var c = rh.createCell(i);
                c.setCellValue(resumeCols[i]);
                c.setCellStyle(headerStyle);
            }

            rr = writeResumenRow(sheetResumen, rr, "Total ingresado", reporte.dashboard().totalIngresado(), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Registros", BigDecimal.valueOf(reporte.dashboard().registros()), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Pacientes unicos", BigDecimal.valueOf(reporte.dashboard().pacientesUnicos()), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Ticket promedio", reporte.dashboard().ticketPromedio(), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Consultas", BigDecimal.valueOf(reporte.dashboard().consultas()), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Cirugias", BigDecimal.valueOf(reporte.dashboard().cirugias()), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Emergencias", BigDecimal.valueOf(reporte.dashboard().emergencias()), moneyStyle);
            rr = writeResumenRow(sheetResumen, rr, "Hospitalizaciones", BigDecimal.valueOf(reporte.dashboard().hospitalizaciones()), moneyStyle);

            rr++;
            var rubroTitle = sheetResumen.createRow(rr++);
            var rubroTitleCell = rubroTitle.createCell(0);
            rubroTitleCell.setCellValue("Desglose por Rubro");
            rubroTitleCell.setCellStyle(sectionTitleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(rubroTitle.getRowNum(), rubroTitle.getRowNum(), 0, 4));

            var rubroHeader = sheetResumen.createRow(rr++);
            var rubroH1 = rubroHeader.createCell(0);
            rubroH1.setCellValue("Rubro");
            rubroH1.setCellStyle(greenHeaderStyle);
            var rubroH2 = rubroHeader.createCell(1);
            rubroH2.setCellValue("Monto");
            rubroH2.setCellStyle(greenHeaderStyle);

            for (ContabilidadReporteMensualService.RubroBarra rubro : reporte.dashboard().rubros()) {
                var row = sheetResumen.createRow(rr++);
                var c0 = row.createCell(0);
                c0.setCellValue(rubro.nombre());
                c0.setCellStyle(textCellStyle);
                var c1 = row.createCell(1);
                c1.setCellValue(rubro.monto().doubleValue());
                c1.setCellStyle(moneyStyle);
            }

            int rd = 0;
            String[] cols = {
                    "Fecha", "Paciente", "Procedimiento", "Habitacion",
                    "Metodo Pago", "No. Boleta", "Hospitalizacion", "Honorarios",
                    "Laboratorios", "Farmacia Global", "Farmacia Publico", "Total Paciente"
            };
            var detailTitle = sheetDetalle.createRow(rd++);
            var detailTitleCell = detailTitle.createCell(0);
            detailTitleCell.setCellValue("Detalle de Ingresos por Paciente");
            detailTitleCell.setCellStyle(sectionTitleStyle);
            sheetDetalle.addMergedRegion(new CellRangeAddress(0, 0, 0, cols.length - 1));

            var detailInfo = sheetDetalle.createRow(rd++);
            detailInfo.createCell(0).setCellValue("Periodo: " + reporte.desde() + " a " + reporte.hasta() + " | Modulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()));
            sheetDetalle.addMergedRegion(new CellRangeAddress(1, 1, 0, cols.length - 1));

            var hd = sheetDetalle.createRow(rd++);
            for (int i = 0; i < cols.length; i++) {
                var c = hd.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
                var r = sheetDetalle.createRow(rd++);
                r.createCell(0).setCellValue(formatDateTime(fila.fecha()));
                r.createCell(1).setCellValue(nonNull(fila.pacienteNombre()));
                r.createCell(2).setCellValue(nonNull(fila.procedimiento()));
                r.createCell(3).setCellValue(nonNull(fila.habitacionNombre()));
                r.createCell(4).setCellValue(nonNull(fila.metodoPago()));
                r.createCell(5).setCellValue(nonNull(fila.boletaNumero()));
                setMoneyCell(r, 6, fila.hospitalizacion(), moneyStyle);
                setMoneyCell(r, 7, fila.honorarios(), moneyStyle);
                setMoneyCell(r, 8, fila.laboratorios(), moneyStyle);
                setMoneyCell(r, 9, fila.farmaciaGlobal(), moneyStyle);
                setMoneyCell(r, 10, fila.farmaciaPublico(), moneyStyle);
                setMoneyCell(r, 11, fila.totalPaciente(), moneyStyle);
                for (int i = 0; i <= 5; i++) {
                    var c = r.getCell(i);
                    if (c != null) {
                        c.setCellStyle(textCellStyle);
                    }
                }
            }

            var totalRow = sheetDetalle.createRow(rd++);
            var totalLabel = totalRow.createCell(10);
            totalLabel.setCellValue("TOTAL");
            totalLabel.setCellStyle(headerStyle);
            setMoneyCell(totalRow, 11, totalFiltrado, moneyStyle);

            int rhd = 0;
            var hTitle = sheetHonorarios.createRow(rhd++);
            var hTitleCell = hTitle.createCell(0);
            hTitleCell.setCellValue("Listado Detallado de Honorarios");
            hTitleCell.setCellStyle(sectionTitleStyle);
            sheetHonorarios.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            var hInfo = sheetHonorarios.createRow(rhd++);
            hInfo.createCell(0).setCellValue("Periodo: " + reporte.desde() + " a " + reporte.hasta() + " | Modulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()));
            sheetHonorarios.addMergedRegion(new CellRangeAddress(1, 1, 0, 8));

            String[] honorarioCols = {"Fecha", "Paciente", "Procedimiento", "Habitacion", "Doctor", "Rol/Cargo", "Origen", "Monto Honorario", "Metodo Pago"};
            var hHeader = sheetHonorarios.createRow(rhd++);
            for (int i = 0; i < honorarioCols.length; i++) {
                var c = hHeader.createCell(i);
                c.setCellValue(honorarioCols[i]);
                c.setCellStyle(redHeaderStyle);
            }

            BigDecimal totalHonorariosDetalle = BigDecimal.ZERO;
            for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
                List<ContabilidadReporteMensualService.HonorarioDetalle> honorarios = fila.honorariosDetalle();
                if (honorarios == null || honorarios.isEmpty()) {
                    var r = sheetHonorarios.createRow(rhd++);
                    r.createCell(0).setCellValue(formatDateTime(fila.fecha()));
                    r.createCell(1).setCellValue(nonNull(fila.pacienteNombre()));
                    r.createCell(2).setCellValue(nonNull(fila.procedimiento()));
                    r.createCell(3).setCellValue(nonNull(fila.habitacionNombre()));
                    r.createCell(4).setCellValue("SIN DETALLE");
                    r.createCell(5).setCellValue("");
                    r.createCell(6).setCellValue("");
                    setMoneyCell(r, 7, fila.honorarios(), moneyStyle);
                    r.createCell(8).setCellValue(nonNull(fila.metodoPago()));
                    totalHonorariosDetalle = totalHonorariosDetalle.add(fila.honorarios() == null ? BigDecimal.ZERO : fila.honorarios());
                    for (int i = 0; i <= 6; i++) {
                        var c = r.getCell(i);
                        if (c != null) {
                            c.setCellStyle(textCellStyle);
                        }
                    }
                    var c8 = r.getCell(8);
                    if (c8 != null) {
                        c8.setCellStyle(textCellStyle);
                    }
                    continue;
                }
                for (ContabilidadReporteMensualService.HonorarioDetalle honorario : honorarios) {
                    var r = sheetHonorarios.createRow(rhd++);
                    r.createCell(0).setCellValue(formatDateTime(fila.fecha()));
                    r.createCell(1).setCellValue(nonNull(fila.pacienteNombre()));
                    r.createCell(2).setCellValue(nonNull(fila.procedimiento()));
                    r.createCell(3).setCellValue(nonNull(fila.habitacionNombre()));
                    r.createCell(4).setCellValue(nonNull(honorario.doctorNombre()));
                    r.createCell(5).setCellValue(nonNull(honorario.cargo()));
                    r.createCell(6).setCellValue(nonNull(honorario.origen()));
                    setMoneyCell(r, 7, honorario.monto(), moneyStyle);
                    r.createCell(8).setCellValue(nonNull(fila.metodoPago()));
                    totalHonorariosDetalle = totalHonorariosDetalle.add(honorario.monto() == null ? BigDecimal.ZERO : honorario.monto());
                    for (int i = 0; i <= 6; i++) {
                        var c = r.getCell(i);
                        if (c != null) {
                            c.setCellStyle(textCellStyle);
                        }
                    }
                    var c8 = r.getCell(8);
                    if (c8 != null) {
                        c8.setCellStyle(textCellStyle);
                    }
                }
            }

            var hTotal = sheetHonorarios.createRow(rhd++);
            var hTotalLabel = hTotal.createCell(6);
            hTotalLabel.setCellValue("TOTAL HONORARIOS");
            hTotalLabel.setCellStyle(redHeaderStyle);
            setMoneyCell(hTotal, 7, totalHonorariosDetalle, moneyStyle);

            sheetDetalle.createFreezePane(0, 3);
            sheetHonorarios.createFreezePane(0, 3);
            for (int i = 0; i < cols.length; i++) {
                sheetDetalle.autoSizeColumn(i);
            }
            for (int i = 0; i < honorarioCols.length; i++) {
                sheetHonorarios.autoSizeColumn(i);
            }
            sheetResumen.autoSizeColumn(0);
            sheetResumen.autoSizeColumn(1);

            workbook.write(out);
            String filename = buildReporteMensualFileName(mes) + ".xlsx";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reporte-mensual/pdf")
    public ResponseEntity<byte[]> exportarReporteMensualPdf(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "modulo", required = false, defaultValue = "gastos-medicos") String modulo,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            @RequestParam(value = "tf7", required = false) String tf7,
            @RequestParam(value = "tf8", required = false) String tf8,
            @RequestParam(value = "tf9", required = false) String tf9,
            @RequestParam(value = "tf10", required = false) String tf10,
            @RequestParam(value = "tf11", required = false) String tf11
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadReporteMensualService.ReporteMensualResultado reporte =
                    contabilidadReporteMensualService.generarReporte(mes, modulo, null, null);
            List<ContabilidadReporteMensualService.ReporteMensualFila> filas = applyTableFiltersReporteMensual(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11
            );
            BigDecimal totalFiltrado = sumTotalPacienteReporteMensual(filas);

            Document document = new Document(PageSize.A3.rotate(), 20, 20, 16, 16);
            PdfWriter.getInstance(document, out);
            document.open();

            PdfEstiloInstitucional.addLogoSiDisponible(document, 120, 50, Element.ALIGN_LEFT);

            var titleFont = PdfEstiloInstitucional.titulo(14);
            var textFont = PdfEstiloInstitucional.subtitulo(9);
            var headerFont = PdfEstiloInstitucional.encabezadoTabla(8);
            var cellFont = PdfEstiloInstitucional.normal(8);

            Paragraph title = new Paragraph("Reporte Mensual de Ingresos por Paciente", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            Paragraph subtitle = new Paragraph("Periodo: " + reporte.desde() + " a " + reporte.hasta(), textFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(8f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{
                    1.2f, 1.1f, 1.1f, 1.6f, 2.0f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.2f
            });
            table.setWidthPercentage(100f);
            String[] headers = {
                    "Fecha", "Módulo", "Hab.", "Paciente", "Procedimiento", "Pago", "Boleta",
                    "Hosp.", "Honor.", "Lab.", "Farm. G", "Farm. P", "Total"
            };
            for (String h : headers) {
                addPdfHeader(table, h, headerFont);
            }

            for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
                addPdfCell(table, formatDateTime(fila.fecha()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, reporteMensualModuloLabel(fila.modulo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.habitacionNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.pacienteNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.procedimiento()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.metodoPago()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.boletaNumero()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, formatMoney(fila.hospitalizacion()), cellFont, Element.ALIGN_RIGHT);
                addPdfCell(table, formatMoney(fila.honorarios()), cellFont, Element.ALIGN_RIGHT);
                addPdfCell(table, formatMoney(fila.laboratorios()), cellFont, Element.ALIGN_RIGHT);
                addPdfCell(table, formatMoney(fila.farmaciaGlobal()), cellFont, Element.ALIGN_RIGHT);
                addPdfCell(table, formatMoney(fila.farmaciaPublico()), cellFont, Element.ALIGN_RIGHT);
                addPdfCell(table, formatMoney(fila.totalPaciente()), cellFont, Element.ALIGN_RIGHT);
            }
            document.add(table);

            Paragraph total = new Paragraph("Total filtrado: " + formatMoney(totalFiltrado), titleFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(8f);
            document.add(total);

            document.close();

            String filename = buildReporteMensualFileName(mes) + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reporte-gastos-internos")
    public String reporteGastosInternos(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "25") int size,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            Model model
    ) {
        YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
        ContabilidadGastosInternosService.ReporteGastosInternosResultado reporte =
                contabilidadGastosInternosService.generarReporte(mes);

        List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filasFiltradas =
                applyTableFiltersReporteGastosInternos(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);

        int currentPage = Math.max(1, page);
        int pageSize = (size == DEFAULT_PAGE_SIZE) ? DEFAULT_PAGE_SIZE : DEFAULT_PAGE_SIZE;
        Page<ContabilidadGastosInternosService.ReporteGastosInternosFila> filasPage =
                paginateRowsGastosInternos(filasFiltradas, currentPage, pageSize);

        List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filas = filasPage.getContent();
        BigDecimal totalFiltrado = sumMontoReporteGastosInternos(filasFiltradas);
        Map<String, String> filtrosTabla = buildTableFiltersMapReporteGastosInternos(tf0, tf1, tf2, tf3, tf4, tf5, tf6);

        model.addAttribute("mes", reporte.mes().toString());
        model.addAttribute("anioSeleccionado", reporte.mes().getYear());
        model.addAttribute("mesSeleccionado", reporte.mes().getMonthValue());
        model.addAttribute("aniosDisponibles", buildAniosDisponibles(reporte.mes().getYear()));
        model.addAttribute("desde", reporte.desde());
        model.addAttribute("hasta", reporte.hasta());

        model.addAttribute("dashboard", reporte.dashboard());
        model.addAttribute("categorias", reporte.categorias());
        model.addAttribute("metodosCatalogo", contabilidadGastosInternosService.metodosCatalogo());
        model.addAttribute("comprobantesCatalogo", contabilidadGastosInternosService.comprobantesCatalogo());

        model.addAttribute("filas", filas);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, filasPage.getTotalPages()));
        model.addAttribute("totalItems", filasPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", buildReporteGastosInternosPageQuerySuffix(reporte.mes(), filtrosTabla));
        model.addAttribute("totalFiltrado", totalFiltrado);
        model.addAttribute("registrosFiltrados", filasFiltradas.size());

        model.addAttribute("excelUrl", buildReporteGastosInternosExportUrl("excel", reporte.mes(), filtrosTabla));
        model.addAttribute("pdfUrl", buildReporteGastosInternosExportUrl("pdf", reporte.mes(), filtrosTabla));
        return "contabilidad/reporte-gastos-internos";
    }

    @PostMapping("/reporte-gastos-internos/categoria")
    public String registrarCategoriaGastoInterno(
            @RequestParam(value = "nombreCategoria", required = false) String nombreCategoria,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            RedirectAttributes redirectAttributes
    ) {
        ContabilidadGastosInternosService.RegistroCategoriaResultado resultado =
                contabilidadGastosInternosService.registrarCategoria(nombreCategoria);
        if (resultado.ok()) {
            redirectAttributes.addFlashAttribute("success", resultado.mensaje());
        } else {
            redirectAttributes.addFlashAttribute("error", resultado.mensaje());
        }
        return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
    }

    @PostMapping("/reporte-gastos-internos/item")
    public String registrarItemGastoInterno(
            @RequestParam(value = "proveedor", required = false) String proveedor,
            @RequestParam(value = "metodo", required = false) String metodo,
            @RequestParam(value = "tipoComprobante", required = false) String tipoComprobante,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam(value = "monto", required = false) String montoRaw,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            RedirectAttributes redirectAttributes
    ) {
        ContabilidadGastosInternosService.RegistroItemResultado resultado =
                contabilidadGastosInternosService.registrarItem(
                        proveedor,
                        metodo,
                        tipoComprobante,
                        categoriaId,
                        descripcion,
                        parseMoney(montoRaw)
                );
        if (resultado.ok()) {
            redirectAttributes.addFlashAttribute("success", resultado.mensaje());
        } else {
            redirectAttributes.addFlashAttribute("error", resultado.mensaje());
        }
        return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
    }

    @PostMapping("/reporte-gastos-internos/item/editar")
    public String editarItemGastoInterno(
            @RequestParam(value = "itemId", required = false) Long itemId,
            @RequestParam(value = "proveedor", required = false) String proveedor,
            @RequestParam(value = "metodo", required = false) String metodo,
            @RequestParam(value = "tipoComprobante", required = false) String tipoComprobante,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam(value = "monto", required = false) String montoRaw,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            RedirectAttributes redirectAttributes
    ) {
        ContabilidadGastosInternosService.RegistroItemResultado resultado =
                contabilidadGastosInternosService.editarItem(
                        itemId,
                        proveedor,
                        metodo,
                        tipoComprobante,
                        categoriaId,
                        descripcion,
                        parseMoney(montoRaw)
                );
        if (resultado.ok()) {
            redirectAttributes.addFlashAttribute("success", resultado.mensaje());
        } else {
            redirectAttributes.addFlashAttribute("error", resultado.mensaje());
        }
        return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
    }

    @PostMapping("/reporte-gastos-internos/item/eliminar")
    public String eliminarItemGastoInterno(
            @RequestParam(value = "itemId", required = false) Long itemId,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            RedirectAttributes redirectAttributes
    ) {
        ContabilidadGastosInternosService.RegistroItemResultado resultado =
                contabilidadGastosInternosService.eliminarItem(itemId);
        if (resultado.ok()) {
            redirectAttributes.addFlashAttribute("success", resultado.mensaje());
        } else {
            redirectAttributes.addFlashAttribute("error", resultado.mensaje());
        }
        return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
    }

    @GetMapping("/reporte-gastos-internos/plantilla")
    public ResponseEntity<byte[]> descargarPlantillaGastosInternos() {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Plantilla Gastos Internos");

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            CellStyle textCellStyle = workbook.createCellStyle();
            textCellStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            String[] headers = {"Proveedor", "Metodo", "F/R", "Categoria", "Descripcion", "Monto"};
            var headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
            }

            for (int r = 1; r <= 300; r++) {
                var row = sheet.createRow(r);
                for (int c = 0; c < headers.length; c++) {
                    row.createCell(c).setCellStyle(textCellStyle);
                }
            }

            List<String> categorias = contabilidadGastosInternosService.categoriasDisponibles()
                    .stream()
                    .map(ContabilidadGastosInternosService.CategoriaDto::nombre)
                    .filter(v -> v != null && !v.isBlank())
                    .toList();

            DataValidationHelper helper = sheet.getDataValidationHelper();
            DataValidationConstraint metodoConstraint = helper.createExplicitListConstraint(new String[]{"Efectivo", "Tarjeta", "Transferencia"});
            DataValidationConstraint frConstraint = helper.createExplicitListConstraint(new String[]{"Factura", "Recibo"});
            DataValidationConstraint categoriaConstraint = helper.createExplicitListConstraint(categorias.toArray(String[]::new));

            DataValidation metodoValidation = helper.createValidation(metodoConstraint, new CellRangeAddressList(1, 300, 1, 1));
            DataValidation frValidation = helper.createValidation(frConstraint, new CellRangeAddressList(1, 300, 2, 2));
            DataValidation categoriaValidation = helper.createValidation(categoriaConstraint, new CellRangeAddressList(1, 300, 3, 3));
            metodoValidation.setSuppressDropDownArrow(true);
            frValidation.setSuppressDropDownArrow(true);
            categoriaValidation.setSuppressDropDownArrow(true);
            sheet.addValidationData(metodoValidation);
            sheet.addValidationData(frValidation);
            sheet.addValidationData(categoriaValidation);

            sheet.setColumnWidth(0, 28 * 256);
            sheet.setColumnWidth(1, 16 * 256);
            sheet.setColumnWidth(2, 14 * 256);
            sheet.setColumnWidth(3, 22 * 256);
            sheet.setColumnWidth(4, 42 * 256);
            sheet.setColumnWidth(5, 16 * 256);

            workbook.write(out);
            String filename = "Plantilla Gastos Internos - Multimedica Quiche.xlsx";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/reporte-gastos-internos/importar")
    public String importarPlantillaGastosInternos(
            @RequestParam(value = "archivo", required = false) MultipartFile archivo,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            RedirectAttributes redirectAttributes
    ) {
        if (archivo == null || archivo.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Debes seleccionar un archivo Excel (.xlsx).");
            return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
        }

        try {
            ContabilidadGastosInternosService.ImportacionResultado resultado =
                    contabilidadGastosInternosService.importarPlantilla(archivo.getInputStream());

            String resumen = "Importacion completada: " + resultado.importados() + " registros importados";
            if (resultado.errores() > 0) {
                resumen += ", " + resultado.errores() + " con error.";
                if (resultado.detalleErrores() != null && !resultado.detalleErrores().isEmpty()) {
                    int limite = Math.min(3, resultado.detalleErrores().size());
                    resumen += " Detalle: " + String.join(" | ", resultado.detalleErrores().subList(0, limite));
                }
                redirectAttributes.addFlashAttribute("error", resumen);
            } else {
                redirectAttributes.addFlashAttribute("success", resumen + ".");
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "No fue posible importar la plantilla.");
        }

        return "redirect:" + buildReporteGastosInternosRedirect(resolveReporteMensualYearMonth(null, anio, mesNumero));
    }

    @GetMapping("/reporte-gastos-internos/excel")
    public ResponseEntity<byte[]> exportarReporteGastosInternosExcel(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadGastosInternosService.ReporteGastosInternosResultado reporte =
                    contabilidadGastosInternosService.generarReporte(mes);
            List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filas =
                    applyTableFiltersReporteGastosInternos(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);

            BigDecimal totalFiltrado = sumMontoReporteGastosInternos(filas);
            var sheetResumen = workbook.createSheet("Resumen");
            var sheetDetalle = workbook.createSheet("Detalle");

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            headerStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            CellStyle textCellStyle = workbook.createCellStyle();
            textCellStyle.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            textCellStyle.setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.cloneStyleFrom(textCellStyle);
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);

            int resumenRow = 0;
            var t0 = sheetResumen.createRow(resumenRow++);
            t0.createCell(0).setCellValue("REPORTE DE GASTOS INTERNOS - MULTIMEDICA QUICHE");
            t0.getCell(0).setCellStyle(titleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

            resumenRow++;
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Periodo", BigDecimal.ZERO, textCellStyle);
            sheetResumen.getRow(resumenRow - 1).getCell(1).setCellValue(reporte.dashboard().tituloPeriodo());

            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Total Gastado", totalFiltrado, moneyStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Registros", BigDecimal.valueOf(filas.size()), textCellStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Proveedores Unicos", BigDecimal.valueOf(reporte.dashboard().proveedoresUnicos()), textCellStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Ticket Promedio", reporte.dashboard().ticketPromedio(), moneyStyle);

            String[] headers = {"Fecha", "Proveedor", "Metodo", "F/R", "Categoria", "Descripcion", "Monto"};
            var headerRow = sheetDetalle.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
                var row = sheetDetalle.createRow(rowIdx++);
                row.createCell(0).setCellValue(fila.fechaRegistro() == null ? "" : fila.fechaRegistro().format(fmt));
                row.createCell(1).setCellValue(nonNull(fila.proveedor()));
                row.createCell(2).setCellValue(nonNull(fila.metodo()));
                row.createCell(3).setCellValue(nonNull(fila.tipoComprobante()));
                row.createCell(4).setCellValue(nonNull(fila.categoria()));
                row.createCell(5).setCellValue(nonNull(fila.descripcion()));
                setMoneyCell(row, 6, fila.monto(), moneyStyle);

                for (int i = 0; i <= 5; i++) {
                    row.getCell(i).setCellStyle(textCellStyle);
                }
            }

            for (int i = 0; i < 7; i++) {
                sheetDetalle.autoSizeColumn(i);
            }
            for (int i = 0; i < 4; i++) {
                sheetResumen.autoSizeColumn(i);
            }

            workbook.write(out);
            String filename = buildReporteGastosInternosFileName(mes) + ".xlsx";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reporte-gastos-internos/pdf")
    public ResponseEntity<byte[]> exportarReporteGastosInternosPdf(
            @RequestParam(value = "mes", required = false) String mesStr,
            @RequestParam(value = "anio", required = false) Integer anio,
            @RequestParam(value = "mesNumero", required = false) Integer mesNumero,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadGastosInternosService.ReporteGastosInternosResultado reporte =
                    contabilidadGastosInternosService.generarReporte(mes);
            List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filas =
                    applyTableFiltersReporteGastosInternos(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);

            BigDecimal totalFiltrado = sumMontoReporteGastosInternos(filas);

            Document document = new Document(PageSize.A4.rotate(), 18f, 18f, 20f, 18f);
            PdfWriter.getInstance(document, out);
            document.open();
            PdfEstiloInstitucional.addLogoSiDisponible(document, 130f, 48f, Element.ALIGN_CENTER);
            document.add(new Paragraph(" "));

            com.itextpdf.text.Font titleFont = PdfEstiloInstitucional.titulo(15);
            com.itextpdf.text.Font headerFont = PdfEstiloInstitucional.encabezadoTabla(9);
            com.itextpdf.text.Font cellFont = PdfEstiloInstitucional.normal(8);

            Paragraph title = new Paragraph("Reporte de Gastos Internos", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            Paragraph subtitle = new Paragraph("Periodo: " + reporte.desde() + " a " + reporte.hasta(), cellFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(8f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.4f, 2f, 1.2f, 1f, 1.3f, 2.2f, 1.1f});
            table.setWidthPercentage(100f);
            String[] headers = {"Fecha", "Proveedor", "Metodo", "F/R", "Categoria", "Descripcion", "Monto"};
            for (String h : headers) {
                addPdfHeader(table, h, headerFont);
            }

            for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
                addPdfCell(table, formatDateTime(fila.fechaRegistro()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.proveedor()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.metodo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.tipoComprobante()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.categoria()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.descripcion()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, formatMoney(fila.monto()), cellFont, Element.ALIGN_RIGHT);
            }
            document.add(table);

            Paragraph total = new Paragraph("Total filtrado: " + formatMoney(totalFiltrado), titleFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(8f);
            document.add(total);
            document.close();

            String filename = buildReporteGastosInternosFileName(mes) + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/honorarios-medicos")
    public String honorariosMedicos(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "rol", required = false) String rol,
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            Model model
    ) {
        String periodoNorm = normalizePeriodo(periodo);
        LocalDate hoy = LocalDate.now();
        LocalDate desde;
        LocalDate hasta;

        if ("rango".equalsIgnoreCase(periodoNorm)) {
            desde = parseDateOrDefault(desdeStr, hoy);
            hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }
        } else {
            desde = parseDateOrDefault(desdeStr, hoy);
            hasta = desde;
        }

        ContabilidadHonorariosService.ReporteResultado reporte =
                contabilidadHonorariosService.generarReporte(desde, hasta, rol, doctorId);
        List<ContabilidadHonorariosService.HonorarioFila> filasFiltradas = applyTableFilters(
                reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6
        );
        List<HonorarioGrupoVista> gruposFiltrados = agruparHonorariosPorDoctor(filasFiltradas);
        BigDecimal totalFiltrado = sumMonto(filasFiltradas);
        Map<String, String> tableFilters = buildTableFiltersMap(tf0, tf1, tf2, tf3, tf4, tf5, tf6);

        model.addAttribute("periodo", periodoNorm);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("rolSeleccionado", reporte.rolSeleccionado());
        model.addAttribute("doctorIdSeleccionado", reporte.doctorIdSeleccionado());
        model.addAttribute("rolesDisponibles", reporte.rolesDisponibles());
        model.addAttribute("doctoresDisponibles", reporte.doctoresDisponibles());
        model.addAttribute("filas", filasFiltradas);
        model.addAttribute("grupos", gruposFiltrados);
        model.addAttribute("total", totalFiltrado);

        model.addAttribute("excelUrl", buildExportUrl("excel", periodoNorm, desde, hasta, reporte.rolSeleccionado(), reporte.doctorIdSeleccionado(), tableFilters));
        model.addAttribute("pdfUrl", buildExportUrl("pdf", periodoNorm, desde, hasta, reporte.rolSeleccionado(), reporte.doctorIdSeleccionado(), tableFilters));
        return "contabilidad/honorarios-medicos";
    }

    @GetMapping("/nomina")
    public String nomina(@RequestParam(value = "periodo", required = false, defaultValue = "mensual") String periodo,
                         @RequestParam(value = "fechaBase", required = false) String fechaBase,
                         @RequestParam(value = "mes", required = false) String mes,
                         @RequestParam(value = "mesDesde", required = false) String mesDesde,
                         @RequestParam(value = "mesHasta", required = false) String mesHasta,
                         Model model) {

        NominaPeriodoResolved resolved = resolveNominaPeriodo(periodo, fechaBase, mes, mesDesde, mesHasta);
        ContabilidadNominaService.NominaVista vista = contabilidadNominaService.cargarVista(resolved.desde(), resolved.hasta());

        model.addAttribute("periodo", resolved.periodo());
        model.addAttribute("fechaBase", resolved.fechaBase());
        model.addAttribute("mes", resolved.mes());
        model.addAttribute("mesDesde", resolved.mesDesde());
        model.addAttribute("mesHasta", resolved.mesHasta());
        model.addAttribute("desde", resolved.desde());
        model.addAttribute("hasta", resolved.hasta());
        model.addAttribute("preview", vista.preview());
        model.addAttribute("totalPreview", vista.totalPreview());

        model.addAttribute("historialUrl", "/contabilidad/nomina/historial?periodo=" + resolved.periodo()
                + "&fechaBase=" + resolved.fechaBase()
                + "&mes=" + resolved.mes()
                + "&mesDesde=" + resolved.mesDesde()
                + "&mesHasta=" + resolved.mesHasta());

        return "contabilidad/nomina-v2";
    }

    @GetMapping("/nomina/historial")
    public String historialNomina(@RequestParam(value = "periodo", required = false, defaultValue = "mensual") String periodo,
                                  @RequestParam(value = "fechaBase", required = false) String fechaBase,
                                  @RequestParam(value = "mes", required = false) String mes,
                                  @RequestParam(value = "mesDesde", required = false) String mesDesde,
                                  @RequestParam(value = "mesHasta", required = false) String mesHasta,
                                  Model model) {

        NominaPeriodoResolved resolved = resolveNominaPeriodo(periodo, fechaBase, mes, mesDesde, mesHasta);
        List<NominaPagoHistorial> historial = nominaPagoHistorialRepository
                .findByPeriodoDesdeGreaterThanEqualAndPeriodoHastaLessThanEqualOrderByFechaConfirmacionDesc(
                        resolved.desde(),
                        resolved.hasta()
                );

        model.addAttribute("periodo", resolved.periodo());
        model.addAttribute("fechaBase", resolved.fechaBase());
        model.addAttribute("mes", resolved.mes());
        model.addAttribute("mesDesde", resolved.mesDesde());
        model.addAttribute("mesHasta", resolved.mesHasta());
        model.addAttribute("desde", resolved.desde());
        model.addAttribute("hasta", resolved.hasta());
        model.addAttribute("historial", historial);

        model.addAttribute("nominaUrl", "/contabilidad/nomina?periodo=" + resolved.periodo()
                + "&fechaBase=" + resolved.fechaBase()
                + "&mes=" + resolved.mes()
                + "&mesDesde=" + resolved.mesDesde()
                + "&mesHasta=" + resolved.mesHasta());

        return "contabilidad/nomina-historial";
    }

    @PostMapping("/nomina/confirmar")
    public String confirmarNomina(@RequestParam(value = "periodo", required = false, defaultValue = "mensual") String periodo,
                                  @RequestParam(value = "fechaBase", required = false) String fechaBase,
                                  @RequestParam(value = "mes", required = false) String mes,
                                  @RequestParam(value = "mesDesde", required = false) String mesDesde,
                                  @RequestParam(value = "mesHasta", required = false) String mesHasta,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {

        NominaPeriodoResolved resolved = resolveNominaPeriodo(periodo, fechaBase, mes, mesDesde, mesHasta);
        Map<Long, ContabilidadNominaService.AjusteNomina> ajustes = parseAjustes(request);
        ContabilidadNominaService.ConfirmacionResultado resultado = contabilidadNominaService.confirmarNomina(resolved.desde(), resolved.hasta(), ajustes);

        if (resultado.registros() > 0) {
            ra.addFlashAttribute("successMessage", "Nomina confirmada. Registros: " + resultado.registros()
                    + " | Total: Q. " + formatMoneyNumber(resultado.totalGeneral()) + ".");
        } else {
            ra.addFlashAttribute("errorMessage", "No se encontraron registros validos para confirmar nomina.");
        }

        return buildNominaRedirect(resolved);
    }

    @PostMapping("/nomina/enviar-boletas")
    public String enviarBoletas(@RequestParam(value = "periodo", required = false, defaultValue = "mensual") String periodo,
                                @RequestParam(value = "fechaBase", required = false) String fechaBase,
                                @RequestParam(value = "mes", required = false) String mes,
                                @RequestParam(value = "mesDesde", required = false) String mesDesde,
                                @RequestParam(value = "mesHasta", required = false) String mesHasta,
                                RedirectAttributes ra) {

        NominaPeriodoResolved resolved = resolveNominaPeriodo(periodo, fechaBase, mes, mesDesde, mesHasta);
        NominaBoletaEmailService.EnvioResultado resultado = nominaBoletaEmailService.enviarBoletas(resolved.desde(), resolved.hasta());

        String resumen = "Boletas procesadas. Enviadas: " + resultado.enviadas()
                + " | Fallidas: " + resultado.fallidas()
                + " | Omitidas: " + resultado.omitidas() + ".";

        if (resultado.enviadas() > 0) {
            ra.addFlashAttribute("successMessage", resumen);
        } else {
            ra.addFlashAttribute("errorMessage", resumen);
        }

        if (resultado.errores() != null && !resultado.errores().isEmpty()) {
            int limite = Math.min(3, resultado.errores().size());
            String detalle = String.join(" | ", resultado.errores().subList(0, limite));
            ra.addFlashAttribute("errorMessage", resumen + " Detalle: " + detalle);
        }

        return buildNominaRedirect(resolved);
    }

    @GetMapping("/nomina/boleta/{id}/pdf")
    public ResponseEntity<byte[]> imprimirBoletaNomina(@PathVariable("id") Long id) {
        Optional<NominaPagoHistorial> itemOpt = nominaPagoHistorialRepository.findById(id);
        if (itemOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        NominaPagoHistorial item = itemOpt.get();

        try {
            byte[] pdf = nominaBoletaPdfService.generarBoleta(item);
            String filename = nominaBoletaPdfService.construirNombreArchivo(item);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/honorarios-medicos/excel")
    public ResponseEntity<byte[]> exportarHonorariosExcel(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "rol", required = false) String rol,
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String periodoNorm = normalizePeriodo(periodo);
            LocalDate hoy = LocalDate.now();
            LocalDate desde = parseDateOrDefault(desdeStr, hoy);
            LocalDate hasta = "rango".equalsIgnoreCase(periodoNorm) ? parseDateOrDefault(hastaStr, hoy) : desde;
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }

            ContabilidadHonorariosService.ReporteResultado reporte =
                    contabilidadHonorariosService.generarReporte(desde, hasta, rol, doctorId);
            List<ContabilidadHonorariosService.HonorarioFila> filasFiltradas = applyTableFilters(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6
            );
            List<HonorarioGrupoVista> gruposFiltrados = agruparHonorariosPorDoctor(filasFiltradas);
            BigDecimal totalFiltrado = sumMonto(filasFiltradas);

            var sheet = workbook.createSheet("Honorarios");

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font subtitleFont = workbook.createFont();
            subtitleFont.setFontHeightInPoints((short) 10);
            subtitleStyle.setFont(subtitleFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);

            CellStyle groupStyle = workbook.createCellStyle();
            groupStyle.cloneStyleFrom(headerStyle);
            groupStyle.setAlignment(HorizontalAlignment.LEFT);

            CellStyle subtotalLabelStyle = workbook.createCellStyle();
            subtotalLabelStyle.cloneStyleFrom(headerStyle);
            subtotalLabelStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
            subtotalLabelStyle.setFont(titleFont);
            subtotalLabelStyle.setAlignment(HorizontalAlignment.RIGHT);

            CellStyle subtotalMoneyStyle = workbook.createCellStyle();
            subtotalMoneyStyle.cloneStyleFrom(moneyStyle);
            subtotalMoneyStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
            subtotalMoneyStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            int rowIdx = 0;
            try {
                byte[] logo = readLogoPngBytes();
                int picIdx = workbook.addPicture(logo, XSSFWorkbook.PICTURE_TYPE_PNG);
                var drawing = sheet.createDrawingPatriarch();
                var anchor = workbook.getCreationHelper().createClientAnchor();
                anchor.setCol1(0);
                anchor.setRow1(0);
                anchor.setCol2(1);
                anchor.setRow2(3);
                drawing.createPicture(anchor, picIdx).resize(1.1);
            } catch (Exception ignored) {
            }

            var rTitle = sheet.createRow(rowIdx++);
            rTitle.createCell(1).setCellValue("Reporte de Honorarios Medicos");
            rTitle.getCell(1).setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 1, 6));

            var rSub = sheet.createRow(rowIdx++);
            rSub.createCell(1).setCellValue("Periodo: " + desde + " a " + hasta);
            rSub.getCell(1).setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 1, 6));

            rowIdx++;
            var header = sheet.createRow(rowIdx++);
            String[] cols = {"Fecha", "Doctor", "Especialidad", "Modulo", "Habitacion", "Paciente", "Monto"};
            for (int i = 0; i < cols.length; i++) {
                var c = header.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            for (HonorarioGrupoVista grupo : gruposFiltrados) {
                var groupRow = sheet.createRow(rowIdx++);
                var groupCell = groupRow.createCell(0);
                StringBuilder groupLabel = new StringBuilder("Dr: ").append(nonNull(grupo.doctorNombre()));
                if (grupo.especialidad() != null && !grupo.especialidad().isBlank()) {
                    groupLabel.append(" | Especialidad: ").append(grupo.especialidad());
                }
                groupCell.setCellValue(groupLabel.toString());
                groupCell.setCellStyle(groupStyle);
                for (int i = 1; i <= 6; i++) {
                    var extraCell = groupRow.createCell(i);
                    extraCell.setCellStyle(groupStyle);
                }
                sheet.addMergedRegion(new CellRangeAddress(groupRow.getRowNum(), groupRow.getRowNum(), 0, 6));

                for (ContabilidadHonorariosService.HonorarioFila fila : grupo.filas()) {
                    var r = sheet.createRow(rowIdx++);
                    r.createCell(0).setCellValue(formatDateTime(fila.fecha()));
                    r.createCell(1).setCellValue(nonNull(fila.doctorNombre()));
                    r.createCell(2).setCellValue(nonNull(fila.cargo()));
                    r.createCell(3).setCellValue(nonNull(fila.modulo()));
                    r.createCell(4).setCellValue(nonNull(fila.habitacionNombre()));
                    r.createCell(5).setCellValue(nonNull(fila.pacienteNombre()));
                    var montoCell = r.createCell(6);
                    montoCell.setCellValue((fila.monto() == null ? BigDecimal.ZERO : fila.monto()).doubleValue());
                    montoCell.setCellStyle(moneyStyle);
                }

                var subtotalRow = sheet.createRow(rowIdx++);
                for (int i = 0; i <= 5; i++) {
                    var cell = subtotalRow.createCell(i);
                    cell.setCellStyle(subtotalLabelStyle);
                }
                subtotalRow.getCell(0).setCellValue("Subtotal Dr");
                sheet.addMergedRegion(new CellRangeAddress(subtotalRow.getRowNum(), subtotalRow.getRowNum(), 0, 5));
                var subtotalCell = subtotalRow.createCell(6);
                subtotalCell.setCellValue((grupo.subtotal() == null ? BigDecimal.ZERO : grupo.subtotal()).doubleValue());
                subtotalCell.setCellStyle(subtotalMoneyStyle);
            }

            rowIdx++;
            var totalRow = sheet.createRow(rowIdx);
            totalRow.createCell(5).setCellValue("TOTAL");
            var totalCell = totalRow.createCell(6);
            totalCell.setCellValue(totalFiltrado.doubleValue());
            totalCell.setCellStyle(moneyStyle);

            for (int i = 0; i <= 6; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            String filename = "honorarios_medicos_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/honorarios-medicos/pdf")
    public ResponseEntity<byte[]> exportarHonorariosPdf(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "rol", required = false) String rol,
            @RequestParam(value = "doctorId", required = false) Long doctorId,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            String periodoNorm = normalizePeriodo(periodo);
            LocalDate hoy = LocalDate.now();
            LocalDate desde = parseDateOrDefault(desdeStr, hoy);
            LocalDate hasta = "rango".equalsIgnoreCase(periodoNorm) ? parseDateOrDefault(hastaStr, hoy) : desde;
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }

            ContabilidadHonorariosService.ReporteResultado reporte =
                    contabilidadHonorariosService.generarReporte(desde, hasta, rol, doctorId);
            List<ContabilidadHonorariosService.HonorarioFila> filasFiltradas = applyTableFilters(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6
            );
            List<HonorarioGrupoVista> gruposFiltrados = agruparHonorariosPorDoctor(filasFiltradas);
            BigDecimal totalFiltrado = sumMonto(filasFiltradas);

            Document document = new Document(PageSize.A4.rotate(), 24, 24, 20, 20);
            PdfWriter.getInstance(document, out);
            document.open();

            PdfEstiloInstitucional.addLogoSiDisponible(document, 120, 50, Element.ALIGN_LEFT);

            var titleFont = PdfEstiloInstitucional.titulo(15);
            var textFont = PdfEstiloInstitucional.subtitulo(9);
            var headerFont = PdfEstiloInstitucional.encabezadoTabla(9);
            var cellFont = PdfEstiloInstitucional.normal(9);
            var groupFont = PdfEstiloInstitucional.encabezadoTabla(9);
            var subtotalLabelFont = PdfEstiloInstitucional.negrita(9);
            var subtotalValueFont = PdfEstiloInstitucional.negrita(9);
            var totalFont = PdfEstiloInstitucional.negrita(11);

            Paragraph title = new Paragraph("Reporte de Honorarios Medicos", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("Periodo: " + desde + " a " + hasta, textFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 1.7f, 1.4f, 1.1f, 1.3f, 1.7f, 1.1f});
            table.setWidthPercentage(100f);

            addPdfHeader(table, "Fecha", headerFont);
            addPdfHeader(table, "Doctor", headerFont);
            addPdfHeader(table, "Especialidad", headerFont);
            addPdfHeader(table, "Modulo", headerFont);
            addPdfHeader(table, "Habitacion", headerFont);
            addPdfHeader(table, "Paciente", headerFont);
            addPdfHeader(table, "Monto", headerFont);

            for (HonorarioGrupoVista grupo : gruposFiltrados) {
                StringBuilder groupLabel = new StringBuilder("Dr: ").append(nonNull(grupo.doctorNombre()));
                if (grupo.especialidad() != null && !grupo.especialidad().isBlank()) {
                    groupLabel.append(" | Especialidad: ").append(grupo.especialidad());
                }
                addPdfSpanCell(table, groupLabel.toString(), groupFont, Element.ALIGN_LEFT, 7, PdfEstiloInstitucional.COLOR_BANNER);

                for (ContabilidadHonorariosService.HonorarioFila fila : grupo.filas()) {
                    addPdfCell(table, formatDateTime(fila.fecha()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, nonNull(fila.doctorNombre()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, nonNull(fila.cargo()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, nonNull(fila.modulo()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, nonNull(fila.habitacionNombre()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, nonNull(fila.pacienteNombre()), cellFont, Element.ALIGN_LEFT);
                    addPdfCell(table, formatMoney(fila.monto()), cellFont, Element.ALIGN_RIGHT);
                }

                addPdfSpanCell(table, "Subtotal Dr", subtotalLabelFont, Element.ALIGN_RIGHT, 6, new BaseColor(238, 242, 247));
                addPdfCell(table, formatMoney(grupo.subtotal()), subtotalValueFont, Element.ALIGN_RIGHT, new BaseColor(238, 242, 247));
            }

            document.add(table);

            Paragraph total = new Paragraph("Total honorarios: " + formatMoney(totalFiltrado), totalFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(10f);
            document.add(total);

            document.close();

            String filename = "honorarios_medicos_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private int writeResumenRow(org.apache.poi.ss.usermodel.Sheet sheet, int rowIdx, String label, BigDecimal value, CellStyle moneyStyle) {
        var row = sheet.createRow(rowIdx++);
        row.createCell(0).setCellValue(label);
        var cell = row.createCell(1);
        cell.setCellValue(value == null ? 0D : value.doubleValue());
        cell.setCellStyle(moneyStyle);
        return rowIdx;
    }

    private void setMoneyCell(org.apache.poi.ss.usermodel.Row row, int idx, BigDecimal value, CellStyle moneyStyle) {
        var cell = row.createCell(idx);
        cell.setCellValue((value == null ? BigDecimal.ZERO : value).doubleValue());
        cell.setCellStyle(moneyStyle);
    }

    private String reporteMensualModuloLabel(String modulo) {
        if (modulo == null) {
            return "";
        }
        return "emergencia".equalsIgnoreCase(modulo) ? "Emergencia" : "Gastos Médicos";
    }

    private String buildReporteMensualExportUrl(String formato,
                                                YearMonth mes,
                                                String modulo,
                                                Map<String, String> tableFilters) {
        int anio = mes == null ? YearMonth.now().getYear() : mes.getYear();
        int mesNumero = mes == null ? YearMonth.now().getMonthValue() : mes.getMonthValue();
        StringBuilder url = new StringBuilder("/contabilidad/reporte-mensual/")
                .append(formato)
                .append("?mes=").append(mes)
                .append("&anio=").append(anio)
                .append("&mesNumero=").append(mesNumero)
                .append("&modulo=").append(URLEncoder.encode(modulo == null ? "gastos-medicos" : modulo, StandardCharsets.UTF_8));
        if (tableFilters != null) {
            for (Map.Entry<String, String> entry : tableFilters.entrySet()) {
                if (entry.getValue() == null || entry.getValue().isBlank()) {
                    continue;
                }
                url.append("&")
                        .append(entry.getKey())
                        .append("=")
                        .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }
        return url.toString();
    }

    private String buildReporteMensualPageQuerySuffix(YearMonth mes,
                                                      String modulo,
                                                      Map<String, String> tableFilters) {
        int anio = mes == null ? YearMonth.now().getYear() : mes.getYear();
        int mesNumero = mes == null ? YearMonth.now().getMonthValue() : mes.getMonthValue();

        StringBuilder out = new StringBuilder();
        out.append("&mes=").append(URLEncoder.encode(mes == null ? YearMonth.now().toString() : mes.toString(), StandardCharsets.UTF_8));
        out.append("&anio=").append(anio);
        out.append("&mesNumero=").append(mesNumero);
        out.append("&modulo=").append(URLEncoder.encode(modulo == null ? "gastos-medicos" : modulo, StandardCharsets.UTF_8));

        if (tableFilters != null) {
            for (Map.Entry<String, String> entry : tableFilters.entrySet()) {
                String value = entry.getValue();
                if (value == null || value.isBlank()) {
                    continue;
                }
                out.append("&")
                        .append(entry.getKey())
                        .append("=")
                        .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
            }
        }

        return out.toString();
    }

    private YearMonth resolveReporteMensualYearMonth(String mesRaw, Integer anio, Integer mesNumero) {
        if (anio != null && mesNumero != null && mesNumero >= 1 && mesNumero <= 12) {
            try {
                return YearMonth.of(anio, mesNumero);
            } catch (Exception ignored) {
            }
        }
        return parseYearMonthOrDefault(mesRaw, YearMonth.now());
    }

    private List<Integer> buildAniosDisponibles(int anioSeleccionado) {
        List<Integer> out = new ArrayList<>();
        for (int i = 2026; i <= 2030; i++) {
            out.add(i);
        }
        return out;
    }

    private String buildReporteMensualFileName(YearMonth mes) {
        YearMonth value = mes == null ? YearMonth.now() : mes;
        String monthName = value.getMonth().getDisplayName(java.time.format.TextStyle.FULL, new Locale("es", "GT"));
        String formattedMonth = monthName.substring(0, 1).toUpperCase(Locale.ROOT) + monthName.substring(1);
        return "Reporte Mensual - Multimedica Quiche - " + formattedMonth + " " + value.getYear();
    }

    private Map<String, String> buildTableFiltersMapReporteMensual(String... values) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            out.put("tf" + i, values[i]);
        }
        return out;
    }

    private List<ContabilidadReporteMensualService.ReporteMensualFila> applyTableFiltersReporteMensual(
            List<ContabilidadReporteMensualService.ReporteMensualFila> filas,
            String... filtersRaw
    ) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }
        String[] filters = new String[filtersRaw.length];
        boolean hasFilter = false;
        for (int i = 0; i < filtersRaw.length; i++) {
            filters[i] = normalizeFilterText(filtersRaw[i]);
            if (filters[i] != null && !filters[i].isBlank()) {
                hasFilter = true;
            }
        }
        if (!hasFilter) {
            return filas;
        }

        List<ContabilidadReporteMensualService.ReporteMensualFila> out = new ArrayList<>();
        for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
            String[] values = new String[]{
                    normalizeFilterText(formatDateTime(fila.fecha())),
                    normalizeFilterText(nonNull(fila.pacienteNombre())),
                    normalizeFilterText(nonNull(fila.procedimiento())),
                    normalizeFilterText(nonNull(fila.habitacionNombre())),
                    normalizeFilterText(nonNull(fila.metodoPago())),
                    normalizeFilterText(nonNull(fila.boletaNumero())),
                    normalizeFilterText(formatMoneyNumber(fila.hospitalizacion())),
                    normalizeFilterText(formatMoneyNumber(fila.honorarios())),
                    normalizeFilterText(formatMoneyNumber(fila.laboratorios())),
                    normalizeFilterText(formatMoneyNumber(fila.farmaciaGlobal())),
                    normalizeFilterText(formatMoneyNumber(fila.farmaciaPublico())),
                    normalizeFilterText(formatMoneyNumber(fila.totalPaciente()))
            };

            boolean matches = true;
            int totalCols = Math.min(filters.length, values.length);
            for (int i = 0; i < totalCols; i++) {
                String filter = filters[i];
                if (filter == null || filter.isBlank()) {
                    continue;
                }
                String value = values[i];
                if (value == null || !value.contains(filter)) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                out.add(fila);
            }
        }
        return out;
    }

    private BigDecimal sumTotalPacienteReporteMensual(List<ContabilidadReporteMensualService.ReporteMensualFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
            if (fila == null || fila.totalPaciente() == null) {
                continue;
            }
            total = total.add(fila.totalPaciente());
        }
        return total;
    }

    private Page<ContabilidadGastosInternosService.ReporteGastosInternosFila> paginateRowsGastosInternos(
            List<ContabilidadGastosInternosService.ReporteGastosInternosFila> rows,
            int page,
            int size
    ) {
        List<ContabilidadGastosInternosService.ReporteGastosInternosFila> source = rows == null ? List.of() : rows;
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, size);
        int from = Math.min((safePage - 1) * safeSize, source.size());
        int to = Math.min(from + safeSize, source.size());
        List<ContabilidadGastosInternosService.ReporteGastosInternosFila> content = source.subList(from, to);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        return new PageImpl<>(content, pageable, source.size());
    }

    private String buildReporteGastosInternosRedirect(YearMonth mes) {
        YearMonth value = mes == null ? YearMonth.now() : mes;
        return "/contabilidad/reporte-gastos-internos?mesNumero=" + value.getMonthValue() + "&anio=" + value.getYear();
    }

    private String buildReporteGastosInternosExportUrl(String formato, YearMonth mes, Map<String, String> tableFilters) {
        YearMonth value = mes == null ? YearMonth.now() : mes;
        StringBuilder url = new StringBuilder("/contabilidad/reporte-gastos-internos/")
                .append(formato)
                .append("?mesNumero=").append(value.getMonthValue())
                .append("&anio=").append(value.getYear());
        if (tableFilters != null && !tableFilters.isEmpty()) {
            for (Map.Entry<String, String> entry : tableFilters.entrySet()) {
                String raw = entry.getValue();
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                url.append("&")
                        .append(entry.getKey())
                        .append("=")
                        .append(URLEncoder.encode(raw, StandardCharsets.UTF_8));
            }
        }
        return url.toString();
    }

    private String buildReporteGastosInternosPageQuerySuffix(YearMonth mes, Map<String, String> tableFilters) {
        YearMonth value = mes == null ? YearMonth.now() : mes;
        StringBuilder sb = new StringBuilder("mesNumero=")
                .append(value.getMonthValue())
                .append("&anio=")
                .append(value.getYear());
        if (tableFilters != null && !tableFilters.isEmpty()) {
            for (Map.Entry<String, String> entry : tableFilters.entrySet()) {
                String raw = entry.getValue();
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                sb.append("&")
                        .append(entry.getKey())
                        .append("=")
                        .append(URLEncoder.encode(raw, StandardCharsets.UTF_8));
            }
        }
        return sb.toString();
    }

    private String buildReporteGastosInternosFileName(YearMonth mes) {
        YearMonth value = mes == null ? YearMonth.now() : mes;
        String monthName = value.getMonth().getDisplayName(java.time.format.TextStyle.FULL, new Locale("es", "GT"));
        String formattedMonth = monthName.substring(0, 1).toUpperCase(Locale.ROOT) + monthName.substring(1);
        return "Reporte Gastos Internos - Multimedica Quiche - " + formattedMonth + " " + value.getYear();
    }

    private Map<String, String> buildTableFiltersMapReporteGastosInternos(String... values) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            out.put("tf" + i, values[i]);
        }
        return out;
    }

    private List<ContabilidadGastosInternosService.ReporteGastosInternosFila> applyTableFiltersReporteGastosInternos(
            List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filas,
            String... filtersRaw
    ) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }

        String[] filters = new String[filtersRaw.length];
        boolean hasFilter = false;
        for (int i = 0; i < filtersRaw.length; i++) {
            filters[i] = normalizeFilterText(filtersRaw[i]);
            if (filters[i] != null && !filters[i].isBlank()) {
                hasFilter = true;
            }
        }
        if (!hasFilter) {
            return filas;
        }

        List<ContabilidadGastosInternosService.ReporteGastosInternosFila> out = new ArrayList<>();
        for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
            String[] values = new String[]{
                    normalizeFilterText(formatDateTime(fila.fechaRegistro())),
                    normalizeFilterText(nonNull(fila.proveedor())),
                    normalizeFilterText(nonNull(fila.metodo())),
                    normalizeFilterText(nonNull(fila.tipoComprobante())),
                    normalizeFilterText(nonNull(fila.categoria())),
                    normalizeFilterText(nonNull(fila.descripcion())),
                    normalizeFilterText(formatMoneyNumber(fila.monto()))
            };

            boolean matches = true;
            int totalCols = Math.min(filters.length, values.length);
            for (int i = 0; i < totalCols; i++) {
                String filter = filters[i];
                if (filter == null || filter.isBlank()) {
                    continue;
                }
                String value = values[i];
                if (value == null || !value.contains(filter)) {
                    matches = false;
                    break;
                }
            }

            if (matches) {
                out.add(fila);
            }
        }
        return out;
    }

    private BigDecimal sumMontoReporteGastosInternos(List<ContabilidadGastosInternosService.ReporteGastosInternosFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
            if (fila == null || fila.monto() == null) {
                continue;
            }
            total = total.add(fila.monto());
        }
        return total;
    }

    private Map<Long, ContabilidadNominaService.AjusteNomina> parseAjustes(HttpServletRequest request) {
        Map<Long, ContabilidadNominaService.AjusteNomina> out = new LinkedHashMap<>();
        String[] ids = request.getParameterValues("personalId");
        if (ids == null || ids.length == 0) {
            return out;
        }

        for (String idRaw : ids) {
            Long personalId = parseLong(idRaw);
            if (personalId == null) {
                continue;
            }

            BigDecimal bono = parseMoney(request.getParameter("bono_" + personalId));
            BigDecimal horasExtra = parseMoney(request.getParameter("horasExtra_" + personalId));
            BigDecimal descuentos = parseMoney(request.getParameter("descuentos_" + personalId));
            int turnos = parseInt(request.getParameter("turnos_" + personalId));

            out.put(personalId, new ContabilidadNominaService.AjusteNomina(
                    bono,
                    horasExtra,
                    descuentos,
                    Math.max(0, turnos)
            ));
        }

        return out;
    }

    private String buildExportUrl(String formato, String periodo, LocalDate desde, LocalDate hasta, String rol, Long doctorId, Map<String, String> tableFilters) {
        StringBuilder url = new StringBuilder("/contabilidad/honorarios-medicos/")
                .append(formato)
                .append("?periodo=").append(periodo)
                .append("&desde=").append(desde)
                .append("&hasta=").append(hasta);
        if (rol != null && !rol.isBlank()) {
            url.append("&rol=").append(URLEncoder.encode(rol, StandardCharsets.UTF_8));
        }
        if (doctorId != null) {
            url.append("&doctorId=").append(doctorId);
        }
        if (tableFilters != null && !tableFilters.isEmpty()) {
            for (Map.Entry<String, String> entry : tableFilters.entrySet()) {
                String value = entry.getValue();
                if (value == null || value.isBlank()) {
                    continue;
                }
                url.append("&")
                        .append(entry.getKey())
                        .append("=")
                        .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
            }
        }
        return url.toString();
    }

    private Map<String, String> buildTableFiltersMap(String tf0, String tf1, String tf2, String tf3, String tf4, String tf5, String tf6) {
        Map<String, String> out = new LinkedHashMap<>();
        out.put("tf0", tf0);
        out.put("tf1", tf1);
        out.put("tf2", tf2);
        out.put("tf3", tf3);
        out.put("tf4", tf4);
        out.put("tf5", tf5);
        out.put("tf6", tf6);
        return out;
    }

    private List<ContabilidadHonorariosService.HonorarioFila> applyTableFilters(
            List<ContabilidadHonorariosService.HonorarioFila> filas,
            String tf0,
            String tf1,
            String tf2,
            String tf3,
            String tf4,
            String tf5,
            String tf6
    ) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }
        String[] filters = new String[]{
                normalizeFilterText(tf0),
                normalizeFilterText(tf1),
                normalizeFilterText(tf2),
                normalizeFilterText(tf3),
                normalizeFilterText(tf4),
                normalizeFilterText(tf5),
                normalizeFilterText(tf6)
        };
        boolean hasFilter = false;
        for (String filter : filters) {
            if (filter != null && !filter.isBlank()) {
                hasFilter = true;
                break;
            }
        }
        if (!hasFilter) {
            return filas;
        }

        List<ContabilidadHonorariosService.HonorarioFila> out = new ArrayList<>();
        for (ContabilidadHonorariosService.HonorarioFila fila : filas) {
            if (fila == null) continue;
            String[] values = new String[]{
                    normalizeFilterText(formatDateTime(fila.fecha())),
                    normalizeFilterText(nonNull(fila.doctorNombre())),
                    normalizeFilterText(nonNull(fila.cargo())),
                    normalizeFilterText(nonNull(fila.modulo())),
                    normalizeFilterText(nonNull(fila.habitacionNombre())),
                    normalizeFilterText(nonNull(fila.pacienteNombre())),
                    normalizeFilterText(formatMoneyNumber(fila.monto()))
            };

            boolean matches = true;
            for (int i = 0; i < filters.length; i++) {
                String filter = filters[i];
                if (filter == null || filter.isBlank()) {
                    continue;
                }
                String value = values[i];
                if (value == null || !value.contains(filter)) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                out.add(fila);
            }
        }
        return out;
    }

    private BigDecimal sumMonto(List<ContabilidadHonorariosService.HonorarioFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ContabilidadHonorariosService.HonorarioFila fila : filas) {
            if (fila == null || fila.monto() == null) {
                continue;
            }
            total = total.add(fila.monto());
        }
        return total;
    }

    private String normalizeFilterText(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        if (out.isBlank()) return null;
        return out.toUpperCase(Locale.ROOT);
    }

    private String normalizePeriodo(String periodo) {
        if (periodo == null) return "dia";
        return "rango".equalsIgnoreCase(periodo.trim()) ? "rango" : "dia";
    }

    private String normalizeNominaPeriodo(String periodo) {
        if (periodo == null || periodo.isBlank()) return "mensual";
        String val = periodo.trim().toLowerCase();
        if ("mensual".equals(val) || "rango_meses".equals(val)) {
            return val;
        }
        return "mensual";
    }

    private NominaPeriodoResolved resolveNominaPeriodo(String periodo,
                                                       String fechaBaseRaw,
                                                       String mesRaw,
                                                       String mesDesdeRaw,
                                                       String mesHastaRaw) {

        String periodoNorm = normalizeNominaPeriodo(periodo);
        LocalDate hoy = LocalDate.now();
        LocalDate desde;
        LocalDate hasta;

        LocalDate fechaBase = parseDateOrDefault(fechaBaseRaw, hoy);
        YearMonth mes = parseYearMonthOrDefault(mesRaw, YearMonth.from(hoy));
        YearMonth mesDesde = parseYearMonthOrDefault(mesDesdeRaw, YearMonth.from(hoy));
        YearMonth mesHasta = parseYearMonthOrDefault(mesHastaRaw, mesDesde);

        if ("rango_meses".equals(periodoNorm)) {
            if (mesHasta.isBefore(mesDesde)) {
                YearMonth tmp = mesDesde;
                mesDesde = mesHasta;
                mesHasta = tmp;
            }
            desde = mesDesde.atDay(1);
            hasta = mesHasta.atEndOfMonth();
        } else {
            desde = mes.atDay(1);
            hasta = mes.atEndOfMonth();
        }

        return new NominaPeriodoResolved(
                periodoNorm,
                fechaBase.toString(),
                mes.toString(),
                mesDesde.toString(),
                mesHasta.toString(),
                desde,
                hasta
        );
    }

    private String buildNominaRedirect(NominaPeriodoResolved resolved) {
        return "redirect:/contabilidad/nomina?periodo=" + resolved.periodo()
                + "&fechaBase=" + resolved.fechaBase()
                + "&mes=" + resolved.mes()
                + "&mesDesde=" + resolved.mesDesde()
                + "&mesHasta=" + resolved.mesHasta();
    }

    private YearMonth parseYearMonthOrDefault(String raw, YearMonth fallback) {
        try {
            if (raw == null || raw.isBlank()) return fallback;
            return YearMonth.parse(raw.trim());
        } catch (Exception ex) {
            return fallback;
        }
    }

    private LocalDate parseDateOrDefault(String raw, LocalDate fallback) {
        try {
            if (raw == null || raw.trim().isEmpty()) {
                return fallback;
            }
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            return fallback;
        }
    }

    private Long parseLong(String raw) {
        try {
            if (raw == null || raw.isBlank()) return null;
            return Long.parseLong(raw.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private int parseInt(String raw) {
        try {
            if (raw == null || raw.isBlank()) return 0;
            return Integer.parseInt(raw.trim());
        } catch (Exception ex) {
            return 0;
        }
    }

    private BigDecimal parseMoney(String raw) {
        try {
            if (raw == null || raw.isBlank()) return BigDecimal.ZERO;
            String clean = raw.trim().replace("Q", "").replace("q", "").replace(",", "");
            BigDecimal value = new BigDecimal(clean);
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                return BigDecimal.ZERO;
            }
            return value.setScale(2, RoundingMode.HALF_UP);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private byte[] readLogoPngBytes() throws IOException {
        return PdfEstiloInstitucional.readLogoPngBytes();
    }

    private void addPdfHeader(PdfPTable table, String text, com.itextpdf.text.Font font) {
        table.addCell(PdfEstiloInstitucional.celdaHeader(text, font, Element.ALIGN_CENTER));
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int align) {
        table.addCell(PdfEstiloInstitucional.celdaDato(text, font, align, null));
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int align, BaseColor backgroundColor) {
        PdfPCell cell = PdfEstiloInstitucional.celdaDato(text, font, align, backgroundColor);
        table.addCell(cell);
    }

    private void addPdfSpanCell(PdfPTable table, String text, com.itextpdf.text.Font font, int align, int colspan, BaseColor backgroundColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6f);
        cell.setColspan(colspan);
        if (backgroundColor != null) {
            cell.setBackgroundColor(backgroundColor);
        }
        table.addCell(cell);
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

    private String formatMoneyNumber(BigDecimal value) {
        BigDecimal amount = (value == null ? BigDecimal.ZERO : value);
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String nonNull(String value) {
        return value == null ? "" : value;
    }

    private List<HonorarioGrupoVista> agruparHonorariosPorDoctor(List<ContabilidadHonorariosService.HonorarioFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }
        Map<String, List<ContabilidadHonorariosService.HonorarioFila>> agrupados = new LinkedHashMap<>();
        for (ContabilidadHonorariosService.HonorarioFila fila : filas) {
            if (fila == null) {
                continue;
            }
            String key;
            if (fila.doctorId() != null) {
                key = "ID:" + fila.doctorId();
            } else {
                key = "NOMBRE:" + normalizeFilterText(nonNull(fila.doctorNombre()));
            }
            agrupados.computeIfAbsent(key, ignored -> new ArrayList<>()).add(fila);
        }

        List<HonorarioGrupoVista> out = new ArrayList<>();
        for (List<ContabilidadHonorariosService.HonorarioFila> grupoFilas : agrupados.values()) {
            if (grupoFilas == null || grupoFilas.isEmpty()) {
                continue;
            }
            ContabilidadHonorariosService.HonorarioFila first = grupoFilas.getFirst();
            BigDecimal subtotal = BigDecimal.ZERO;
            String especialidad = "";
            for (ContabilidadHonorariosService.HonorarioFila fila : grupoFilas) {
                if (fila == null) {
                    continue;
                }
                subtotal = subtotal.add(fila.monto() == null ? BigDecimal.ZERO : fila.monto());
                if (especialidad.isBlank() && fila.cargo() != null && !fila.cargo().isBlank()) {
                    especialidad = fila.cargo();
                }
            }
            out.add(new HonorarioGrupoVista(
                    nonNull(first.doctorNombre()),
                    especialidad,
                    grupoFilas,
                    subtotal
            ));
        }
        return out;
    }

    private record HonorarioGrupoVista(
            String doctorNombre,
            String especialidad,
            List<ContabilidadHonorariosService.HonorarioFila> filas,
            BigDecimal subtotal
    ) {
    }

    private record NominaPeriodoResolved(
            String periodo,
            String fechaBase,
            String mes,
            String mesDesde,
            String mesHasta,
            LocalDate desde,
            LocalDate hasta
    ) {
    }
}

