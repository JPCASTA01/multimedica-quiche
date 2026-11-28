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
import com.medident.medident.services.ReporteInsumosFiltros;
import com.medident.medident.services.ContabilidadGastosInternosService;
import com.medident.medident.services.ContabilidadNominaService;
import com.medident.medident.services.ContabilidadReporteInsumosFarmaciaService;
import com.medident.medident.services.ContabilidadReporteMensualService;
import com.medident.medident.services.NominaBoletaEmailService;
import com.medident.medident.services.NominaBoletaPdfService;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.commons.io.output.UnsynchronizedByteArrayOutputStream;
import org.springframework.core.io.InputStreamResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.awt.Color;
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
    private static final Logger log = LoggerFactory.getLogger(ContabilidadController.class);
    private static final int DEFAULT_PAGE_SIZE = 25;

    private final ContabilidadHonorariosService contabilidadHonorariosService;
    private final ContabilidadGastosInternosService contabilidadGastosInternosService;
    private final ContabilidadNominaService contabilidadNominaService;
    private final ContabilidadReporteInsumosFarmaciaService contabilidadReporteInsumosFarmaciaService;
    private final ContabilidadReporteMensualService contabilidadReporteMensualService;
    private final NominaPagoHistorialRepository nominaPagoHistorialRepository;
    private final NominaBoletaPdfService nominaBoletaPdfService;
    private final NominaBoletaEmailService nominaBoletaEmailService;

    public ContabilidadController(ContabilidadHonorariosService contabilidadHonorariosService,
                                  ContabilidadGastosInternosService contabilidadGastosInternosService,
                                  ContabilidadNominaService contabilidadNominaService,
                                  ContabilidadReporteInsumosFarmaciaService contabilidadReporteInsumosFarmaciaService,
                                  ContabilidadReporteMensualService contabilidadReporteMensualService,
                                  NominaPagoHistorialRepository nominaPagoHistorialRepository,
                                  NominaBoletaPdfService nominaBoletaPdfService,
                                  NominaBoletaEmailService nominaBoletaEmailService) {
        this.contabilidadHonorariosService = contabilidadHonorariosService;
        this.contabilidadGastosInternosService = contabilidadGastosInternosService;
        this.contabilidadNominaService = contabilidadNominaService;
        this.contabilidadReporteInsumosFarmaciaService = contabilidadReporteInsumosFarmaciaService;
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
        long inicio = System.nanoTime();
        int cantidadFilas = 0;
        log.info("Inicio reporte mensual formato=xlsx");
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.setCompressTempFiles(true);
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadReporteMensualService.ReporteMensualResultado reporte =
                    contabilidadReporteMensualService.generarReporte(mes, modulo, null, null);
            List<ContabilidadReporteMensualService.ReporteMensualFila> filas = applyTableFiltersReporteMensual(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11
            );
            cantidadFilas = filas.size();
            BigDecimal totalFiltrado = sumTotalPacienteReporteMensual(filas);
            ReporteMensualExcelStyles styles = createReporteMensualExcelStyles(workbook.getXSSFWorkbook());
            List<ReporteMensualHonorarioRow> honorarioRows = buildReporteMensualHonorarioRows(filas);
            List<ReporteMensualAgrupadoRow> honorariosAgrupados = buildReporteMensualHonorariosAgrupados(honorarioRows);
            Map<String, BigDecimal> ingresosPorMetodo = buildReporteMensualIngresosPorMetodo(filas);
            BigDecimal totalHonorariosDetalle = sumReporteMensualHonorarioRows(honorarioRows);
            BigDecimal netoClinica = totalFiltrado.subtract(totalHonorariosDetalle);

            var dashboardSheet = workbook.createSheet("Dashboard");
            dashboardSheet.setRandomAccessWindowSize(-1);
            Sheet ingresosSheet = workbook.createSheet("Ingresos por origen");
            Sheet honorariosSheet = workbook.createSheet("Honorarios por pagar");
            Sheet detallePacientesSheet = workbook.createSheet("Detalle pacientes");
            Sheet detalleHonorariosSheet = workbook.createSheet("Detalle honorarios");

            populateReporteMensualDashboardSheet(workbook, dashboardSheet, reporte, totalFiltrado, totalHonorariosDetalle, netoClinica, ingresosPorMetodo, styles);
            populateReporteMensualIngresosSheet(ingresosSheet, reporte, totalFiltrado, styles);
            populateReporteMensualHonorariosResumenSheet(honorariosSheet, reporte, honorariosAgrupados, totalHonorariosDetalle, styles);
            populateReporteMensualDetallePacientesSheet(detallePacientesSheet, reporte, filas, totalFiltrado, totalHonorariosDetalle, netoClinica, styles);
            populateReporteMensualDetalleHonorariosSheet(detalleHonorariosSheet, reporte, honorarioRows, totalHonorariosDetalle, styles);

            workbook.write(out);
            String filename = buildReporteMensualFileName(mes) + ".xlsx";
            log.info("Reporte mensual generado formato=xlsx filas={} ms={}", cantidadFilas, (System.nanoTime() - inicio) / 1_000_000);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            log.warn("Error en reporte mensual formato=xlsx filas={} ms={} tipo={}", cantidadFilas, (System.nanoTime() - inicio) / 1_000_000, ex.getClass().getSimpleName());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reporte-mensual/pdf")
    public ResponseEntity<InputStreamResource> exportarReporteMensualPdf(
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
        long inicio = System.nanoTime();
        int cantidadFilas = 0;
        log.info("Inicio reporte mensual formato=pdf");
        try (var out = UnsynchronizedByteArrayOutputStream.builder().get()) {
            YearMonth mes = resolveReporteMensualYearMonth(mesStr, anio, mesNumero);
            ContabilidadReporteMensualService.ReporteMensualResultado reporte =
                    contabilidadReporteMensualService.generarReporte(mes, modulo, null, null);
            List<ContabilidadReporteMensualService.ReporteMensualFila> filas = applyTableFiltersReporteMensual(
                    reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6, tf7, tf8, tf9, tf10, tf11
            );
            cantidadFilas = filas.size();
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
                if (table.size() >= 100) {
                    table.setComplete(false);
                    document.add(table);
                }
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
            table.setComplete(true);
            document.add(table);

            Paragraph total = new Paragraph("Total filtrado: " + formatMoney(totalFiltrado), titleFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(8f);
            document.add(total);

            document.close();

            String filename = buildReporteMensualFileName(mes) + ".pdf";
            log.info("Reporte mensual generado formato=pdf filas={} ms={}", cantidadFilas, (System.nanoTime() - inicio) / 1_000_000);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(out.size())
                    .body(new InputStreamResource(out.toInputStream()));
        } catch (Exception ex) {
            log.warn("Error en reporte mensual formato=pdf filas={} ms={} tipo={}", cantidadFilas, (System.nanoTime() - inicio) / 1_000_000, ex.getClass().getSimpleName());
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

            sheetResumen.setDisplayGridlines(false);
            sheetDetalle.setDisplayGridlines(false);
            addReporteMensualLogo(workbook, sheetResumen);

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.LEFT);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setFillForegroundColor(new XSSFColor(Color.decode("#0B1F3A"), null));
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            titleFont.setFontHeightInPoints((short) 14);
            titleStyle.setFont(titleFont);
            applyBorders((XSSFCellStyle) titleStyle, "#0B1F3A", BorderStyle.THIN);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setAlignment(HorizontalAlignment.LEFT);
            subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            subtitleStyle.setFillForegroundColor(new XSSFColor(Color.decode("#E9EEF5"), null));
            subtitleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font subtitleFont = workbook.createFont();
            subtitleFont.setBold(true);
            subtitleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.BLACK.getIndex());
            subtitleFont.setFontHeightInPoints((short) 10);
            subtitleStyle.setFont(subtitleFont);
            applyBorders((XSSFCellStyle) subtitleStyle, "#D1D9E6", BorderStyle.THIN);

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

            CellStyle subtotalLabelStyle = workbook.createCellStyle();
            subtotalLabelStyle.cloneStyleFrom(headerStyle);
            subtotalLabelStyle.setAlignment(HorizontalAlignment.LEFT);
            subtotalLabelStyle.setFillForegroundColor(new XSSFColor(Color.decode("#214535"), null));
            subtotalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            applyBorders((XSSFCellStyle) subtotalLabelStyle, "#214535", BorderStyle.THIN);

            CellStyle subtotalMoneyStyle = workbook.createCellStyle();
            subtotalMoneyStyle.cloneStyleFrom(subtotalLabelStyle);
            subtotalMoneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            subtotalMoneyStyle.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));

            int resumenRow = 0;
            var t0 = sheetResumen.createRow(resumenRow++);
            t0.createCell(0).setCellValue("Reporte de Gastos Internos - Multimedica Quiche");
            t0.getCell(0).setCellStyle(titleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(0, 0, 2, 6));

            var t1 = sheetResumen.createRow(resumenRow++);
            t1.createCell(0).setCellValue("Periodo: " + reporte.dashboard().tituloPeriodo());
            t1.getCell(0).setCellStyle(subtitleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(1, 1, 2, 6));

            var t2 = sheetResumen.createRow(resumenRow++);
            t2.createCell(0).setCellValue("Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            t2.getCell(0).setCellStyle(subtitleStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(2, 2, 2, 6));

            resumenRow++;
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Total Gastado", totalFiltrado, moneyStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Registros", BigDecimal.valueOf(filas.size()), textCellStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Proveedores Unicos", BigDecimal.valueOf(reporte.dashboard().proveedoresUnicos()), textCellStyle);
            resumenRow = writeResumenRow(sheetResumen, resumenRow, "Ticket Promedio", reporte.dashboard().ticketPromedio(), moneyStyle);

            Map<String, BigDecimal> subtotalesCategoria = new LinkedHashMap<>();
            for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
                String categoria = nonNull(fila.categoria()).isBlank() ? "SIN CATEGORIA" : nonNull(fila.categoria());
                subtotalesCategoria.merge(categoria, nvl(fila.monto()), BigDecimal::add);
            }
            resumenRow += 2;
            var subtotalHeader = sheetResumen.createRow(resumenRow++);
            subtotalHeader.createCell(0).setCellValue("Subtotales por categoria");
            subtotalHeader.getCell(0).setCellStyle(headerStyle);
            sheetResumen.addMergedRegion(new CellRangeAddress(subtotalHeader.getRowNum(), subtotalHeader.getRowNum(), 0, 3));
            for (Map.Entry<String, BigDecimal> entry : subtotalesCategoria.entrySet()) {
                var r = sheetResumen.createRow(resumenRow++);
                r.createCell(0).setCellValue(entry.getKey());
                r.getCell(0).setCellStyle(textCellStyle);
                setMoneyCell(r, 1, entry.getValue(), moneyStyle);
            }

            String[] headers = {"Fecha", "Proveedor", "Metodo", "F/R", "Categoria", "Descripcion", "Monto"};
            var headerRow = sheetDetalle.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
            }

            Map<String, List<ContabilidadGastosInternosService.ReporteGastosInternosFila>> filasPorCategoria = new LinkedHashMap<>();
            for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : filas) {
                String categoria = nonNull(fila.categoria()).isBlank() ? "SIN CATEGORIA" : nonNull(fila.categoria());
                filasPorCategoria.computeIfAbsent(categoria, key -> new ArrayList<>()).add(fila);
            }

            int rowIdx = 1;
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            for (Map.Entry<String, List<ContabilidadGastosInternosService.ReporteGastosInternosFila>> entry : filasPorCategoria.entrySet()) {
                BigDecimal subtotalCategoria = BigDecimal.ZERO;
                for (ContabilidadGastosInternosService.ReporteGastosInternosFila fila : entry.getValue()) {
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
                    subtotalCategoria = subtotalCategoria.add(nvl(fila.monto()));
                }
                var subtotalRow = sheetDetalle.createRow(rowIdx++);
                subtotalRow.createCell(0).setCellValue("Subtotal categoria: " + entry.getKey());
                subtotalRow.getCell(0).setCellStyle(subtotalLabelStyle);
                sheetDetalle.addMergedRegion(new CellRangeAddress(subtotalRow.getRowNum(), subtotalRow.getRowNum(), 0, 5));
                setMoneyCell(subtotalRow, 6, subtotalCategoria, subtotalMoneyStyle);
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

    @GetMapping("/reporte-insumos-farmacia")
    public String reporteInsumosFarmacia(
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6,
            @RequestParam(value = "fechaModo", required = false) String fechaModo,
            Model model
    ) {
        LocalDate hoy = LocalDate.now();
        LocalDate desde = parseDateOrDefault(desdeStr, hoy);
        LocalDate hasta = parseDateOrDefault(hastaStr, hoy);
        boolean diaUnico = "dia".equals(fechaModo) || (fechaModo == null && desde.equals(hasta));
        if (diaUnico) hasta = desde;
        if (hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }

        ContabilidadReporteInsumosFarmaciaService.ReporteResultado reporte =
                contabilidadReporteInsumosFarmaciaService.generarReporte(desde, hasta);
        List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filasFiltradas =
                applyTableFiltersReporteInsumosFarmacia(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);
        List<ReporteInsumosFarmaciaVistaRow> filasVista = buildReporteInsumosFarmaciaVistaRows(filasFiltradas);
        BigDecimal totalFiltrado = sumCantidadReporteInsumosFarmacia(filasFiltradas);
        Map<String, String> filtrosTabla = buildTableFiltersMapReporteInsumosFarmacia(tf0, tf1, tf2, tf3, tf4, tf5, tf6);

        model.addAttribute("fechaModo", diaUnico ? "dia" : "rango");
        model.addAttribute("opcionesFiltros", ReporteInsumosFiltros.opciones(reporte.filas()));
        model.addAttribute("filtrosTabla", filtrosTabla);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("dashboard", reporte.dashboard());
        model.addAttribute("filas", filasVista);
        model.addAttribute("registrosFiltrados", filasFiltradas.size());
        model.addAttribute("totalFiltrado", totalFiltrado);
        model.addAttribute("excelUrl", buildReporteInsumosFarmaciaExportUrl("excel", desde, hasta, filtrosTabla));
        model.addAttribute("pdfUrl", buildReporteInsumosFarmaciaExportUrl("pdf", desde, hasta, filtrosTabla));
        return "contabilidad/reporte-insumos-farmacia";
    }

    @GetMapping("/reporte-insumos-farmacia/excel")
    public ResponseEntity<byte[]> exportarReporteInsumosFarmaciaExcel(
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            LocalDate hoy = LocalDate.now();
            LocalDate desde = parseDateOrDefault(desdeStr, hoy);
            LocalDate hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }

            ContabilidadReporteInsumosFarmaciaService.ReporteResultado reporte =
                    contabilidadReporteInsumosFarmaciaService.generarReporte(desde, hasta);
            List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filasFiltradas =
                    applyTableFiltersReporteInsumosFarmacia(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);
            List<ReporteInsumosFarmaciaVistaRow> filasVista = buildReporteInsumosFarmaciaVistaRows(filasFiltradas);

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

            CellStyle boldTextCellStyle = workbook.createCellStyle();
            boldTextCellStyle.cloneStyleFrom(textCellStyle);
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);
            boldTextCellStyle.setFont(boldFont);

            CellStyle subtotalLabelStyle = workbook.createCellStyle();
            subtotalLabelStyle.cloneStyleFrom(headerStyle);
            subtotalLabelStyle.setAlignment(HorizontalAlignment.LEFT);
            subtotalLabelStyle.setFillForegroundColor(new XSSFColor(Color.decode("#214535"), null));
            subtotalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            applyBorders((XSSFCellStyle) subtotalLabelStyle, "#214535", BorderStyle.THIN);

            CellStyle qtyStyle = workbook.createCellStyle();
            qtyStyle.cloneStyleFrom(textCellStyle);
            qtyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
            qtyStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle subtotalQtyStyle = workbook.createCellStyle();
            subtotalQtyStyle.cloneStyleFrom(subtotalLabelStyle);
            subtotalQtyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
            subtotalQtyStyle.setAlignment(HorizontalAlignment.CENTER);

            var sheet = workbook.createSheet("Detalle");
            String[] headers = {"Fecha", "Paciente", "Habitación", "Usuario", "Inventario viene", "Nombre", "Cantidad"};
            var headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
                headerRow.getCell(i).setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (ReporteInsumosFarmaciaVistaRow fila : filasVista) {
                var row = sheet.createRow(rowIdx++);
                if (fila.subtotal()) {
                    row.createCell(0).setCellValue("Subtotal paciente: " + nonNull(fila.paciente()));
                    row.getCell(0).setCellStyle(subtotalLabelStyle);
                    sheet.addMergedRegion(new CellRangeAddress(row.getRowNum(), row.getRowNum(), 0, 5));
                    setQuantityCell(row, 6, fila.cantidad(), subtotalQtyStyle);
                    continue;
                }

                row.createCell(0).setCellValue(fila.mostrarContexto() ? formatDateTime(fila.fecha()) : "");
                row.createCell(1).setCellValue(fila.mostrarContexto() ? nonNull(fila.paciente()) : "");
                row.createCell(2).setCellValue(fila.mostrarContexto() ? nonNull(fila.habitacion()) : "");
                row.createCell(3).setCellValue(nonNull(fila.usuario()));
                row.createCell(4).setCellValue(nonNull(fila.tipo()));
                row.createCell(5).setCellValue(nonNull(fila.nombre()));
                setQuantityCell(row, 6, fila.cantidad(), qtyStyle);

                for (int i = 0; i <= 5; i++) {
                    row.getCell(i).setCellStyle(fila.mostrarContexto() ? boldTextCellStyle : textCellStyle);
                }
            }

            for (int i = 0; i < 7; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            String filename = "Reporte Insumos y Farmacia - Multimedica Quiche.xlsx";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reporte-insumos-farmacia/pdf")
    public ResponseEntity<byte[]> exportarReporteInsumosFarmaciaPdf(
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "tf0", required = false) String tf0,
            @RequestParam(value = "tf1", required = false) String tf1,
            @RequestParam(value = "tf2", required = false) String tf2,
            @RequestParam(value = "tf3", required = false) String tf3,
            @RequestParam(value = "tf4", required = false) String tf4,
            @RequestParam(value = "tf5", required = false) String tf5,
            @RequestParam(value = "tf6", required = false) String tf6
    ) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            LocalDate hoy = LocalDate.now();
            LocalDate desde = parseDateOrDefault(desdeStr, hoy);
            LocalDate hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }

            ContabilidadReporteInsumosFarmaciaService.ReporteResultado reporte =
                    contabilidadReporteInsumosFarmaciaService.generarReporte(desde, hasta);
            List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filasFiltradas =
                    applyTableFiltersReporteInsumosFarmacia(reporte.filas(), tf0, tf1, tf2, tf3, tf4, tf5, tf6);
            List<ReporteInsumosFarmaciaVistaRow> filasVista = buildReporteInsumosFarmaciaVistaRows(filasFiltradas);
            BigDecimal totalFiltrado = sumCantidadReporteInsumosFarmacia(filasFiltradas);

            Document document = new Document(PageSize.A4.rotate(), 18f, 18f, 20f, 18f);
            PdfWriter.getInstance(document, out);
            document.open();
            PdfEstiloInstitucional.addLogoSiDisponible(document, 130f, 48f, Element.ALIGN_CENTER);
            document.add(new Paragraph(" "));

            com.itextpdf.text.Font titleFont = PdfEstiloInstitucional.titulo(15);
            com.itextpdf.text.Font headerFont = PdfEstiloInstitucional.encabezadoTabla(9);
            com.itextpdf.text.Font cellFont = PdfEstiloInstitucional.normal(8);
            com.itextpdf.text.Font cellBoldFont = PdfEstiloInstitucional.encabezadoTabla(8);

            Paragraph title = new Paragraph("Reporte de Insumos y Farmacia", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            Paragraph subtitle = new Paragraph("Periodo: " + desde + " a " + hasta, cellFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(8f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.3f, 2.1f, 1.4f, 1.3f, 1.4f, 2.3f, 1f});
            table.setWidthPercentage(100f);
            String[] headers = {"Fecha", "Paciente", "Habitación", "Usuario", "Inventario viene", "Nombre", "Cantidad"};
            for (String h : headers) {
                addPdfHeader(table, h, headerFont);
            }

            for (ReporteInsumosFarmaciaVistaRow fila : filasVista) {
                if (fila.subtotal()) {
                    addPdfSpanCell(table, "Subtotal paciente: " + nonNull(fila.paciente()), cellBoldFont, Element.ALIGN_LEFT, 6, null);
                    addPdfCell(table, formatQuantityNumber(fila.cantidad()), cellBoldFont, Element.ALIGN_CENTER, null);
                    continue;
                }
                com.itextpdf.text.Font font = fila.mostrarContexto() ? cellBoldFont : cellFont;
                addPdfCell(table, fila.mostrarContexto() ? formatDateTime(fila.fecha()) : "", font, Element.ALIGN_LEFT);
                addPdfCell(table, fila.mostrarContexto() ? nonNull(fila.paciente()) : "", font, Element.ALIGN_LEFT);
                addPdfCell(table, fila.mostrarContexto() ? nonNull(fila.habitacion()) : "", font, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.usuario()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.tipo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.nombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, formatQuantityNumber(fila.cantidad()), cellFont, Element.ALIGN_CENTER);
            }
            document.add(table);

            Paragraph total = new Paragraph("Total cantidad filtrada: " + formatQuantityNumber(totalFiltrado), titleFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(8f);
            document.add(total);
            document.close();

            String filename = "Reporte Insumos y Farmacia - Multimedica Quiche.pdf";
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
                StringBuilder groupLabel = new StringBuilder("Profesional: ").append(nonNull(grupo.doctorNombre()));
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
                StringBuilder groupLabel = new StringBuilder("Profesional: ").append(nonNull(grupo.doctorNombre()));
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

    private ReporteMensualExcelStyles createReporteMensualExcelStyles(XSSFWorkbook workbook) {
        XSSFCellStyle titleStyle = workbook.createCellStyle();
        titleStyle.setAlignment(HorizontalAlignment.LEFT);
        titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        titleStyle.setWrapText(true);
        applyFill(titleStyle, "#0B1F3A");
        applyBorders(titleStyle, "#0B1F3A", BorderStyle.THIN);
        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
        titleFont.setFontHeightInPoints((short) 14);
        titleStyle.setFont(titleFont);

        XSSFCellStyle subtitleStyle = workbook.createCellStyle();
        subtitleStyle.setAlignment(HorizontalAlignment.LEFT);
        subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        subtitleStyle.setWrapText(true);
        applyFill(subtitleStyle, "#E9EEF5");
        applyBorders(subtitleStyle, "#D1D9E6", BorderStyle.THIN);
        Font subtitleFont = workbook.createFont();
        subtitleFont.setBold(true);
        subtitleFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.BLACK.getIndex());
        subtitleFont.setFontHeightInPoints((short) 10);
        subtitleStyle.setFont(subtitleFont);

        XSSFCellStyle darkHeaderStyle = workbook.createCellStyle();
        darkHeaderStyle.setAlignment(HorizontalAlignment.CENTER);
        darkHeaderStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        darkHeaderStyle.setWrapText(true);
        applyFill(darkHeaderStyle, "#0B1F3A");
        applyBorders(darkHeaderStyle, "#0B1F3A", BorderStyle.THIN);
        Font darkHeaderFont = workbook.createFont();
        darkHeaderFont.setBold(true);
        darkHeaderFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
        darkHeaderStyle.setFont(darkHeaderFont);

        XSSFCellStyle greenHeaderStyle = workbook.createCellStyle();
        greenHeaderStyle.cloneStyleFrom(darkHeaderStyle);
        applyFill(greenHeaderStyle, "#214535");

        XSSFCellStyle totalHeaderStyle = workbook.createCellStyle();
        totalHeaderStyle.cloneStyleFrom(darkHeaderStyle);
        applyFill(totalHeaderStyle, "#16324F");
        applyBorders(totalHeaderStyle, "#16324F", BorderStyle.MEDIUM);

        XSSFCellStyle textCellStyle = workbook.createCellStyle();
        textCellStyle.setAlignment(HorizontalAlignment.LEFT);
        textCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        textCellStyle.setWrapText(true);
        applyFill(textCellStyle, "#FFFFFF");
        applyBorders(textCellStyle, "#D6DEE8", BorderStyle.THIN);

        XSSFCellStyle zebraTextCellStyle = workbook.createCellStyle();
        zebraTextCellStyle.cloneStyleFrom(textCellStyle);
        applyFill(zebraTextCellStyle, "#F7FAFC");

        XSSFCellStyle moneyCellStyle = workbook.createCellStyle();
        moneyCellStyle.cloneStyleFrom(textCellStyle);
        moneyCellStyle.setAlignment(HorizontalAlignment.RIGHT);
        moneyCellStyle.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));

        XSSFCellStyle zebraMoneyCellStyle = workbook.createCellStyle();
        zebraMoneyCellStyle.cloneStyleFrom(zebraTextCellStyle);
        zebraMoneyCellStyle.setAlignment(HorizontalAlignment.RIGHT);
        zebraMoneyCellStyle.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));

        XSSFCellStyle totalLabelStyle = workbook.createCellStyle();
        totalLabelStyle.cloneStyleFrom(totalHeaderStyle);
        totalLabelStyle.setAlignment(HorizontalAlignment.LEFT);

        XSSFCellStyle totalMoneyStyle = workbook.createCellStyle();
        totalMoneyStyle.cloneStyleFrom(totalHeaderStyle);
        totalMoneyStyle.setAlignment(HorizontalAlignment.RIGHT);
        totalMoneyStyle.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));

        XSSFCellStyle kpiLabelStyle = workbook.createCellStyle();
        kpiLabelStyle.cloneStyleFrom(greenHeaderStyle);
        kpiLabelStyle.setAlignment(HorizontalAlignment.LEFT);

        XSSFCellStyle kpiMoneyStyle = workbook.createCellStyle();
        kpiMoneyStyle.cloneStyleFrom(greenHeaderStyle);
        kpiMoneyStyle.setAlignment(HorizontalAlignment.RIGHT);
        kpiMoneyStyle.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));

        XSSFCellStyle kpiValueStyle = workbook.createCellStyle();
        kpiValueStyle.cloneStyleFrom(greenHeaderStyle);
        kpiValueStyle.setAlignment(HorizontalAlignment.CENTER);

        return new ReporteMensualExcelStyles(
                titleStyle,
                subtitleStyle,
                darkHeaderStyle,
                greenHeaderStyle,
                totalLabelStyle,
                totalMoneyStyle,
                textCellStyle,
                zebraTextCellStyle,
                moneyCellStyle,
                zebraMoneyCellStyle,
                kpiLabelStyle,
                kpiMoneyStyle,
                kpiValueStyle
        );
    }

    private void populateReporteMensualDashboardSheet(Workbook workbook,
                                                      Sheet sheet,
                                                      ContabilidadReporteMensualService.ReporteMensualResultado reporte,
                                                      BigDecimal totalCobrado,
                                                      BigDecimal totalHonorariosPagar,
                                                      BigDecimal netoClinica,
                                                      Map<String, BigDecimal> ingresosPorMetodo,
                                                      ReporteMensualExcelStyles styles) {
        sheet.setDisplayGridlines(false);
        addReporteMensualLogo(workbook, sheet);
        createMergedStyledRow(sheet, 0, 2, 8, "Reporte Mensual de Ingresos por Paciente", styles.titleStyle());
        createMergedStyledRow(sheet, 1, 2, 8, "Periodo: " + reporte.desde() + " a " + reporte.hasta(), styles.subtitleStyle());
        createMergedStyledRow(sheet, 2, 2, 8, "Módulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()), styles.subtitleStyle());

        Row kpiRow = sheet.createRow(5);
        kpiRow.setHeightInPoints(24);
        createTextCell(kpiRow, 0, "Total cobrado", styles.kpiLabelStyle());
        createMoneyCell(kpiRow, 1, totalCobrado, styles.kpiMoneyStyle());
        createTextCell(kpiRow, 2, "Honorarios por pagar", styles.kpiLabelStyle());
        createMoneyCell(kpiRow, 3, totalHonorariosPagar, styles.kpiMoneyStyle());
        createTextCell(kpiRow, 4, "Neto para clínica", styles.kpiLabelStyle());
        createMoneyCell(kpiRow, 5, netoClinica, styles.kpiMoneyStyle());

        Row metricsHeader = sheet.createRow(7);
        createTextCell(metricsHeader, 0, "Pacientes únicos", styles.darkHeaderStyle());
        createTextCell(metricsHeader, 2, "Registros", styles.darkHeaderStyle());
        createTextCell(metricsHeader, 4, "Ticket promedio", styles.darkHeaderStyle());
        Row metricsValue = sheet.createRow(8);
        createNumberCell(metricsValue, 0, BigDecimal.valueOf(reporte.dashboard().pacientesUnicos()), styles.kpiValueStyle());
        createNumberCell(metricsValue, 2, BigDecimal.valueOf(reporte.dashboard().registros()), styles.kpiValueStyle());
        createMoneyCell(metricsValue, 4, reporte.dashboard().ticketPromedio(), styles.kpiMoneyStyle());

        createMergedStyledRow(sheet, 10, 0, 2, "Ingresos por origen", styles.darkHeaderStyle());
        Row ingresoHeader = sheet.createRow(11);
        createTextCell(ingresoHeader, 0, "Rubro", styles.darkHeaderStyle());
        createTextCell(ingresoHeader, 1, "Monto", styles.darkHeaderStyle());
        createTextCell(ingresoHeader, 2, "%", styles.darkHeaderStyle());
        int rowIdx = 12;
        for (ContabilidadReporteMensualService.RubroBarra rubro : reporte.dashboard().rubros()) {
            Row row = sheet.createRow(rowIdx++);
            createTextCell(row, 0, normalizeRubroLabel(rubro.nombre()), isZebra(rowIdx) ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createMoneyCell(row, 1, rubro.monto(), isZebra(rowIdx) ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle());
            createTextCell(row, 2, formatPercent(rubro.monto(), totalCobrado), isZebra(rowIdx) ? styles.zebraTextCellStyle() : styles.textCellStyle());
        }
        Row totalIngresosRow = sheet.createRow(rowIdx);
        createTextCell(totalIngresosRow, 0, "TOTAL COBRADO", styles.totalLabelStyle());
        createMoneyCell(totalIngresosRow, 1, totalCobrado, styles.totalMoneyStyle());
        createTextCell(totalIngresosRow, 2, "100.00%", styles.totalLabelStyle());

        createMergedStyledRow(sheet, 10, 4, 6, "Métodos de pago", styles.darkHeaderStyle());
        Row metodoHeader = getOrCreateRow(sheet, 11);
        createTextCell(metodoHeader, 4, "Método", styles.darkHeaderStyle());
        createTextCell(metodoHeader, 5, "Monto", styles.darkHeaderStyle());
        createTextCell(metodoHeader, 6, "%", styles.darkHeaderStyle());
        int metodoRowIdx = 12;
        for (Map.Entry<String, BigDecimal> entry : ingresosPorMetodo.entrySet()) {
            Row row = getOrCreateRow(sheet, metodoRowIdx++);
            createTextCell(row, 4, entry.getKey(), isZebra(metodoRowIdx) ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createMoneyCell(row, 5, entry.getValue(), isZebra(metodoRowIdx) ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle());
            createTextCell(row, 6, formatPercent(entry.getValue(), totalCobrado), isZebra(metodoRowIdx) ? styles.zebraTextCellStyle() : styles.textCellStyle());
        }
        Row metodoTotalRow = getOrCreateRow(sheet, metodoRowIdx);
        createTextCell(metodoTotalRow, 4, "TOTAL", styles.totalLabelStyle());
        createMoneyCell(metodoTotalRow, 5, totalCobrado, styles.totalMoneyStyle());
        createTextCell(metodoTotalRow, 6, "100.00%", styles.totalLabelStyle());

        int[] widths = {5200, 4200, 6000, 4200, 5400, 4200, 3200, 2600, 2600};
        applySheetWidths(sheet, widths);
    }

    private void populateReporteMensualIngresosSheet(Sheet sheet,
                                                     ContabilidadReporteMensualService.ReporteMensualResultado reporte,
                                                     BigDecimal totalCobrado,
                                                     ReporteMensualExcelStyles styles) {
        sheet.setDisplayGridlines(false);
        createMergedStyledRow(sheet, 0, 0, 2, "Ingresos por origen", styles.titleStyle());
        createMergedStyledRow(sheet, 1, 0, 2, "Periodo: " + reporte.desde() + " a " + reporte.hasta(), styles.subtitleStyle());
        Row header = sheet.createRow(2);
        createTextCell(header, 0, "Rubro", styles.darkHeaderStyle());
        createTextCell(header, 1, "Monto", styles.darkHeaderStyle());
        createTextCell(header, 2, "% del total", styles.darkHeaderStyle());
        int rowIdx = 3;
        for (ContabilidadReporteMensualService.RubroBarra rubro : reporte.dashboard().rubros()) {
            Row row = sheet.createRow(rowIdx++);
            boolean zebra = isZebra(rowIdx);
            createTextCell(row, 0, normalizeRubroLabel(rubro.nombre()), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createMoneyCell(row, 1, rubro.monto(), zebra ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle());
            createTextCell(row, 2, formatPercent(rubro.monto(), totalCobrado), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
        }
        Row totalRow = sheet.createRow(rowIdx);
        createTextCell(totalRow, 0, "TOTAL COBRADO", styles.totalLabelStyle());
        createMoneyCell(totalRow, 1, totalCobrado, styles.totalMoneyStyle());
        createTextCell(totalRow, 2, "100.00%", styles.totalLabelStyle());
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, rowIdx, 0, 2));
        applySheetWidths(sheet, new int[]{8200, 4200, 3600});
    }

    private void populateReporteMensualHonorariosResumenSheet(Sheet sheet,
                                                              ContabilidadReporteMensualService.ReporteMensualResultado reporte,
                                                              List<ReporteMensualAgrupadoRow> honorariosAgrupados,
                                                              BigDecimal totalHonorariosDetalle,
                                                              ReporteMensualExcelStyles styles) {
        sheet.setDisplayGridlines(false);
        createMergedStyledRow(sheet, 0, 0, 4, "Honorarios por pagar", styles.titleStyle());
        createMergedStyledRow(sheet, 1, 0, 4, "Periodo: " + reporte.desde() + " a " + reporte.hasta(), styles.subtitleStyle());
        Row header = sheet.createRow(2);
        createTextCell(header, 0, "Doctor / Destino", styles.darkHeaderStyle());
        createTextCell(header, 1, "Rol/Cargo", styles.darkHeaderStyle());
        createTextCell(header, 2, "Origen", styles.darkHeaderStyle());
        createTextCell(header, 3, "Método de pago", styles.darkHeaderStyle());
        createTextCell(header, 4, "Monto", styles.darkHeaderStyle());

        int rowIdx = 3;
        for (ReporteMensualAgrupadoRow rowValue : honorariosAgrupados) {
            Row row = sheet.createRow(rowIdx++);
            boolean zebra = isZebra(rowIdx);
            createTextCell(row, 0, rowValue.doctorNombre(), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createTextCell(row, 1, rowValue.cargo(), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createTextCell(row, 2, rowValue.origen(), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createTextCell(row, 3, rowValue.metodoPago(), zebra ? styles.zebraTextCellStyle() : styles.textCellStyle());
            createMoneyCell(row, 4, rowValue.monto(), zebra ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle());
        }
        Row totalRow = sheet.createRow(rowIdx);
        createTextCell(totalRow, 0, "TOTAL HONORARIOS", styles.totalLabelStyle());
        createTextCell(totalRow, 1, "", styles.totalLabelStyle());
        createTextCell(totalRow, 2, "", styles.totalLabelStyle());
        createTextCell(totalRow, 3, "", styles.totalLabelStyle());
        createMoneyCell(totalRow, 4, totalHonorariosDetalle, styles.totalMoneyStyle());
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, rowIdx, 0, 4));
        applySheetWidths(sheet, new int[]{9000, 6200, 4200, 4200, 4200});
    }

    private void populateReporteMensualDetallePacientesSheet(Sheet sheet,
                                                             ContabilidadReporteMensualService.ReporteMensualResultado reporte,
                                                             List<ContabilidadReporteMensualService.ReporteMensualFila> filas,
                                                             BigDecimal totalCobrado,
                                                             BigDecimal totalHonorariosDetalle,
                                                             BigDecimal netoClinica,
                                                             ReporteMensualExcelStyles styles) {
        sheet.setDisplayGridlines(false);
        createMergedStyledRow(sheet, 0, 0, 13, "Detalle pacientes", styles.titleStyle());
        createMergedStyledRow(sheet, 1, 0, 13, "Periodo: " + reporte.desde() + " a " + reporte.hasta() + " | Módulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()), styles.subtitleStyle());
        String[] headers = {
                "Fecha", "Paciente", "Procedimiento", "Tipo atención", "Habitación", "Método pago",
                "Hospitalización", "Laboratorios", "Farmacia Global", "Farmacia Público",
                "Total cobrado", "Honorarios cobrados", "Honorarios por pagar", "Neto clínica"
        };
        Row header = sheet.createRow(2);
        for (int i = 0; i < headers.length; i++) {
            createTextCell(header, i, headers[i], styles.darkHeaderStyle());
        }
        int rowIdx = 3;
        for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
            BigDecimal honorariosPagar = calculateHonorariosPorPagar(fila);
            Row row = sheet.createRow(rowIdx++);
            boolean zebra = isZebra(rowIdx);
            CellStyle textStyle = zebra ? styles.zebraTextCellStyle() : styles.textCellStyle();
            CellStyle moneyStyle = zebra ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle();
            createTextCell(row, 0, formatDateTime(fila.fecha()), textStyle);
            createTextCell(row, 1, nonNull(fila.pacienteNombre()), textStyle);
            createTextCell(row, 2, nonNull(fila.procedimiento()), textStyle);
            createTextCell(row, 3, formatTipoAtencion(fila.tipoAtencion()), textStyle);
            createTextCell(row, 4, nonNull(fila.habitacionNombre()), textStyle);
            createTextCell(row, 5, nonNull(fila.metodoPago()), textStyle);
            createMoneyCell(row, 6, fila.hospitalizacion(), moneyStyle);
            createMoneyCell(row, 7, fila.laboratorios(), moneyStyle);
            createMoneyCell(row, 8, fila.farmaciaGlobal(), moneyStyle);
            createMoneyCell(row, 9, fila.farmaciaPublico(), moneyStyle);
            createMoneyCell(row, 10, fila.totalPaciente(), moneyStyle);
            createMoneyCell(row, 11, fila.honorarios(), moneyStyle);
            createMoneyCell(row, 12, honorariosPagar, moneyStyle);
            createMoneyCell(row, 13, nvl(fila.totalPaciente()).subtract(honorariosPagar), moneyStyle);
        }
        Row totalRow = sheet.createRow(rowIdx);
        createTextCell(totalRow, 9, "TOTAL", styles.totalLabelStyle());
        createMoneyCell(totalRow, 10, totalCobrado, styles.totalMoneyStyle());
        createMoneyCell(totalRow, 11, reporte.dashboard().rubros().stream()
                .filter(r -> normalizeRubroLabel(r.nombre()).equalsIgnoreCase("Honorarios cobrados"))
                .map(ContabilidadReporteMensualService.RubroBarra::monto)
                .findFirst()
                .orElse(BigDecimal.ZERO), styles.totalMoneyStyle());
        createMoneyCell(totalRow, 12, totalHonorariosDetalle, styles.totalMoneyStyle());
        createMoneyCell(totalRow, 13, netoClinica, styles.totalMoneyStyle());
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, rowIdx, 0, headers.length - 1));
        applySheetWidths(sheet, new int[]{4200, 9000, 13000, 4200, 5600, 4200, 4200, 4200, 4600, 4600, 4300, 4700, 4700, 4300});
    }

    private void populateReporteMensualDetalleHonorariosSheet(Sheet sheet,
                                                              ContabilidadReporteMensualService.ReporteMensualResultado reporte,
                                                              List<ReporteMensualHonorarioRow> honorarioRows,
                                                              BigDecimal totalHonorariosDetalle,
                                                              ReporteMensualExcelStyles styles) {
        sheet.setDisplayGridlines(false);
        createMergedStyledRow(sheet, 0, 0, 9, "Detalle honorarios", styles.titleStyle());
        createMergedStyledRow(sheet, 1, 0, 9, "Periodo: " + reporte.desde() + " a " + reporte.hasta() + " | Módulo: " + reporteMensualModuloLabel(reporte.moduloSeleccionado()), styles.subtitleStyle());
        String[] headers = {"ID", "Fecha", "Paciente", "Procedimiento", "Habitación", "Doctor", "Rol/Cargo", "Origen", "Monto honorario", "Método pago"};
        Row header = sheet.createRow(2);
        for (int i = 0; i < headers.length; i++) {
            createTextCell(header, i, headers[i], styles.darkHeaderStyle());
        }
        int rowIdx = 3;
        for (ReporteMensualHonorarioRow rowValue : honorarioRows) {
            Row row = sheet.createRow(rowIdx++);
            boolean zebra = isZebra(rowIdx);
            CellStyle textStyle = zebra ? styles.zebraTextCellStyle() : styles.textCellStyle();
            CellStyle moneyStyle = zebra ? styles.zebraMoneyCellStyle() : styles.moneyCellStyle();
            if (rowValue.mostrarContexto()) {
                createNumberCell(row, 0, BigDecimal.valueOf(rowValue.pacienteId()), textStyle);
                createTextCell(row, 1, formatDateTime(rowValue.fecha()), textStyle);
                createTextCell(row, 2, rowValue.pacienteNombre(), textStyle);
                createTextCell(row, 3, rowValue.procedimiento(), textStyle);
                createTextCell(row, 4, rowValue.habitacionNombre(), textStyle);
                createTextCell(row, 9, rowValue.metodoPago(), textStyle);
            } else {
                createBlankCell(row, 0, textStyle);
                createBlankCell(row, 1, textStyle);
                createBlankCell(row, 2, textStyle);
                createBlankCell(row, 3, textStyle);
                createBlankCell(row, 4, textStyle);
                createBlankCell(row, 9, textStyle);
            }
            createTextCell(row, 5, rowValue.doctorNombre(), textStyle);
            createTextCell(row, 6, rowValue.cargo(), textStyle);
            createTextCell(row, 7, rowValue.origen(), textStyle);
            createMoneyCell(row, 8, rowValue.monto(), moneyStyle);
        }
        Row totalRow = sheet.createRow(rowIdx);
        createTextCell(totalRow, 7, "TOTAL HONORARIOS", styles.totalLabelStyle());
        createMoneyCell(totalRow, 8, totalHonorariosDetalle, styles.totalMoneyStyle());
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, rowIdx, 0, 9));
        applySheetWidths(sheet, new int[]{1800, 4200, 8200, 13000, 5600, 8800, 6200, 4200, 4300, 4200});
    }

    private List<ReporteMensualHonorarioRow> buildReporteMensualHonorarioRows(List<ContabilidadReporteMensualService.ReporteMensualFila> filas) {
        List<ReporteMensualHonorarioRow> rows = new ArrayList<>();
        int pacienteId = 1;
        for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
            if (fila == null) {
                continue;
            }
            List<ContabilidadReporteMensualService.HonorarioDetalle> honorarios = fila.honorariosDetalle();
            if (honorarios == null || honorarios.isEmpty()) {
                rows.add(new ReporteMensualHonorarioRow(
                        pacienteId,
                        true,
                        fila.fecha(),
                        nonNull(fila.pacienteNombre()),
                        nonNull(fila.procedimiento()),
                        nonNull(fila.habitacionNombre()),
                        "SIN DETALLE",
                        "",
                        "",
                        nvl(fila.honorarios()),
                        nonNull(fila.metodoPago())
                ));
                pacienteId++;
                continue;
            }
            boolean primeraFilaGrupo = true;
            for (ContabilidadReporteMensualService.HonorarioDetalle honorario : honorarios) {
                rows.add(new ReporteMensualHonorarioRow(
                        pacienteId,
                        primeraFilaGrupo,
                        fila.fecha(),
                        nonNull(fila.pacienteNombre()),
                        nonNull(fila.procedimiento()),
                        nonNull(fila.habitacionNombre()),
                        nonNull(honorario.doctorNombre()),
                        nonNull(honorario.cargo()),
                        nonNull(honorario.origen()),
                        nvl(honorario.monto()),
                        nonNull(fila.metodoPago())
                ));
                primeraFilaGrupo = false;
            }
            pacienteId++;
        }
        return rows;
    }

    private List<ReporteMensualAgrupadoRow> buildReporteMensualHonorariosAgrupados(List<ReporteMensualHonorarioRow> honorarioRows) {
        Map<String, ReporteMensualAgrupadoRow> grouped = new LinkedHashMap<>();
        for (ReporteMensualHonorarioRow row : honorarioRows) {
            String key = String.join("|", row.doctorNombre(), row.cargo(), row.origen(), row.metodoPago());
            ReporteMensualAgrupadoRow current = grouped.get(key);
            if (current == null) {
                grouped.put(key, new ReporteMensualAgrupadoRow(row.doctorNombre(), row.cargo(), row.origen(), row.metodoPago(), nvl(row.monto())));
            } else {
                grouped.put(key, new ReporteMensualAgrupadoRow(
                        current.doctorNombre(),
                        current.cargo(),
                        current.origen(),
                        current.metodoPago(),
                        current.monto().add(nvl(row.monto()))
                ));
            }
        }
        return new ArrayList<>(grouped.values());
    }

    private Map<String, BigDecimal> buildReporteMensualIngresosPorMetodo(List<ContabilidadReporteMensualService.ReporteMensualFila> filas) {
        Map<String, BigDecimal> out = new LinkedHashMap<>();
        for (ContabilidadReporteMensualService.ReporteMensualFila fila : filas) {
            if (fila == null) {
                continue;
            }
            String metodo = nonNull(fila.metodoPago()).isBlank() ? "SIN REGISTRO" : nonNull(fila.metodoPago());
            out.merge(metodo, nvl(fila.totalPaciente()), BigDecimal::add);
        }
        return out;
    }

    private BigDecimal sumReporteMensualHonorarioRows(List<ReporteMensualHonorarioRow> honorarioRows) {
        BigDecimal total = BigDecimal.ZERO;
        for (ReporteMensualHonorarioRow row : honorarioRows) {
            total = total.add(nvl(row.monto()));
        }
        return total;
    }

    private BigDecimal calculateHonorariosPorPagar(ContabilidadReporteMensualService.ReporteMensualFila fila) {
        if (fila == null) {
            return BigDecimal.ZERO;
        }
        List<ContabilidadReporteMensualService.HonorarioDetalle> honorarios = fila.honorariosDetalle();
        if (honorarios == null || honorarios.isEmpty()) {
            return nvl(fila.honorarios());
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ContabilidadReporteMensualService.HonorarioDetalle honorario : honorarios) {
            total = total.add(honorario == null ? BigDecimal.ZERO : nvl(honorario.monto()));
        }
        return total;
    }

    private String normalizeRubroLabel(String value) {
        String normalized = nonNull(value)
                .replace("Honorarios", "Honorarios cobrados")
                .replace("Farmacia al Público", "Farmacia Público");
        return normalized;
    }

    private String formatPercent(BigDecimal value, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            return "0.00%";
        }
        BigDecimal percent = nvl(value).multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP);
        return percent.toPlainString() + "%";
    }

    private String formatTipoAtencion(ContabilidadReporteMensualService.TipoAtencion tipoAtencion) {
        if (tipoAtencion == null) {
            return "";
        }
        return switch (tipoAtencion) {
            case CONSULTA -> "Consulta";
            case CIRUGIA -> "Cirugía";
            case CIRUGIA_MENOR -> "Cirugía Menor";
            case EMERGENCIA -> "Emergencia";
        };
    }

    private void createMergedStyledRow(Sheet sheet, int rowIndex, int fromCol, int toCol, String value, CellStyle style) {
        Row row = getOrCreateRow(sheet, rowIndex);
        createTextCell(row, fromCol, value, style);
        for (int col = fromCol + 1; col <= toCol; col++) {
            createTextCell(row, col, "", style);
        }
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, fromCol, toCol));
    }

    private void createTextCell(Row row, int index, String value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void createMoneyCell(Row row, int index, BigDecimal value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(nvl(value).doubleValue());
        cell.setCellStyle(style);
    }

    private void createNumberCell(Row row, int index, BigDecimal value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(nvl(value).doubleValue());
        cell.setCellStyle(style);
    }

    private void createBlankCell(Row row, int index, CellStyle style) {
        var cell = row.createCell(index);
        cell.setBlank();
        cell.setCellStyle(style);
    }

    private Row getOrCreateRow(Sheet sheet, int rowIndex) {
        Row row = sheet.getRow(rowIndex);
        return row != null ? row : sheet.createRow(rowIndex);
    }

    private void applySheetWidths(Sheet sheet, int[] widths) {
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, widths[i]);
        }
    }

    private void addReporteMensualLogo(Workbook workbook, Sheet sheet) {
        try {
            byte[] logo = readLogoPngBytes();
            int pictureIndex = workbook.addPicture(logo, XSSFWorkbook.PICTURE_TYPE_PNG);
            var drawing = sheet.createDrawingPatriarch();
            var anchor = workbook.getCreationHelper().createClientAnchor();
            anchor.setCol1(0);
            anchor.setRow1(0);
            anchor.setCol2(2);
            anchor.setRow2(3);
            drawing.createPicture(anchor, pictureIndex).resize(0.9);
        } catch (Exception ignored) {
        }
    }

    private void applyFill(XSSFCellStyle style, String hexColor) {
        style.setFillForegroundColor(new XSSFColor(Color.decode(hexColor), null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    }

    private void applyBorders(XSSFCellStyle style, String hexColor, BorderStyle borderStyle) {
        XSSFColor color = new XSSFColor(Color.decode(hexColor), null);
        style.setBorderBottom(borderStyle);
        style.setBorderTop(borderStyle);
        style.setBorderLeft(borderStyle);
        style.setBorderRight(borderStyle);
        style.setBottomBorderColor(color);
        style.setTopBorderColor(color);
        style.setLeftBorderColor(color);
        style.setRightBorderColor(color);
    }

    private boolean isZebra(int rowIndex) {
        return rowIndex % 2 == 0;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record ReporteMensualExcelStyles(
            CellStyle titleStyle,
            CellStyle subtitleStyle,
            CellStyle darkHeaderStyle,
            CellStyle greenHeaderStyle,
            CellStyle totalLabelStyle,
            CellStyle totalMoneyStyle,
            CellStyle textCellStyle,
            CellStyle zebraTextCellStyle,
            CellStyle moneyCellStyle,
            CellStyle zebraMoneyCellStyle,
            CellStyle kpiLabelStyle,
            CellStyle kpiMoneyStyle,
            CellStyle kpiValueStyle
    ) {
    }

    private record ReporteMensualHonorarioRow(
            int pacienteId,
            boolean mostrarContexto,
            LocalDateTime fecha,
            String pacienteNombre,
            String procedimiento,
            String habitacionNombre,
            String doctorNombre,
            String cargo,
            String origen,
            BigDecimal monto,
            String metodoPago
    ) {
    }

    private record ReporteMensualAgrupadoRow(
            String doctorNombre,
            String cargo,
            String origen,
            String metodoPago,
            BigDecimal monto
    ) {
    }

    private String reporteMensualModuloLabel(String modulo) {
        if (modulo == null) {
            return "";
        }
        if ("cirugia-menor".equalsIgnoreCase(modulo)) {
            return "Cirugía Menor";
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
        StringBuilder sb = new StringBuilder("&mesNumero=")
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

    private String buildReporteInsumosFarmaciaExportUrl(String formato,
                                                         LocalDate desde,
                                                         LocalDate hasta,
                                                         Map<String, String> tableFilters) {
        LocalDate desdeSafe = desde == null ? LocalDate.now() : desde;
        LocalDate hastaSafe = hasta == null ? LocalDate.now() : hasta;
        StringBuilder url = new StringBuilder("/contabilidad/reporte-insumos-farmacia/")
                .append(formato)
                .append("?desde=").append(desdeSafe)
                .append("&hasta=").append(hastaSafe);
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

    private Map<String, String> buildTableFiltersMapReporteInsumosFarmacia(String... values) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            out.put("tf" + i, values[i]);
        }
        return out;
    }

    private List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> applyTableFiltersReporteInsumosFarmacia(
            List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filas,
            String... filtersRaw
    ) {
        return ReporteInsumosFiltros.aplicar(filas, filtersRaw);
    }

    private List<ReporteInsumosFarmaciaVistaRow> buildReporteInsumosFarmaciaVistaRows(
            List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filas
    ) {
        if (filas == null || filas.isEmpty()) {
            return List.of();
        }
        Map<String, List<ContabilidadReporteInsumosFarmaciaService.ReporteFila>> grupos = new LinkedHashMap<>();
        for (ContabilidadReporteInsumosFarmaciaService.ReporteFila fila : filas) {
            if (fila == null) {
                continue;
            }
            String key = formatDateTime(fila.fecha()) + "|" + nonNull(fila.modulo()) + "|" + nonNull(fila.paciente()) + "|" + nonNull(fila.habitacion());
            grupos.computeIfAbsent(key, ignored -> new ArrayList<>()).add(fila);
        }

        List<ReporteInsumosFarmaciaVistaRow> out = new ArrayList<>();
        for (List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> group : grupos.values()) {
            BigDecimal subtotal = BigDecimal.ZERO;
            ContabilidadReporteInsumosFarmaciaService.ReporteFila first = group.getFirst();
            out.add(new ReporteInsumosFarmaciaVistaRow(
                    first.fecha(),
                    first.usuario(),
                    first.paciente(),
                    first.habitacion(),
                    "",
                    "",
                    subtotal,
                    false,
                    true
            ));
            for (int i = 0; i < group.size(); i++) {
                ContabilidadReporteInsumosFarmaciaService.ReporteFila fila = group.get(i);
                boolean mostrarContexto = i == 0;
                subtotal = subtotal.add(nvl(fila.cantidad()));
                ReporteInsumosFarmaciaVistaRow detailRow = new ReporteInsumosFarmaciaVistaRow(
                        fila.fecha(),
                        fila.usuario(),
                        fila.paciente(),
                        fila.habitacion(),
                        fila.tipo(),
                        fila.nombre(),
                        fila.cantidad(),
                        mostrarContexto,
                        false
                );
                out.add(detailRow);
            }
            int subtotalIndex = out.size() - group.size() - 1;
            out.set(subtotalIndex, new ReporteInsumosFarmaciaVistaRow(
                    first.fecha(),
                    first.usuario(),
                    first.paciente(),
                    first.habitacion(),
                    "",
                    "",
                    subtotal,
                    false,
                    true
            ));
        }
        return out;
    }

    private BigDecimal sumCantidadReporteInsumosFarmacia(List<ContabilidadReporteInsumosFarmaciaService.ReporteFila> filas) {
        if (filas == null || filas.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ContabilidadReporteInsumosFarmaciaService.ReporteFila fila : filas) {
            if (fila == null || fila.cantidad() == null) {
                continue;
            }
            total = total.add(fila.cantidad());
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

    private String formatQuantityNumber(BigDecimal value) {
        BigDecimal amount = (value == null ? BigDecimal.ZERO : value);
        return amount.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private void setQuantityCell(Row row, int index, BigDecimal value, CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue((value == null ? BigDecimal.ZERO : value).setScale(0, RoundingMode.HALF_UP).doubleValue());
        cell.setCellStyle(style);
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

    private record ReporteInsumosFarmaciaVistaRow(
            LocalDateTime fecha,
            String usuario,
            String paciente,
            String habitacion,
            String tipo,
            String nombre,
            BigDecimal cantidad,
            boolean mostrarContexto,
            boolean subtotal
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

