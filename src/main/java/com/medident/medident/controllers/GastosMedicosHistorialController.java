package com.medident.medident.controllers;

import com.medident.medident.model.CobroCuentaHospitalaria;
import com.medident.medident.model.CobroCuentaHospitalariaPagoDetalle;
import com.medident.medident.model.CmHabitacion;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.GmResumenHistorico;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.repositories.GmResumenHistoricoRepository;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.CirugiaMenorHabitacionService;
import com.medident.medident.services.GmHabitacionService;
import com.medident.medident.services.CorreccionCuentaCerradaService;
import com.medident.medident.services.pdf.PdfEstiloInstitucional;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
public class GastosMedicosHistorialController {

    private final GmMovimientoCuentaRepository movimientoRepo;
    private final GmHabitacionService gmHabitacionService;
    private final EmergenciaHabitacionService emHabitacionService;
    private final CirugiaMenorHabitacionService cmHabitacionService;
    private final GmResumenHistoricoRepository resumenHistoricoRepository;
    private final CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository;
    private final CorreccionCuentaCerradaService correccionCuentaCerradaService;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

    public GastosMedicosHistorialController(
            GmMovimientoCuentaRepository movimientoRepo,
            GmHabitacionService gmHabitacionService,
            EmergenciaHabitacionService emHabitacionService,
            CirugiaMenorHabitacionService cmHabitacionService,
            GmResumenHistoricoRepository resumenHistoricoRepository,
            CobroCuentaHospitalariaRepository cobroCuentaHospitalariaRepository,
            CorreccionCuentaCerradaService correccionCuentaCerradaService
    ) {
        this.movimientoRepo = movimientoRepo;
        this.gmHabitacionService = gmHabitacionService;
        this.emHabitacionService = emHabitacionService;
        this.cmHabitacionService = cmHabitacionService;
        this.resumenHistoricoRepository = resumenHistoricoRepository;
        this.cobroCuentaHospitalariaRepository = cobroCuentaHospitalariaRepository;
        this.correccionCuentaCerradaService = correccionCuentaCerradaService;
    }

    @GetMapping("/gastos-medicos/historial")
    public String historial(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            @RequestParam(value = "modulo", required = false) String modulo,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId, modulo);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/lista";
    }

    @PostMapping("/gastos-medicos/historial/cuentas/{resumenUuid}/eliminar")
    @Transactional
    public String eliminarCuentaFinalizada(
            @PathVariable String resumenUuid,
            @RequestParam(value = "vista", required = false, defaultValue = "habitaciones") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            @RequestParam(value = "modulo", required = false) String modulo,
            RedirectAttributes ra
    ) {
        String redirectUrl = buildHistorialRedirect(vista, periodo, desdeStr, hastaStr, habitacionId, modulo);
        String uuid = safe(resumenUuid);

        if (!usuarioActualEsAdmin()) {
            ra.addFlashAttribute("error", "No es posible esta accion sin Administrador.");
            return redirectUrl;
        }

        if (isBlank(uuid)) {
            ra.addFlashAttribute("error", "No se encontro la cuenta seleccionada para eliminar.");
            return redirectUrl;
        }

        Optional<GmResumenHistorico> resumenOpt = resumenHistoricoRepository.findByResumenUuid(uuid);
        if (resumenOpt.isEmpty()) {
            ra.addFlashAttribute("error", "No se encontro la cuenta seleccionada para eliminar.");
            return redirectUrl;
        }

        GmResumenHistorico resumen = resumenOpt.get();
        CleanupCuentaResult cleanup = eliminarRastrosCuentaFinalizada(uuid, resumen);

        ra.addFlashAttribute(
                "success",
                "Cuenta eliminada correctamente. Resumenes: "
                        + cleanup.resumenesEliminados
                        + ", movimientos: "
                        + cleanup.movimientosEliminados
                        + ", cobros: "
                        + cleanup.cobrosEliminados
                        + "."
        );
        return redirectUrl;
    }

    @PostMapping("/gastos-medicos/historial/cuentas/{resumenUuid}/restaurar")
    @Transactional
    public String restaurarCuentaFinalizada(
            @PathVariable String resumenUuid,
            @RequestParam(value = "vista", required = false, defaultValue = "habitaciones") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            @RequestParam(value = "modulo", required = false) String modulo,
            RedirectAttributes ra
    ) {
        String redirectUrl = buildHistorialRedirect(vista, periodo, desdeStr, hastaStr, habitacionId, modulo);
        String uuid = safe(resumenUuid);

        if (isBlank(uuid)) {
            ra.addFlashAttribute("error", "No se encontro la cuenta seleccionada para restaurar.");
            return redirectUrl;
        }

        Optional<GmResumenHistorico> resumenOpt = resumenHistoricoRepository.findByResumenUuid(uuid);
        if (resumenOpt.isEmpty()) {
            ra.addFlashAttribute("error", "No se encontro la cuenta seleccionada para restaurar.");
            return redirectUrl;
        }

        GmResumenHistorico resumen = resumenOpt.get();
        try {
            if (isEmergenciaId(resumen.getHabitacionId())) {
                emHabitacionService.restaurarCuentaFinalizada(resumen);
            } else if (isCirugiaMenorId(resumen.getHabitacionId())) {
                cmHabitacionService.restaurarCuentaFinalizada(resumen);
            } else {
                gmHabitacionService.restaurarCuentaFinalizada(resumen);
            }
            eliminarRastrosCuentaFinalizada(uuid, resumen);
            ra.addFlashAttribute(
                    "success",
                    "Cuenta restaurada correctamente en " + fallbackHabitacionNombre(resumen.getHabitacionId(), resumen.getHabitacionNombre()) + "."
            );
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return redirectUrl;
    }

    @GetMapping("/gastos-medicos/historial/pdf")
    public String historialPdf(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            @RequestParam(value = "modulo", required = false) String modulo,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId, modulo);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/historial-pdf";
    }

    @GetMapping("/gastos-medicos/historial/resumen/pdf")
    public String historialResumenPdf(
            @RequestParam("habitacionId") Long habitacionId,
            @RequestParam(value = "resumenUuid", required = false) String resumenUuid,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "pacienteNombre", required = false) String pacienteNombre,
            @RequestParam(value = "pacienteEdad", required = false) Integer pacienteEdad,
            @RequestParam(value = "diagnostico", required = false) String diagnostico,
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
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        GmResumenHistorico historico = resolveResumenHistorico(
                resumenUuid,
                habitacionId,
                pacienteNombre,
                pacienteEdad,
                diagnostico,
                desde,
                hasta
        );

        if (historico == null) {
            return "redirect:/gastos-medicos/historial?vista=habitaciones&periodo="
                    + periodoNorm
                    + "&desde=" + desde
                    + "&hasta=" + hasta
                    + "&habitacionId=" + habitacionId;
        }

        model.addAttribute("resumen", buildResumenDesdeHistorico(historico));
        model.addAttribute("id", habitacionId);
        return "gastos-medicos/habitaciones/resumen-pdf";
    }

    @GetMapping("/gastos-medicos/historial/emergencia/resumen/pdf")
    public String historialResumenEmergenciaPdf(
            @RequestParam("habitacionId") Long habitacionId,
            @RequestParam(value = "resumenUuid", required = false) String resumenUuid,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "pacienteNombre", required = false) String pacienteNombre,
            @RequestParam(value = "pacienteEdad", required = false) Integer pacienteEdad,
            @RequestParam(value = "diagnostico", required = false) String diagnostico,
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
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        GmResumenHistorico historico = resolveResumenHistorico(
                resumenUuid,
                habitacionId,
                pacienteNombre,
                pacienteEdad,
                diagnostico,
                desde,
                hasta
        );

        if (historico == null) {
            return "redirect:/gastos-medicos/historial?vista=habitaciones&periodo="
                    + periodoNorm
                    + "&desde=" + desde
                    + "&hasta=" + hasta
                    + "&habitacionId=" + habitacionId;
        }

        model.addAttribute("resumen", buildResumenEmergenciaDesdeHistorico(historico));
        return "emergencia/resumen-pdf";
    }

    @GetMapping("/gastos-medicos/historial/cirugia-menor/resumen/pdf")
    public String historialResumenCirugiaMenorPdf(
            @RequestParam("habitacionId") Long habitacionId,
            @RequestParam(value = "resumenUuid", required = false) String resumenUuid,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "pacienteNombre", required = false) String pacienteNombre,
            @RequestParam(value = "pacienteEdad", required = false) Integer pacienteEdad,
            @RequestParam(value = "diagnostico", required = false) String diagnostico,
            Model model
    ) {
        String periodoNorm = normalizePeriodo(periodo);
        LocalDate hoy = LocalDate.now();
        LocalDate desde = parseDateOrDefault(desdeStr, hoy);
        LocalDate hasta = "rango".equalsIgnoreCase(periodoNorm)
                ? parseDateOrDefault(hastaStr, hoy)
                : desde;
        if (hasta.isBefore(desde)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }

        GmResumenHistorico historico = resolveResumenHistorico(
                resumenUuid, habitacionId, pacienteNombre, pacienteEdad, diagnostico, desde, hasta
        );
        if (historico == null) {
            return "redirect:/gastos-medicos/historial?vista=habitaciones&periodo="
                    + periodoNorm + "&desde=" + desde + "&hasta=" + hasta + "&habitacionId=" + habitacionId;
        }

        model.addAttribute("resumen", buildResumenEmergenciaDesdeHistorico(historico));
        return "cirugia-menor/resumen-pdf";
    }

    @GetMapping("/gastos-medicos/historial/pdf-todos")
    public ResponseEntity<byte[]> descargarTodosLosPdf(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "modulo", required = false) String modulo
    ) {
        try {
            String periodoNorm = normalizePeriodo(periodo);
            String moduloNorm = normalizeModulo(modulo);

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
                LocalDate d = parseDateOrDefault(desdeStr, hoy);
                desde = d;
                hasta = d;
            }

            LocalDateTime desdeDT = desde.atStartOfDay();
            LocalDateTime hastaDT = hasta.plusDays(1).atStartOfDay().minusNanos(1);

            List<Fila> filas = buildFilasDetallePeriodo(desdeDT, hastaDT, periodoNorm, desde, hasta, moduloNorm);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            com.itextpdf.text.Document document = new com.itextpdf.text.Document(PageSize.A4, 28, 28, 30, 30);
            PdfWriter.getInstance(document, out);
            document.open();

            PdfEstiloInstitucional.addLogoSiDisponible(document, 120f, 52f, Element.ALIGN_LEFT);

            com.itextpdf.text.Font titleFont = PdfEstiloInstitucional.titulo(16);
            com.itextpdf.text.Font subFont = PdfEstiloInstitucional.subtitulo(10);
            com.itextpdf.text.Font sectionFont = PdfEstiloInstitucional.encabezadoTabla(12);
            com.itextpdf.text.Font labelFont = PdfEstiloInstitucional.negrita(10);
            com.itextpdf.text.Font valueFont = PdfEstiloInstitucional.normal(10);
            com.itextpdf.text.Font valueBoldFont = PdfEstiloInstitucional.negrita(10);

            String tituloPdf = switch (moduloNorm) {
                case "emergencia" -> "Historial de Emergencia - PDFs del período";
                case "gastos-medicos" -> "Historial de Gastos Médicos - PDFs del período";
                default -> "Historial Financiero - PDFs del período";
            };
            Paragraph title = new Paragraph(tituloPdf, titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Período: " + ("rango".equals(periodoNorm) ? "Rango" : "Día")
                            + " | Desde: " + desde
                            + " | Hasta: " + hasta,
                    subFont
            );
            subtitle.setSpacingAfter(14f);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            document.add(subtitle);

            if (filas.isEmpty()) {
                Paragraph empty = new Paragraph("No hay registros para generar PDFs en el período seleccionado.", valueFont);
                empty.setSpacingBefore(20f);
                document.add(empty);
            } else {
                BigDecimal totalPeriodo = BigDecimal.ZERO;

                for (Fila fila : filas) {
                    totalPeriodo = totalPeriodo.add(zeroIfNull(fila.totalGeneral));

                    PdfPTable section = new PdfPTable(1);
                    section.setWidthPercentage(100f);
                    PdfPCell sectionCell = new PdfPCell(new Phrase(fallbackHabitacionNombre(fila.habitacionId, fila.habitacionNombre), sectionFont));
                    sectionCell.setBackgroundColor(PdfEstiloInstitucional.COLOR_BANNER);
                    sectionCell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
                    sectionCell.setPadding(8f);
                    section.addCell(sectionCell);
                    section.setSpacingBefore(8f);
                    section.setSpacingAfter(6f);
                    document.add(section);

                    PdfPTable info = new PdfPTable(new float[]{1.3f, 2.7f});
                    info.setWidthPercentage(100f);

                    addInfoCell(info, "Habitación", fallbackHabitacionNombre(fila.habitacionId, fila.habitacionNombre), labelFont, valueFont);
                    addInfoCell(info, "Paciente", isBlank(fila.pacienteNombre) ? "-" : fila.pacienteNombre, labelFont, valueFont);
                    addInfoCell(info, "Edad", fila.pacienteEdad == null ? "-" : String.valueOf(fila.pacienteEdad), labelFont, valueFont);
                    addInfoCell(info, "Diagnóstico", isBlank(fila.diagnostico) ? "-" : fila.diagnostico, labelFont, valueFont);
                    document.add(info);

                    PdfPTable totals = new PdfPTable(new float[]{1f, 1f, 1f, 1f, 1f});
                    totals.setWidthPercentage(100f);
                    totals.setSpacingBefore(8f);

                    addMoneyHeader(totals, "Farmacia", labelFont);
                    addMoneyHeader(totals, "Hosp. + Insumos", labelFont);
                    addMoneyHeader(totals, "Laboratorios", labelFont);
                    addMoneyHeader(totals, "Honorarios", labelFont);
                    addMoneyHeader(totals, "Total", labelFont);

                    addMoneyValue(totals, fila.totalFarmacia, valueFont);
                    addMoneyValue(totals, fila.totalHospInsumos, valueFont);
                    addMoneyValue(totals, fila.totalLaboratorios, valueFont);
                    addMoneyValue(totals, fila.totalHonorarios, valueFont);
                    addMoneyValue(totals, fila.totalGeneral, valueBoldFont);

                    document.add(totals);
                }

                PdfPTable finalTotal = new PdfPTable(new float[]{3f, 1f});
                finalTotal.setWidthPercentage(100f);
                finalTotal.setSpacingBefore(14f);

                PdfPCell totalLabel = new PdfPCell(new Phrase("TOTAL GENERAL DEL PER-ODO", valueBoldFont));
                totalLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
                totalLabel.setPadding(8f);
                totalLabel.setBackgroundColor(PdfEstiloInstitucional.COLOR_CELDA_RESALTADA);
                totalLabel.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
                finalTotal.addCell(totalLabel);

                PdfPCell totalValue = new PdfPCell(new Phrase(formatMoney(totalPeriodo), valueBoldFont));
                totalValue.setHorizontalAlignment(Element.ALIGN_RIGHT);
                totalValue.setPadding(8f);
                totalValue.setBackgroundColor(PdfEstiloInstitucional.COLOR_CELDA_RESALTADA);
                totalValue.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
                finalTotal.addCell(totalValue);

                document.add(finalTotal);
            }

            document.close();

            String prefijoArchivo = switch (moduloNorm) {
                case "emergencia" -> "historial_emergencia_todos_";
                case "gastos-medicos" -> "historial_gastos_medicos_todos_";
                default -> "historial_financiero_todos_";
            };

            String nombreArchivo = prefijoArchivo +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) +
                    ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", nombreArchivo);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(out.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/gastos-medicos/historial/excel")
    public ResponseEntity<byte[]> historialExcel(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            @RequestParam(value = "modulo", required = false) String modulo
    ) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            String moduloNorm = normalizeModulo(modulo);
            HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId, moduloNorm);

            Sheet sheet = workbook.createSheet("Historial GM");
            DataFormat dataFormat = workbook.createDataFormat();

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);
            subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font subtitleFont = workbook.createFont();
            subtitleFont.setFontHeightInPoints((short) 11);
            subtitleStyle.setFont(subtitleFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            textStyle.setBorderTop(BorderStyle.THIN);
            textStyle.setBorderBottom(BorderStyle.THIN);
            textStyle.setBorderLeft(BorderStyle.THIN);
            textStyle.setBorderRight(BorderStyle.THIN);
            textStyle.setWrapText(true);

            CellStyle centeredStyle = workbook.createCellStyle();
            centeredStyle.cloneStyleFrom(textStyle);
            centeredStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.cloneStyleFrom(textStyle);
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            moneyStyle.setDataFormat(dataFormat.getFormat("\"Q. \"#,##0.00"));

            CellStyle totalLabelStyle = workbook.createCellStyle();
            totalLabelStyle.cloneStyleFrom(headerStyle);
            totalLabelStyle.setAlignment(HorizontalAlignment.RIGHT);

            CellStyle totalMoneyStyle = workbook.createCellStyle();
            totalMoneyStyle.cloneStyleFrom(moneyStyle);
            totalMoneyStyle.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            totalMoneyStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font totalMoneyFont = workbook.createFont();
            totalMoneyFont.setBold(true);
            totalMoneyStyle.setFont(totalMoneyFont);

            boolean vistaHabitaciones = "habitaciones".equals(vm.vista);
            int lastColumn = vistaHabitaciones ? 7 : 5;

            Row rowTitulo = sheet.createRow(0);
            rowTitulo.setHeightInPoints(24);
            Cell tituloCell = rowTitulo.createCell(0);
            String tituloExcelBase = switch (moduloNorm) {
                case "emergencia" -> "Historial de Emergencia";
                case "gastos-medicos" -> "Historial de Gastos Médicos";
                default -> "Historial Financiero";
            };

            tituloCell.setCellValue(vistaHabitaciones
                    ? tituloExcelBase + " - Habitación"
                    : tituloExcelBase + " - General");
            tituloCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastColumn));

            Row rowSubtitulo = sheet.createRow(1);
            rowSubtitulo.setHeightInPoints(20);
            Cell subtituloCell = rowSubtitulo.createCell(0);

            String textoHabitacion = (vm.habitacionLabel != null && !vm.habitacionLabel.isBlank())
                    ? " | Habitación: " + vm.habitacionLabel
                    : "";

            subtituloCell.setCellValue(
                    "Período: " + vm.periodo.toUpperCase() +
                            " | Desde: " + vm.desde +
                            " | Hasta: " + vm.hasta +
                            textoHabitacion +
                            " | Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            );
            subtituloCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastColumn));

            int resumenStart = 3;

            Row resumen1 = sheet.createRow(resumenStart);
            Cell r10 = resumen1.createCell(0);
            r10.setCellValue("Total farmacia");
            r10.setCellStyle(totalLabelStyle);

            Cell r11 = resumen1.createCell(1);
            r11.setCellValue(vm.totalFarmacia.doubleValue());
            r11.setCellStyle(totalMoneyStyle);

            Cell r12 = resumen1.createCell(3);
            r12.setCellValue("Hosp. + Insumos");
            r12.setCellStyle(totalLabelStyle);

            Cell r13 = resumen1.createCell(4);
            r13.setCellValue(vm.totalHospInsumos.doubleValue());
            r13.setCellStyle(totalMoneyStyle);

            Row resumen2 = sheet.createRow(resumenStart + 1);
            Cell r20 = resumen2.createCell(0);
            r20.setCellValue("Laboratorios");
            r20.setCellStyle(totalLabelStyle);

            Cell r21 = resumen2.createCell(1);
            r21.setCellValue(vm.totalLaboratorios.doubleValue());
            r21.setCellStyle(totalMoneyStyle);

            Cell r22 = resumen2.createCell(3);
            r22.setCellValue("Honorarios");
            r22.setCellStyle(totalLabelStyle);

            Cell r23 = resumen2.createCell(4);
            r23.setCellValue(vm.totalHonorarios.doubleValue());
            r23.setCellStyle(totalMoneyStyle);

            Row resumen3 = sheet.createRow(resumenStart + 2);
            Cell r30 = resumen3.createCell(3);
            r30.setCellValue("Total general");
            r30.setCellStyle(totalLabelStyle);

            Cell r31 = resumen3.createCell(4);
            r31.setCellValue(vm.totalGeneral.doubleValue());
            r31.setCellStyle(totalMoneyStyle);

            int headerRowIndex = 7;
            Row headerRow = sheet.createRow(headerRowIndex);
            headerRow.setHeightInPoints(22);

            if (vistaHabitaciones) {
                String[] headers = {
                        "Habitación", "Paciente", "Edad", "Diagnóstico",
                        "Farmacia", "Hosp. + Insumos", "Laboratorios", "Honorarios", "Total"
                };
                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }
            } else {
                String[] headers = {
                        "Habitación", "Farmacia", "Hosp. + Insumos", "Laboratorios", "Honorarios", "Total"
                };
                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }
            }

            int rowIdx = headerRowIndex + 1;

            for (Fila f : safeList(vm.filas)) {
                Row row = sheet.createRow(rowIdx++);

                if (vistaHabitaciones) {
                    Cell c0 = row.createCell(0);
                    c0.setCellValue(f.habitacionNombre != null && !f.habitacionNombre.isBlank()
                            ? f.habitacionNombre
                            : (f.habitacionId != null ? "Habitación " + f.habitacionId : "-"));
                    c0.setCellStyle(textStyle);

                    Cell c1 = row.createCell(1);
                    c1.setCellValue(f.pacienteNombre != null && !f.pacienteNombre.isBlank() ? f.pacienteNombre : "-");
                    c1.setCellStyle(textStyle);

                    Cell c2 = row.createCell(2);
                    if (f.pacienteEdad != null) {
                        c2.setCellValue(f.pacienteEdad);
                    } else {
                        c2.setCellValue("-");
                    }
                    c2.setCellStyle(centeredStyle);

                    Cell c3 = row.createCell(3);
                    c3.setCellValue(f.diagnostico != null && !f.diagnostico.isBlank() ? f.diagnostico : "-");
                    c3.setCellStyle(textStyle);

                    Cell c4 = row.createCell(4);
                    c4.setCellValue(f.totalFarmacia != null ? f.totalFarmacia.doubleValue() : 0.0);
                    c4.setCellStyle(moneyStyle);

                    Cell c5 = row.createCell(5);
                    c5.setCellValue(f.totalHospInsumos != null ? f.totalHospInsumos.doubleValue() : 0.0);
                    c5.setCellStyle(moneyStyle);

                    Cell c6 = row.createCell(6);
                    c6.setCellValue(f.totalLaboratorios != null ? f.totalLaboratorios.doubleValue() : 0.0);
                    c6.setCellStyle(moneyStyle);

                    Cell c7 = row.createCell(7);
                    c7.setCellValue(f.totalHonorarios != null ? f.totalHonorarios.doubleValue() : 0.0);
                    c7.setCellStyle(moneyStyle);

                    Cell c8 = row.createCell(8);
                    c8.setCellValue(f.totalGeneral != null ? f.totalGeneral.doubleValue() : 0.0);
                    c8.setCellStyle(moneyStyle);

                } else {
                    Cell c0 = row.createCell(0);
                    c0.setCellValue(f.habitacionNombre != null && !f.habitacionNombre.isBlank()
                            ? f.habitacionNombre
                            : (f.habitacionId != null ? "Habitación " + f.habitacionId : "-"));
                    c0.setCellStyle(textStyle);

                    Cell c1 = row.createCell(1);
                    c1.setCellValue(f.totalFarmacia != null ? f.totalFarmacia.doubleValue() : 0.0);
                    c1.setCellStyle(moneyStyle);

                    Cell c2 = row.createCell(2);
                    c2.setCellValue(f.totalHospInsumos != null ? f.totalHospInsumos.doubleValue() : 0.0);
                    c2.setCellStyle(moneyStyle);

                    Cell c3 = row.createCell(3);
                    c3.setCellValue(f.totalLaboratorios != null ? f.totalLaboratorios.doubleValue() : 0.0);
                    c3.setCellStyle(moneyStyle);

                    Cell c4 = row.createCell(4);
                    c4.setCellValue(f.totalHonorarios != null ? f.totalHonorarios.doubleValue() : 0.0);
                    c4.setCellStyle(moneyStyle);

                    Cell c5 = row.createCell(5);
                    c5.setCellValue(f.totalGeneral != null ? f.totalGeneral.doubleValue() : 0.0);
                    c5.setCellStyle(moneyStyle);
                }
            }

            if (vistaHabitaciones) {
                sheet.setColumnWidth(0, 28 * 256);
                sheet.setColumnWidth(1, 28 * 256);
                sheet.setColumnWidth(2, 10 * 256);
                sheet.setColumnWidth(3, 34 * 256);
                sheet.setColumnWidth(4, 16 * 256);
                sheet.setColumnWidth(5, 18 * 256);
                sheet.setColumnWidth(6, 18 * 256);
                sheet.setColumnWidth(7, 16 * 256);
                sheet.setColumnWidth(8, 16 * 256);

                sheet.createFreezePane(0, headerRowIndex + 1);
                sheet.setAutoFilter(new CellRangeAddress(headerRowIndex, Math.max(headerRowIndex, rowIdx - 1), 0, 8));
            } else {
                sheet.setColumnWidth(0, 30 * 256);
                sheet.setColumnWidth(1, 16 * 256);
                sheet.setColumnWidth(2, 18 * 256);
                sheet.setColumnWidth(3, 18 * 256);
                sheet.setColumnWidth(4, 16 * 256);
                sheet.setColumnWidth(5, 16 * 256);

                sheet.createFreezePane(0, headerRowIndex + 1);
                sheet.setAutoFilter(new CellRangeAddress(headerRowIndex, Math.max(headerRowIndex, rowIdx - 1), 0, 5));
            }

            workbook.write(out);

            String prefijoExcel = switch (moduloNorm) {
                case "cirugia-menor" -> "historial_cirugia_menor_";
                case "emergencia" -> "historial_emergencia_";
                case "gastos-medicos" -> "historial_gastos_medicos_";
                default -> "historial_financiero_";
            };

            String nombreArchivo = prefijoExcel +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) +
                    ".xlsx";

            HttpHeaders headersHttp = new HttpHeaders();
            headersHttp.setContentType(MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            ));
            headersHttp.set(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + nombreArchivo + "\"");

            return ResponseEntity.ok()
                    .headers(headersHttp)
                    .body(out.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/gastos-medicos/historial/excel/honorarios")
    public ResponseEntity<byte[]> historialHonorariosExcel(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr
    ) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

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
                LocalDate d = parseDateOrDefault(desdeStr, hoy);
                desde = d;
                hasta = d;
            }

            LocalDateTime desdeDT = desde.atStartOfDay();
            LocalDateTime hastaDT = hasta.plusDays(1).atStartOfDay().minusNanos(1);

            List<GmResumenHistorico> historicos = safeList(
                    resumenHistoricoRepository.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(
                            desdeDT, hastaDT
                    )
            );

            List<HonorarioExcelRow> rows = buildHonorariosExcelRows(historicos);

            Sheet sheet = workbook.createSheet("Honorarios");
            DataFormat dataFormat = workbook.createDataFormat();

            CellStyle titleStyle = workbook.createCellStyle();
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);

            CellStyle subtitleStyle = workbook.createCellStyle();
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);
            subtitleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font subtitleFont = workbook.createFont();
            subtitleFont.setFontHeightInPoints((short) 11);
            subtitleStyle.setFont(subtitleFont);

            CellStyle sectionStyle = workbook.createCellStyle();
            sectionStyle.setAlignment(HorizontalAlignment.LEFT);
            sectionStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            sectionStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            sectionStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            sectionStyle.setBorderTop(BorderStyle.THIN);
            sectionStyle.setBorderBottom(BorderStyle.THIN);
            sectionStyle.setBorderLeft(BorderStyle.THIN);
            sectionStyle.setBorderRight(BorderStyle.THIN);
            Font sectionFont = workbook.createFont();
            sectionFont.setBold(true);
            sectionFont.setColor(IndexedColors.WHITE.getIndex());
            sectionStyle.setFont(sectionFont);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            textStyle.setBorderTop(BorderStyle.THIN);
            textStyle.setBorderBottom(BorderStyle.THIN);
            textStyle.setBorderLeft(BorderStyle.THIN);
            textStyle.setBorderRight(BorderStyle.THIN);
            textStyle.setWrapText(true);

            CellStyle centeredStyle = workbook.createCellStyle();
            centeredStyle.cloneStyleFrom(textStyle);
            centeredStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.cloneStyleFrom(textStyle);
            moneyStyle.setAlignment(HorizontalAlignment.RIGHT);
            moneyStyle.setDataFormat(dataFormat.getFormat("\"Q. \"#,##0.00"));

            CellStyle subtotalLabelStyle = workbook.createCellStyle();
            subtotalLabelStyle.cloneStyleFrom(textStyle);
            subtotalLabelStyle.setAlignment(HorizontalAlignment.RIGHT);
            subtotalLabelStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            subtotalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font subtotalLabelFont = workbook.createFont();
            subtotalLabelFont.setBold(true);
            subtotalLabelStyle.setFont(subtotalLabelFont);

            CellStyle subtotalMoneyStyle = workbook.createCellStyle();
            subtotalMoneyStyle.cloneStyleFrom(moneyStyle);
            subtotalMoneyStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            subtotalMoneyStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font subtotalMoneyFont = workbook.createFont();
            subtotalMoneyFont.setBold(true);
            subtotalMoneyStyle.setFont(subtotalMoneyFont);

            CellStyle grandLabelStyle = workbook.createCellStyle();
            grandLabelStyle.cloneStyleFrom(textStyle);
            grandLabelStyle.setAlignment(HorizontalAlignment.RIGHT);
            grandLabelStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            grandLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font grandLabelFont = workbook.createFont();
            grandLabelFont.setBold(true);
            grandLabelFont.setColor(IndexedColors.WHITE.getIndex());
            grandLabelStyle.setFont(grandLabelFont);

            CellStyle grandMoneyStyle = workbook.createCellStyle();
            grandMoneyStyle.cloneStyleFrom(moneyStyle);
            grandMoneyStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            grandMoneyStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font grandMoneyFont = workbook.createFont();
            grandMoneyFont.setBold(true);
            grandMoneyFont.setColor(IndexedColors.WHITE.getIndex());
            grandMoneyStyle.setFont(grandMoneyFont);

            Row rowTitulo = sheet.createRow(0);
            rowTitulo.setHeightInPoints(24);
            Cell tituloCell = rowTitulo.createCell(0);
            tituloCell.setCellValue("Listado de Honorarios Médicos");
            tituloCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

            Row rowSubtitulo = sheet.createRow(1);
            rowSubtitulo.setHeightInPoints(20);
            Cell subtituloCell = rowSubtitulo.createCell(0);
            subtituloCell.setCellValue(
                    "Período: " + periodoNorm.toUpperCase()
                            + " | Desde: " + desde
                            + " | Hasta: " + hasta
                            + " | Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            );
            subtituloCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 5));

            int rowIdx = 3;
            long contadorGlobal = 1L;
            BigDecimal totalGeneralHonorarios = BigDecimal.ZERO;

            Map<String, List<HonorarioExcelRow>> agrupado = new LinkedHashMap<>();
            for (HonorarioExcelRow row : rows) {
                agrupado.computeIfAbsent(row.habitacionNombre, k -> new ArrayList<>()).add(row);
            }

            for (Map.Entry<String, List<HonorarioExcelRow>> entry : agrupado.entrySet()) {
                String habitacion = entry.getKey();
                List<HonorarioExcelRow> detalle = entry.getValue();

                Row sectionRow = sheet.createRow(rowIdx++);
                Cell sectionCell = sectionRow.createCell(0);
                sectionCell.setCellValue(habitacion);
                sectionCell.setCellStyle(sectionStyle);
                sheet.addMergedRegion(new CellRangeAddress(sectionRow.getRowNum(), sectionRow.getRowNum(), 0, 5));

                Row headerRow = sheet.createRow(rowIdx++);
                String[] headers = {"ID", "Paciente", "Honorario", "Cargo", "Cantidad", "Total"};
                for (int i = 0; i < headers.length; i++) {
                    Cell cell = headerRow.createCell(i);
                    cell.setCellValue(headers[i]);
                    cell.setCellStyle(headerStyle);
                }

                BigDecimal subtotalHabitacion = BigDecimal.ZERO;

                for (HonorarioExcelRow item : detalle) {
                    Row row = sheet.createRow(rowIdx++);

                    Cell c0 = row.createCell(0);
                    c0.setCellValue(contadorGlobal++);
                    c0.setCellStyle(centeredStyle);

                    Cell c1 = row.createCell(1);
                    c1.setCellValue(item.pacienteNombre);
                    c1.setCellStyle(textStyle);

                    Cell c2 = row.createCell(2);
                    c2.setCellValue(item.honorarioNombre);
                    c2.setCellStyle(textStyle);

                    Cell c3 = row.createCell(3);
                    c3.setCellValue(item.cargo);
                    c3.setCellStyle(textStyle);

                    Cell c4 = row.createCell(4);
                    c4.setCellValue(item.cantidad.doubleValue());
                    c4.setCellStyle(moneyStyle);

                    Cell c5 = row.createCell(5);
                    c5.setCellValue(item.total.doubleValue());
                    c5.setCellStyle(moneyStyle);

                    subtotalHabitacion = subtotalHabitacion.add(item.cantidad);
                    totalGeneralHonorarios = totalGeneralHonorarios.add(item.cantidad);
                }

                Row subtotalRow = sheet.createRow(rowIdx++);
                Cell subtotalLabel = subtotalRow.createCell(0);
                subtotalLabel.setCellValue("Subtotal " + habitacion);
                subtotalLabel.setCellStyle(subtotalLabelStyle);
                sheet.addMergedRegion(new CellRangeAddress(subtotalRow.getRowNum(), subtotalRow.getRowNum(), 0, 4));

                Cell subtotalValue = subtotalRow.createCell(5);
                subtotalValue.setCellValue(subtotalHabitacion.doubleValue());
                subtotalValue.setCellStyle(subtotalMoneyStyle);

                rowIdx++;
            }

            Row totalRow = sheet.createRow(rowIdx);
            Cell totalLabel = totalRow.createCell(0);
            totalLabel.setCellValue("TOTAL GENERAL DE HONORARIOS");
            totalLabel.setCellStyle(grandLabelStyle);
            sheet.addMergedRegion(new CellRangeAddress(totalRow.getRowNum(), totalRow.getRowNum(), 0, 4));

            Cell totalValue = totalRow.createCell(5);
            totalValue.setCellValue(totalGeneralHonorarios.doubleValue());
            totalValue.setCellStyle(grandMoneyStyle);

            sheet.setColumnWidth(0, 10 * 256);
            sheet.setColumnWidth(1, 30 * 256);
            sheet.setColumnWidth(2, 28 * 256);
            sheet.setColumnWidth(3, 24 * 256);
            sheet.setColumnWidth(4, 16 * 256);
            sheet.setColumnWidth(5, 16 * 256);

            workbook.write(out);

            String nombreArchivo = "honorarios_medicos_"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                    + ".xlsx";

            HttpHeaders headersHttp = new HttpHeaders();
            headersHttp.setContentType(MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            ));
            headersHttp.set(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + nombreArchivo + "\"");

            return ResponseEntity.ok()
                    .headers(headersHttp)
                    .body(out.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    private void bindModel(Model model, HistorialVM vm) {
        model.addAttribute("vista", vm.vista);
        model.addAttribute("periodo", vm.periodo);
        model.addAttribute("desde", vm.desde);
        model.addAttribute("hasta", vm.hasta);

        model.addAttribute("habitacionId", vm.habitacionId);
        model.addAttribute("habitacionLabel", vm.habitacionLabel);
        model.addAttribute("habitacionesDisponibles", vm.habitacionesDisponibles);
        model.addAttribute("habitacionesEmergencia", vm.habitacionesEmergencia);
        model.addAttribute("habitacionesCirugiaMenor", vm.habitacionesCirugiaMenor);
        model.addAttribute("habitacionesGastosMedicos", vm.habitacionesGastosMedicos);

        model.addAttribute("filas", vm.filas);
        model.addAttribute("filasEmergencia", vm.filasEmergencia);
        model.addAttribute("filasCirugiaMenor", vm.filasCirugiaMenor);
        model.addAttribute("filasGastosMedicos", vm.filasGastosMedicos);

        model.addAttribute("filasCobro", vm.filasCobro);
        model.addAttribute("totalEfectivo", vm.totalEfectivo);
        model.addAttribute("totalTarjeta", vm.totalTarjeta);
        model.addAttribute("totalTransferencia", vm.totalTransferencia);

        model.addAttribute("totalFarmacia", vm.totalFarmacia);
        model.addAttribute("totalFarmaciaGlobal", vm.totalFarmaciaGlobal);
        model.addAttribute("totalFarmaciaPublico", vm.totalFarmaciaPublico);
        model.addAttribute("totalHospInsumos", vm.totalHospInsumos);
        model.addAttribute("totalLaboratorios", vm.totalLaboratorios);
        model.addAttribute("totalHonorarios", vm.totalHonorarios);
        model.addAttribute("totalGeneral", vm.totalGeneral);

        model.addAttribute("subtotalEmergencia", vm.subtotalEmergencia);
        model.addAttribute("subtotalCirugiaMenor", vm.subtotalCirugiaMenor);
        model.addAttribute("subtotalGastosMedicos", vm.subtotalGastosMedicos);
        model.addAttribute("esAdmin", usuarioActualEsAdmin());
    }

    private HistorialVM buildViewModel(String vista, String periodo, String desdeStr, String hastaStr, Long habitacionId, String modulo) {
        String vistaNorm = normalizeVista(vista);
        String periodoNorm = normalizePeriodo(periodo);
        String moduloNorm = normalizeModulo(modulo);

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
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        LocalDateTime desdeDT = desde.atStartOfDay();
        LocalDateTime hastaDT = hasta.plusDays(1).atStartOfDay().minusNanos(1);

        List<GmMovimientoCuenta> movsRango = movimientoRepo.listarPorRango(desdeDT, hastaDT, null);
        List<GmMovimientoCuenta> movsRangoFiltrados = filtrarMovimientosPorModulo(movsRango, moduloNorm);
        List<HabitacionOpt> opts = buildHabitacionOptionsUnion(movsRangoFiltrados);

        List<HabitacionOpt> habitacionesEmergencia = new ArrayList<>();
        List<HabitacionOpt> habitacionesCirugiaMenor = new ArrayList<>();
        List<HabitacionOpt> habitacionesGastosMedicos = new ArrayList<>();
        splitHabitacionOptions(opts, habitacionesEmergencia, habitacionesCirugiaMenor, habitacionesGastosMedicos);

        Long filtroHabitacion = ("habitaciones".equals(vistaNorm) && habitacionId != null) ? habitacionId : null;
        List<GmMovimientoCuenta> movs = movimientoRepo.listarPorRango(desdeDT, hastaDT, filtroHabitacion);
        movs = filtrarMovimientosPorModulo(movs, moduloNorm);

        BigDecimal totalFarmacia = BigDecimal.ZERO;
        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        BigDecimal totalHospInsumos = BigDecimal.ZERO;
        BigDecimal totalLaboratorios = BigDecimal.ZERO;
        BigDecimal totalHonorarios = BigDecimal.ZERO;
        BigDecimal totalGeneral = BigDecimal.ZERO;

        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalTarjeta = BigDecimal.ZERO;
        BigDecimal totalTransferencia = BigDecimal.ZERO;

        List<Fila> filas;
        List<Fila> filasEmergencia = Collections.emptyList();
        List<Fila> filasCirugiaMenor = Collections.emptyList();
        List<Fila> filasGastosMedicos = Collections.emptyList();
        List<FilaCobro> filasCobro = Collections.emptyList();

        BigDecimal subtotalEmergencia = BigDecimal.ZERO;
        BigDecimal subtotalCirugiaMenor = BigDecimal.ZERO;
        BigDecimal subtotalGastosMedicos = BigDecimal.ZERO;

        if ("general".equals(vistaNorm)) {
            LinkedHashMap<Long, Fila> byId = new LinkedHashMap<>();

            for (HabitacionOpt o : safeList(opts)) {
                if (o == null || o.id == null) {
                    continue;
                }

                Fila fila = new Fila();
                fila.habitacionId = o.id;
                fila.habitacionNombre = fallbackHabitacionNombre(o.id, o.nombre);
                byId.putIfAbsent(o.id, fila);
            }

            List<GmResumenHistorico> historicosGeneral = safeList(
                    resumenHistoricoRepository.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(
                            desdeDT, hastaDT
                    )
            );

            for (GmResumenHistorico h : historicosGeneral) {
                if (h == null || h.getHabitacionId() == null) {
                    continue;
                }

                if (!matchesResumenModulo(h, moduloNorm)) {
                    continue;
                }

                FarmaciaTotales farmaciaTotales = calcularTotalesFarmaciaHistorico(
                        h.getFarmaciaDetalleJson(),
                        zeroIfNull(h.getTotalFarmacia())
                );
                BigDecimal montoFarmacia = farmaciaTotales.total();
                BigDecimal montoFarmaciaGlobal = farmaciaTotales.totalGlobal();
                BigDecimal montoFarmaciaPublico = farmaciaTotales.totalPublico();
                BigDecimal montoHospInsumos = zeroIfNull(h.getTotalInsumos());
                BigDecimal montoLaboratorios = zeroIfNull(h.getTotalLaboratorios());
                BigDecimal montoHonorarios = zeroIfNull(h.getTotalHonorarios());
                BigDecimal montoGeneral = zeroIfNull(h.getTotalGeneral());

                totalFarmacia = totalFarmacia.add(montoFarmacia);
                totalFarmaciaGlobal = totalFarmaciaGlobal.add(montoFarmaciaGlobal);
                totalFarmaciaPublico = totalFarmaciaPublico.add(montoFarmaciaPublico);
                totalHospInsumos = totalHospInsumos.add(montoHospInsumos);
                totalLaboratorios = totalLaboratorios.add(montoLaboratorios);
                totalHonorarios = totalHonorarios.add(montoHonorarios);
                totalGeneral = totalGeneral.add(montoGeneral);

                Fila f = byId.computeIfAbsent(h.getHabitacionId(), id -> {
                    Fila nueva = new Fila();
                    nueva.habitacionId = id;
                    nueva.habitacionNombre = fallbackHabitacionNombre(id, normalizeHabitacionDisplayName(h.getHabitacionNombre(), id));
                    return nueva;
                });

                if (isBlank(f.habitacionNombre)) {
                    f.habitacionNombre = fallbackHabitacionNombre(
                            h.getHabitacionId(),
                            normalizeHabitacionDisplayName(h.getHabitacionNombre(), h.getHabitacionId())
                    );
                }

                f.totalFarmacia = f.totalFarmacia.add(montoFarmacia);
                f.totalFarmaciaGlobal = f.totalFarmaciaGlobal.add(montoFarmaciaGlobal);
                f.totalFarmaciaPublico = f.totalFarmaciaPublico.add(montoFarmaciaPublico);
                f.totalHospInsumos = f.totalHospInsumos.add(montoHospInsumos);
                f.totalLaboratorios = f.totalLaboratorios.add(montoLaboratorios);
                f.totalHonorarios = f.totalHonorarios.add(montoHonorarios);
                f.totalGeneral = f.totalGeneral.add(montoGeneral);
            }

            List<Fila> em = new ArrayList<>();
            List<Fila> cm = new ArrayList<>();
            List<Fila> gm = new ArrayList<>();

            for (Fila f : byId.values()) {
                if (f == null) {
                    continue;
                }

                f.habitacionNombre = fallbackHabitacionNombre(f.habitacionId, f.habitacionNombre);

                if (isCirugiaMenorId(f.habitacionId)) {
                    cm.add(f);
                    subtotalCirugiaMenor = subtotalCirugiaMenor.add(zeroIfNull(f.totalGeneral));
                } else if (isEmergenciaId(f.habitacionId)) {
                    em.add(f);
                    subtotalEmergencia = subtotalEmergencia.add(zeroIfNull(f.totalGeneral));
                } else {
                    gm.add(f);
                    subtotalGastosMedicos = subtotalGastosMedicos.add(zeroIfNull(f.totalGeneral));
                }
            }

            em.sort(this::compareFilasPorHabitacion);
            cm.sort(this::compareFilasPorHabitacion);
            gm.sort(this::compareFilasPorHabitacion);

            filas = new ArrayList<>();
            filas.addAll(em);
            filas.addAll(cm);
            filas.addAll(gm);

            filasEmergencia = em;
            filasCirugiaMenor = cm;
            filasGastosMedicos = gm;

        } else {
            List<GmResumenHistorico> historicos;
            List<CobroCuentaHospitalaria> cobrosHabitacion;
            if (filtroHabitacion == null) {
                historicos = safeList(resumenHistoricoRepository.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(desdeDT, hastaDT));
                cobrosHabitacion = safeList(cobroCuentaHospitalariaRepository.findWithPagosDetalleByFechaHoraBetweenOrderByFechaHoraDesc(desdeDT, hastaDT));
            } else {
                List<Long> habitacionesFiltro = resolveHabitacionIdsConFallback(filtroHabitacion);
                historicos = new ArrayList<>();
                cobrosHabitacion = new ArrayList<>();
                for (Long habId : habitacionesFiltro) {
                    historicos.addAll(safeList(resumenHistoricoRepository.findByHabitacionIdOrderByFechaFinalizacionDesc(habId)));
                    cobrosHabitacion.addAll(safeList(cobroCuentaHospitalariaRepository.findWithPagosDetalleByHabitacionIdOrderByFechaHoraDesc(habId)));
                }
            }

            Map<String, CobroCuentaHospitalaria> cobroPorResumenUuid = new HashMap<>();
            List<FilaCobro> cobrosDetalle = new ArrayList<>();

            for (CobroCuentaHospitalaria cobro : cobrosHabitacion) {
                try {
                if (cobro == null || cobro.getFechaHora() == null) {
                    continue;
                }

                LocalDate fechaCobro = cobro.getFechaHora().toLocalDate();
                if (fechaCobro.isBefore(desde) || fechaCobro.isAfter(hasta)) {
                    continue;
                }

                if (!matchesCobroModulo(cobro, moduloNorm)) {
                    continue;
                }

                if (!isBlank(cobro.getResumenUuid())) {
                    cobroPorResumenUuid.putIfAbsent(cobro.getResumenUuid(), cobro);
                }

                FilaCobro filaCobro = new FilaCobro();
                filaCobro.id = cobro.getId();
                filaCobro.resumenUuid = safe(cobro.getResumenUuid());
                filaCobro.fechaHora = cobro.getFechaHora();
                filaCobro.habitacionId = cobro.getHabitacionId();
                filaCobro.habitacionNombre = fallbackHabitacionNombre(
                        cobro.getHabitacionId(),
                        normalizeHabitacionDisplayName(cobro.getHabitacionNombre(), cobro.getHabitacionId())
                );
                filaCobro.pacienteNombre = safe(cobro.getPacienteNombre());
                filaCobro.pacienteEdad = cobro.getPacienteEdad();
                filaCobro.diagnostico = safe(cobro.getDiagnostico());
                filaCobro.total = zeroIfNull(cobro.getTotal());
                filaCobro.metodoPago = cobro.getMetodoPago();
                filaCobro.metodoPagoLabel = formatMetodoPagoLabel(cobro);
                filaCobro.metodoPagoDetalleLabel = formatMetodoPagoDetalleLabel(cobro);
                filaCobro.accionLabel = formatAccionCobroLabel(cobro);
                filaCobro.numeroTransaccion = safe(cobro.getNumeroTransaccion());
                filaCobro.cuentaBanco = safe(cobro.getCuentaBanco());
                filaCobro.cuentaTipo = safe(cobro.getCuentaTipo());
                filaCobro.cuentaNombre = safe(cobro.getCuentaNombre());
                filaCobro.cuentaNumero = safe(cobro.getCuentaNumero());
                filaCobro.tieneVoucher = hasVoucher(cobro);

                filaCobro.pdfUrl = buildFilaPdfUrl(
                        periodoNorm,
                        desde,
                        hasta,
                        cobro.getHabitacionId(),
                        moduloNorm,
                        safe(cobro.getPacienteNombre()),
                        cobro.getPacienteEdad(),
                        safe(cobro.getDiagnostico()),
                        safe(cobro.getResumenUuid())
                );

                cobrosDetalle.add(filaCobro);

                BigDecimal[] totalesPorMetodo = acumularTotalesPorMetodo(cobro, filaCobro.total);
                totalEfectivo = totalEfectivo.add(totalesPorMetodo[0]);
                totalTarjeta = totalTarjeta.add(totalesPorMetodo[1]);
                totalTransferencia = totalTransferencia.add(totalesPorMetodo[2]);
                } catch (Exception ignored) {
                }
            }

            List<Fila> detalle = new ArrayList<>();

            for (GmResumenHistorico h : historicos) {
                try {
                if (h == null || h.getFechaFinalizacion() == null) {
                    continue;
                }

                LocalDate fecha = h.getFechaFinalizacion().toLocalDate();
                if (fecha.isBefore(desde) || fecha.isAfter(hasta)) {
                    continue;
                }

                Fila r = new Fila();
                r.resumenUuid = safe(h.getResumenUuid());
                r.fechaFinalizacion = h.getFechaFinalizacion();
                r.habitacionId = h.getHabitacionId();
                r.habitacionNombre = fallbackHabitacionNombre(
                        h.getHabitacionId(),
                        normalizeHabitacionDisplayName(h.getHabitacionNombre(), h.getHabitacionId())
                );
                r.pacienteNombre = safe(h.getPacienteNombre());
                r.pacienteEdad = h.getPacienteEdad();
                r.diagnostico = safe(h.getDiagnostico());

                FarmaciaTotales farmaciaTotales = calcularTotalesFarmaciaHistorico(
                        h.getFarmaciaDetalleJson(),
                        zeroIfNull(h.getTotalFarmacia())
                );
                r.totalFarmacia = farmaciaTotales.total();
                r.totalFarmaciaGlobal = farmaciaTotales.totalGlobal();
                r.totalFarmaciaPublico = farmaciaTotales.totalPublico();
                r.totalHospInsumos = zeroIfNull(h.getTotalInsumos());
                r.totalLaboratorios = zeroIfNull(h.getTotalLaboratorios());
                r.totalHonorarios = zeroIfNull(h.getTotalHonorarios());
                r.totalGeneral = zeroIfNull(h.getTotalGeneral());

                r.pdfUrl = buildFilaPdfUrl(
                        periodoNorm,
                        desde,
                        hasta,
                        h.getHabitacionId(),
                        moduloNorm,
                        safe(h.getPacienteNombre()),
                        h.getPacienteEdad(),
                        safe(h.getDiagnostico()),
                        safe(h.getResumenUuid())
                );

                CobroCuentaHospitalaria cobro = isBlank(r.resumenUuid) ? null : cobroPorResumenUuid.get(r.resumenUuid);
                applyCobroToFila(r, cobro);
                r.permiteRestaurar = true;
                r.editadoPor = isBlank(r.resumenUuid) ? null : correccionCuentaCerradaService.ultimaEtiqueta(
                        com.medident.medident.model.CorreccionCuentaCerrada.TipoCuenta.HOSPITALARIA,
                        r.resumenUuid
                );

                totalFarmacia = totalFarmacia.add(r.totalFarmacia);
                totalFarmaciaGlobal = totalFarmaciaGlobal.add(r.totalFarmaciaGlobal);
                totalFarmaciaPublico = totalFarmaciaPublico.add(r.totalFarmaciaPublico);
                totalHospInsumos = totalHospInsumos.add(r.totalHospInsumos);
                totalLaboratorios = totalLaboratorios.add(r.totalLaboratorios);
                totalHonorarios = totalHonorarios.add(r.totalHonorarios);
                totalGeneral = totalGeneral.add(r.totalGeneral);

                detalle.add(r);
                } catch (Exception ignored) {
                }
            }

            detalle.sort((a, b) -> {
                String ha = sortKeyText(a == null ? null : a.habitacionNombre);
                String hb = sortKeyText(b == null ? null : b.habitacionNombre);
                int roomCmp = ha.compareToIgnoreCase(hb);
                if (roomCmp != 0) {
                    return roomCmp;
                }

                LocalDateTime fa = a == null ? null : a.fechaFinalizacion;
                LocalDateTime fb = b == null ? null : b.fechaFinalizacion;

                if (fa == null && fb == null) return 0;
                if (fa == null) return 1;
                if (fb == null) return -1;
                return fb.compareTo(fa);
            });

            cobrosDetalle.sort((a, b) -> {
                String ha = sortKeyText(a == null ? null : a.habitacionNombre);
                String hb = sortKeyText(b == null ? null : b.habitacionNombre);
                int roomCmp = ha.compareToIgnoreCase(hb);
                if (roomCmp != 0) {
                    return roomCmp;
                }

                LocalDateTime fa = a == null ? null : a.fechaHora;
                LocalDateTime fb = b == null ? null : b.fechaHora;

                if (fa == null && fb == null) return 0;
                if (fa == null) return 1;
                if (fb == null) return -1;
                return fb.compareTo(fa);
            });

            if (detalle.isEmpty()) {
                List<Fila> respaldo = buildFilasDetallePeriodo(desdeDT, hastaDT, periodoNorm, desde, hasta, moduloNorm);
                if (filtroHabitacion != null) {
                    List<Fila> filtradas = new ArrayList<>();
                    for (Fila fila : respaldo) {
                        if (fila != null && Objects.equals(filtroHabitacion, fila.habitacionId)) {
                            filtradas.add(fila);
                        }
                    }
                    detalle = filtradas;
                } else {
                    detalle = respaldo;
                }

                for (Fila fila : detalle) {
                    if (fila == null) {
                        continue;
                    }
                    totalFarmacia = totalFarmacia.add(zeroIfNull(fila.totalFarmacia));
                    totalFarmaciaGlobal = totalFarmaciaGlobal.add(zeroIfNull(fila.totalFarmaciaGlobal));
                    totalFarmaciaPublico = totalFarmaciaPublico.add(zeroIfNull(fila.totalFarmaciaPublico));
                    totalHospInsumos = totalHospInsumos.add(zeroIfNull(fila.totalHospInsumos));
                    totalLaboratorios = totalLaboratorios.add(zeroIfNull(fila.totalLaboratorios));
                    totalHonorarios = totalHonorarios.add(zeroIfNull(fila.totalHonorarios));
                    totalGeneral = totalGeneral.add(zeroIfNull(fila.totalGeneral));
                }
            }

            filas = detalle;
            filasCobro = cobrosDetalle;
        }

        HistorialVM vm = new HistorialVM();
        vm.vista = vistaNorm;
        vm.periodo = periodoNorm;
        vm.desde = desde;
        vm.hasta = hasta;

        vm.habitacionId = filtroHabitacion;
        vm.habitacionLabel = filtroHabitacion == null ? "Todas las habitaciones" : buildHabitacionLabel(filtroHabitacion, opts);
        vm.habitacionesDisponibles = opts;
        vm.habitacionesEmergencia = habitacionesEmergencia;
        vm.habitacionesCirugiaMenor = habitacionesCirugiaMenor;
        vm.habitacionesGastosMedicos = habitacionesGastosMedicos;

        vm.filas = filas;
        vm.filasEmergencia = filasEmergencia;
        vm.filasCirugiaMenor = filasCirugiaMenor;
        vm.filasGastosMedicos = filasGastosMedicos;
        vm.filasCobro = filasCobro;

        vm.totalFarmacia = totalFarmacia;
        vm.totalFarmaciaGlobal = totalFarmaciaGlobal;
        vm.totalFarmaciaPublico = totalFarmaciaPublico;
        vm.totalHospInsumos = totalHospInsumos;
        vm.totalLaboratorios = totalLaboratorios;
        vm.totalHonorarios = totalHonorarios;
        vm.totalGeneral = totalGeneral;

        vm.totalEfectivo = totalEfectivo;
        vm.totalTarjeta = totalTarjeta;
        vm.totalTransferencia = totalTransferencia;

        vm.subtotalEmergencia = subtotalEmergencia;
        vm.subtotalCirugiaMenor = subtotalCirugiaMenor;
        vm.subtotalGastosMedicos = subtotalGastosMedicos;

        return vm;
    }

    private List<GmMovimientoCuenta> filtrarMovimientosPorModulo(List<GmMovimientoCuenta> source, String modulo) {
        String moduloNorm = normalizeModulo(modulo);
        List<GmMovimientoCuenta> base = safeList(source);

        if ("todos".equals(moduloNorm)) {
            return base;
        }

        List<GmMovimientoCuenta> out = new ArrayList<>();
        for (GmMovimientoCuenta mov : base) {
            if (mov == null) {
                continue;
            }

            Long habitacionId = mov.getHabitacionId();
            if (habitacionId == null) {
                continue;
            }

            boolean esCirugiaMenor = perteneceACirugiaMenor(mov);
            boolean esEmergencia = perteneceAEmergencia(mov);

            if ("cirugia-menor".equals(moduloNorm) && esCirugiaMenor) {
                out.add(mov);
            } else if ("emergencia".equals(moduloNorm) && esEmergencia) {
                out.add(mov);
            } else if ("gastos-medicos".equals(moduloNorm) && !esEmergencia && !esCirugiaMenor) {
                out.add(mov);
            }
        }
        return out;
    }

    private List<HabitacionOpt> buildHabitacionOptionsUnion(List<GmMovimientoCuenta> movsRango) {
        LinkedHashMap<Long, String> map = new LinkedHashMap<>();

        for (EmHabitacion h : safeList(emHabitacionService.listar())) {
            if (h == null || h.getId() == null) {
                continue;
            }

            Long movId = emHabitacionService.toMovimientoHabitacionId(h.getId());
            if (movId == null) {
                continue;
            }

            map.putIfAbsent(movId, fallbackHabitacionNombre(movId, h.getNombre()));
        }

        for (CmHabitacion h : safeList(cmHabitacionService.listar())) {
            if (h == null || h.getId() == null) continue;
            Long movId = cmHabitacionService.toMovimientoHabitacionId(h.getId());
            if (movId != null) {
                map.putIfAbsent(movId, fallbackHabitacionNombre(movId, h.getNombre()));
            }
        }

        for (GmHabitacion h : safeList(gmHabitacionService.listar())) {
            if (h == null || h.getId() == null) {
                continue;
            }
            map.putIfAbsent(h.getId(), fallbackHabitacionNombre(h.getId(), h.getNombre()));
        }

        for (GmMovimientoCuenta m : safeList(movsRango)) {
            if (m == null || m.getHabitacionId() == null) {
                continue;
            }

            Long id = m.getHabitacionId();
            String nombre = fallbackHabitacionNombre(id, normalizeHabitacionDisplayName(m.getHabitacionNombre(), id));
            map.putIfAbsent(id, nombre);
        }

        List<HabitacionOpt> out = new ArrayList<>();
        for (Map.Entry<Long, String> entry : map.entrySet()) {
            out.add(new HabitacionOpt(entry.getKey(), fallbackHabitacionNombre(entry.getKey(), entry.getValue())));
        }

        out.sort((a, b) -> {
            int aGrupo = grupoModulo(a == null ? null : a.id);
            int bGrupo = grupoModulo(b == null ? null : b.id);
            if (aGrupo != bGrupo) {
                return Integer.compare(aGrupo, bGrupo);
            }

            return compareHabitacionesNaturales(
                    a == null ? null : a.id,
                    a == null ? null : a.nombre,
                    b == null ? null : b.id,
                    b == null ? null : b.nombre
            );
        });

        return out;
    }

    private void splitHabitacionOptions(List<HabitacionOpt> source,
                                        List<HabitacionOpt> emergencias,
                                        List<HabitacionOpt> cirugiasMenores,
                                        List<HabitacionOpt> gastosMedicos) {
        for (HabitacionOpt opt : safeList(source)) {
            if (opt == null) {
                continue;
            }
            if (isCirugiaMenorId(opt.id)) {
                cirugiasMenores.add(opt);
            } else if (isEmergenciaId(opt.id)) {
                emergencias.add(opt);
            } else {
                gastosMedicos.add(opt);
            }
        }
    }



    private void acumularMonto(Fila fila, TipoMovimientoCuenta tipoMov, BigDecimal monto) {
        acumularMonto(fila, tipoMov, monto, null);
    }

    private void acumularMonto(Fila fila, TipoMovimientoCuenta tipoMov, BigDecimal monto, GmMovimientoCuenta mov) {
        if (fila == null || tipoMov == null || monto == null) {
            return;
        }

        if (tipoMov == TipoMovimientoCuenta.FARMACIA) {
            fila.totalFarmacia = fila.totalFarmacia.add(monto);
            if (movimientoFarmaciaEsPublico(mov)) {
                fila.totalFarmaciaPublico = fila.totalFarmaciaPublico.add(monto);
            } else {
                fila.totalFarmaciaGlobal = fila.totalFarmaciaGlobal.add(monto);
            }
        }
        if (tipoMov == TipoMovimientoCuenta.HONORARIO) {
            fila.totalHonorarios = fila.totalHonorarios.add(monto);
        }
        if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
            fila.totalHospInsumos = fila.totalHospInsumos.add(monto);
        }
        if (tipoMov == TipoMovimientoCuenta.LABORATORIO) {
            fila.totalLaboratorios = fila.totalLaboratorios.add(monto);
        }

        fila.totalGeneral = fila.totalGeneral.add(monto);
    }

    private String normalizeNameKey(String s) {
        return sortKeyText(s);
    }

    private String buildHabitacionLabel(Long habitacionId, List<HabitacionOpt> opts) {
        if (habitacionId == null) {
            return null;
        }
        if (opts != null) {
            for (HabitacionOpt o : opts) {
                if (o != null && Objects.equals(o.id, habitacionId)) {
                    return fallbackHabitacionNombre(o.id, o.nombre);
                }
            }
        }
        return fallbackHabitacionNombre(habitacionId, null);
    }

    private String normalizeModulo(String modulo) {
        String x = (modulo == null) ? "todos" : modulo.trim().toLowerCase(Locale.ROOT);
        if ("cirugia-menor".equals(x) || "cirugia_menor".equals(x)) return "cirugia-menor";
        if ("emergencia".equals(x)) return "emergencia";
        if ("gastos-medicos".equals(x) || "gastos_medicos".equals(x) || "gm".equals(x)) return "gastos-medicos";
        return "todos";
    }

    private String normalizeVista(String v) {
        String x = (v == null) ? "general" : v.trim().toLowerCase();
        return x.equals("habitaciones") ? "habitaciones" : "general";
    }

    private String normalizePeriodo(String p) {
        String x = (p == null) ? "dia" : p.trim().toLowerCase();
        return x.equals("rango") ? "rango" : "dia";
    }

    private LocalDate parseDateOrDefault(String value, LocalDate def) {
        try {
            if (value == null || value.trim().isEmpty()) {
                return def;
            }
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private String buildFilaPdfUrl(
            String periodoNorm,
            LocalDate desde,
            LocalDate hasta,
            Long habitacionId,
            String modulo,
            String pacienteNombre,
            Integer pacienteEdad,
            String diagnostico,
            String resumenUuid
    ) {
        if (habitacionId == null) {
            return null;
        }

        String moduloNorm = normalizeModulo(modulo);

        String basePath;
        if ("cirugia-menor".equals(moduloNorm) || isCirugiaMenorId(habitacionId)) {
            basePath = "/gastos-medicos/historial/cirugia-menor/resumen/pdf";
        } else if ("emergencia".equals(moduloNorm) || isEmergenciaId(habitacionId)) {
            basePath = "/gastos-medicos/historial/emergencia/resumen/pdf";
        } else {
            basePath = "/gastos-medicos/historial/resumen/pdf";
        }

        StringBuilder sb = new StringBuilder(basePath);
        sb.append("?habitacionId=").append(habitacionId);
        sb.append("&periodo=").append(periodoNorm == null ? "dia" : periodoNorm);

        if (desde != null) {
            sb.append("&desde=").append(desde);
        }
        if (hasta != null) {
            sb.append("&hasta=").append(hasta);
        }
        if (!isBlank(resumenUuid)) {
            sb.append("&resumenUuid=").append(urlEncode(resumenUuid));
        }
        if (!isBlank(pacienteNombre)) {
            sb.append("&pacienteNombre=").append(urlEncode(pacienteNombre));
        }
        if (pacienteEdad != null) {
            sb.append("&pacienteEdad=").append(pacienteEdad);
        }
        if (!isBlank(diagnostico)) {
            sb.append("&diagnostico=").append(urlEncode(diagnostico));
        }

        return sb.toString();
    }

    private List<Fila> buildFilasDetallePeriodo(LocalDateTime desdeDT, LocalDateTime hastaDT, String periodoNorm, LocalDate desde, LocalDate hasta, String modulo) {
        List<GmMovimientoCuenta> movs = movimientoRepo.listarPorRango(desdeDT, hastaDT, null);
        movs = filtrarMovimientosPorModulo(movs, normalizeModulo(modulo));
        Map<String, Fila> rows = new LinkedHashMap<>();

        for (GmMovimientoCuenta m : safeList(movs)) {
            if (m == null || m.getMonto() == null || m.getTipo() == null || m.getHabitacionId() == null) {
                continue;
            }

            String key = m.getHabitacionId()
                    + "|" + safe(m.getPacienteNombre())
                    + "|" + safe(m.getDiagnostico())
                    + "|" + (m.getPacienteEdad() == null ? "" : m.getPacienteEdad());

            Fila r = rows.get(key);
            if (r == null) {
                r = new Fila();
                r.habitacionId = m.getHabitacionId();
                r.habitacionNombre = fallbackHabitacionNombre(
                        m.getHabitacionId(),
                        normalizeHabitacionDisplayName(m.getHabitacionNombre(), m.getHabitacionId())
                );
                r.pdfUrl = buildFilaPdfUrl(
                        periodoNorm,
                        desde,
                        hasta,
                        m.getHabitacionId(),
                        modulo,
                        safe(m.getPacienteNombre()),
                        m.getPacienteEdad(),
                        safe(m.getDiagnostico()),
                        null
                );
                r.pacienteNombre = safe(m.getPacienteNombre());
                r.pacienteEdad = m.getPacienteEdad();
                r.diagnostico = safe(m.getDiagnostico());
                rows.put(key, r);
            }

            acumularMonto(r, m.getTipo(), m.getMonto(), m);
        }

        List<Fila> out = new ArrayList<>(rows.values());
        out.sort((a, b) -> {
            int aGrupo = grupoModulo(a == null ? null : a.habitacionId);
            int bGrupo = grupoModulo(b == null ? null : b.habitacionId);
            if (aGrupo != bGrupo) {
                return Integer.compare(aGrupo, bGrupo);
            }

            int byRoom = String.CASE_INSENSITIVE_ORDER.compare(sortKeyFila(a), sortKeyFila(b));
            if (byRoom != 0) {
                return byRoom;
            }

            return String.CASE_INSENSITIVE_ORDER.compare(
                    safe(a == null ? null : a.pacienteNombre),
                    safe(b == null ? null : b.pacienteNombre)
            );
        });

        return out;
    }

    private FarmaciaTotales calcularTotalesFarmaciaHistorico(String farmaciaDetalleJson, BigDecimal totalFallback) {
        BigDecimal totalGlobal = BigDecimal.ZERO;
        BigDecimal totalPublico = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (Map<String, Object> row : readJsonList(farmaciaDetalleJson)) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            BigDecimal subtotal = firstBigDecimal(row, "subtotal", "total", "importe", "monto");
            String origen = firstText(row, "origen", "source", "tipoOrigen");
            total = total.add(subtotal);

            if ("EXTERNA".equalsIgnoreCase(safe(origen))) {
                totalPublico = totalPublico.add(subtotal);
            } else {
                totalGlobal = totalGlobal.add(subtotal);
            }
        }

        if (total.compareTo(BigDecimal.ZERO) == 0 && zeroIfNull(totalFallback).compareTo(BigDecimal.ZERO) > 0) {
            total = zeroIfNull(totalFallback);
            totalGlobal = total;
            totalPublico = BigDecimal.ZERO;
        }

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            total = totalGlobal.add(totalPublico);
        }

        return new FarmaciaTotales(totalGlobal, totalPublico, total);
    }

    private boolean movimientoFarmaciaEsPublico(GmMovimientoCuenta mov) {
        if (mov == null || mov.getTipo() != TipoMovimientoCuenta.FARMACIA) {
            return false;
        }
        return safe(mov.getDescripcion()).toUpperCase(Locale.ROOT).contains("[ORIGEN=EXTERNA]");
    }

    private boolean matchesCobroModulo(CobroCuentaHospitalaria cobro, String moduloNorm) {
        if (cobro == null) {
            return false;
        }

        if ("todos".equals(moduloNorm)) {
            return true;
        }

        if (cobro.getModulo() == null) {
            return false;
        }

        return switch (cobro.getModulo()) {
            case EMERGENCIA -> "emergencia".equals(moduloNorm);
            case CIRUGIA_MENOR -> "cirugia-menor".equals(moduloNorm);
            case GASTOS_MEDICOS -> "gastos-medicos".equals(moduloNorm);
        };
    }

    private boolean matchesResumenModulo(GmResumenHistorico resumen, String moduloNorm) {
        if (resumen == null) {
            return false;
        }

        if ("todos".equals(moduloNorm)) {
            return true;
        }

        Long habitacionId = resumen.getHabitacionId();
        String nombre = cleanDisplayName(resumen.getHabitacionNombre());
        boolean esCirugiaMenor = isCirugiaMenorId(habitacionId)
                || (!isBlank(nombre) && startsWithCirugiaMenor(nombre));
        boolean esEmergencia = isEmergenciaId(habitacionId)
                || (!isBlank(nombre) && startsWithEmergencia(nombre));

        if ("cirugia-menor".equals(moduloNorm)) {
            return esCirugiaMenor;
        }
        if ("emergencia".equals(moduloNorm)) {
            return esEmergencia;
        }
        if ("gastos-medicos".equals(moduloNorm)) {
            return !esEmergencia && !esCirugiaMenor;
        }
        return true;
    }

    private void applyCobroToFila(Fila fila, CobroCuentaHospitalaria cobro) {
        if (fila == null || cobro == null) {
            return;
        }

        if (isBlank(fila.resumenUuid) && !isBlank(cobro.getResumenUuid())) {
            fila.resumenUuid = safe(cobro.getResumenUuid());
        }
        fila.fechaCobro = cobro.getFechaHora();
        fila.metodoPagoLabel = formatMetodoPagoLabel(cobro);
        fila.metodoPagoDetalleLabel = formatMetodoPagoDetalleLabel(cobro);
        fila.accionCobroLabel = formatAccionCobroLabel(cobro);
        fila.numeroTransaccion = safe(cobro.getNumeroTransaccion());
        fila.cuentaBanco = safe(cobro.getCuentaBanco());
        fila.cuentaTipo = safe(cobro.getCuentaTipo());
        fila.cuentaNombre = safe(cobro.getCuentaNombre());
        fila.cuentaNumero = safe(cobro.getCuentaNumero());
        fila.tieneVoucher = hasVoucher(cobro);
        fila.totalCobrado = zeroIfNull(cobro.getTotal());
    }

    private String formatMetodoPagoLabel(CobroCuentaHospitalaria cobro) {
        if (cobro == null || cobro.getMetodoPago() == null) {
            return "-";
        }
        return switch (cobro.getMetodoPago()) {
            case EFECTIVO -> "Efectivo";
            case TARJETA -> "Tarjeta";
            case TRANSFERENCIA -> "Transferencia";
            case MIXTO -> "Mixto";
        };
    }

    private String formatMetodoPagoDetalleLabel(CobroCuentaHospitalaria cobro) {
        if (cobro == null || cobro.getPagosDetalle() == null || cobro.getPagosDetalle().isEmpty()) {
            return "";
        }

        List<String> partes = new ArrayList<>();
        for (CobroCuentaHospitalariaPagoDetalle pd : cobro.getPagosDetalle()) {
            if (pd == null || pd.getMetodoPago() == null) continue;
            String monto = formatMoney(zeroIfNull(pd.getMonto()));
            partes.add(new StringBuilder(pd.getMetodoPago().toString()).append(": ").append(monto).toString());
        }
        return String.join(" | ", partes);
    }

    private BigDecimal[] acumularTotalesPorMetodo(CobroCuentaHospitalaria cobro, BigDecimal totalCobro) {
        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal tarjeta = BigDecimal.ZERO;
        BigDecimal transferencia = BigDecimal.ZERO;

        if (cobro != null && cobro.getPagosDetalle() != null && !cobro.getPagosDetalle().isEmpty()) {
            for (CobroCuentaHospitalariaPagoDetalle pd : cobro.getPagosDetalle()) {
                if (pd == null || pd.getMetodoPago() == null) continue;
                BigDecimal monto = zeroIfNull(pd.getMonto());
                switch (pd.getMetodoPago()) {
                    case EFECTIVO -> efectivo = efectivo.add(monto);
                    case TARJETA -> tarjeta = tarjeta.add(monto);
                    case TRANSFERENCIA -> transferencia = transferencia.add(monto);
                    case MIXTO -> {
                    }
                }
            }
            return new BigDecimal[]{efectivo, tarjeta, transferencia};
        }

        if (cobro != null && cobro.getMetodoPago() != null) {
            BigDecimal total = zeroIfNull(totalCobro);
            switch (cobro.getMetodoPago()) {
                case EFECTIVO -> efectivo = efectivo.add(total);
                case TARJETA -> tarjeta = tarjeta.add(total);
                case TRANSFERENCIA -> transferencia = transferencia.add(total);
                case MIXTO -> {
                }
            }
        }

        return new BigDecimal[]{efectivo, tarjeta, transferencia};
    }

    private String formatAccionCobroLabel(CobroCuentaHospitalaria cobro) {
        if (cobro == null || cobro.getAccion() == null) {
            return "-";
        }

        return switch (cobro.getAccion()) {
            case FINALIZAR -> "Finalizar";
            case CREDITO -> "Crédito";
        };
    }

    private boolean hasVoucher(CobroCuentaHospitalaria cobro) {
        return cobro != null
                && cobro.getVoucherImagen() != null
                && cobro.getVoucherImagen().length > 0;
    }

    private GmResumenHistorico resolveResumenHistorico(
            String resumenUuid,
            Long habitacionId,
            String pacienteNombre,
            Integer pacienteEdad,
            String diagnostico,
            LocalDate desde,
            LocalDate hasta
    ) {
        if (!isBlank(resumenUuid)) {
            Optional<GmResumenHistorico> exacto = resumenHistoricoRepository.findByResumenUuid(resumenUuid);
            if (exacto.isPresent()) {
                return exacto.get();
            }
        }

        if (habitacionId == null) {
            return null;
        }

        List<Long> idsABuscar = new ArrayList<>();
        idsABuscar.add(habitacionId);

        if (isEmergenciaId(habitacionId)) {
            Long habitacionRealEmergencia = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
            if (habitacionRealEmergencia != null && !idsABuscar.contains(habitacionRealEmergencia)) {
                idsABuscar.add(habitacionRealEmergencia);
            }
        }

        List<GmResumenHistorico> candidatos = new ArrayList<>();
        for (Long idBusqueda : idsABuscar) {
            List<GmResumenHistorico> encontrados =
                    resumenHistoricoRepository.findByHabitacionIdOrderByFechaFinalizacionDesc(idBusqueda);
            if (encontrados != null && !encontrados.isEmpty()) {
                candidatos.addAll(encontrados);
            }
        }

        if (candidatos.isEmpty()) {
            return null;
        }

        String pacienteNorm = normalizeText(pacienteNombre);
        String diagnosticoNorm = normalizeText(diagnostico);

        LocalDate desdeReal = desde == null ? LocalDate.MIN : desde;
        LocalDate hastaReal = hasta == null ? LocalDate.MAX : hasta;

        for (GmResumenHistorico item : candidatos) {
            if (item == null || item.getFechaFinalizacion() == null) {
                continue;
            }

            LocalDate fecha = item.getFechaFinalizacion().toLocalDate();
            if (fecha.isBefore(desdeReal) || fecha.isAfter(hastaReal)) {
                continue;
            }

            if (!matchesText(item.getPacienteNombre(), pacienteNorm)) {
                continue;
            }

            if (pacienteEdad != null && !Objects.equals(item.getPacienteEdad(), pacienteEdad)) {
                continue;
            }

            if (!matchesText(item.getDiagnostico(), diagnosticoNorm)) {
                continue;
            }

            return item;
        }

        for (GmResumenHistorico item : candidatos) {
            if (item == null || item.getFechaFinalizacion() == null) {
                continue;
            }

            LocalDate fecha = item.getFechaFinalizacion().toLocalDate();
            if (!fecha.isBefore(desdeReal) && !fecha.isAfter(hastaReal)) {
                return item;
            }
        }

        return candidatos.get(0);
    }

    private boolean matchesText(String source, String expectedNorm) {
        if (expectedNorm == null || expectedNorm.isBlank()) {
            return true;
        }
        return normalizeText(source).equals(expectedNorm);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return value;
        }
    }

    private GastosMedicosHabitacionesController.ResumenCuenta buildResumenDesdeHistorico(GmResumenHistorico historico) {
        GastosMedicosHabitacionesController.ResumenCuenta r = new GastosMedicosHabitacionesController.ResumenCuenta();

        setField(r, "habitacionNombre", historico.getHabitacionNombre());
        setField(r, "estadoAntes", "FINALIZADA");

        setField(r, "pacienteNombre", historico.getPacienteNombre());
        setField(r, "pacienteEdad", historico.getPacienteEdad());
        setField(r, "pacienteDpi", historico.getPacienteDpi());
        setField(r, "pacienteCorreo", historico.getPacienteCorreo());
        setField(r, "pacienteTelefono", historico.getPacienteTelefono());
        setField(r, "tituloProcedimiento", historico.getDiagnostico());

        setField(r, "costoPorDia", BigDecimal.ZERO);
        setField(r, "diasHabitacion", 0);
        setField(r, "totalHabitacion", BigDecimal.ZERO);

        BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        List<GastosMedicosHabitacionesController.ResumenFarmaciaItem> farmacia =
                readFarmaciaItems(historico.getFarmaciaDetalleJson());
        for (GastosMedicosHabitacionesController.ResumenFarmaciaItem item : safeList(farmacia)) {
            if (item == null) continue;
            BigDecimal subtotal = readFieldAsBigDecimal(item, "subtotal");
            String origen = readFieldAsString(item, "origen");
            if ("EXTERNA".equalsIgnoreCase(safe(origen))) {
                totalFarmaciaPublico = totalFarmaciaPublico.add(subtotal);
            } else {
                totalFarmaciaGlobal = totalFarmaciaGlobal.add(subtotal);
            }
        }
        if (totalFarmaciaGlobal.add(totalFarmaciaPublico).compareTo(BigDecimal.ZERO) == 0) {
            totalFarmaciaGlobal = zeroIfNull(historico.getTotalFarmacia());
        }

        setField(r, "totalFarmacia", zeroIfNull(historico.getTotalFarmacia()));
        setField(r, "totalFarmaciaGlobal", totalFarmaciaGlobal);
        setField(r, "totalFarmaciaPublico", totalFarmaciaPublico);
        setField(r, "totalInsumos", zeroIfNull(historico.getTotalInsumos()));
        setField(r, "totalLaboratorios", zeroIfNull(historico.getTotalLaboratorios()));
        setField(r, "totalHonorarios", zeroIfNull(historico.getTotalHonorarios()));
        setField(r, "totalIntervencion", zeroIfNull(historico.getTotalGeneral()));

        setField(r, "farmacia", farmacia);
        setField(r, "insumos", readInsumoItems(historico.getInsumosDetalleJson()));
        setField(r, "laboratorios", readInsumoItems(historico.getLaboratoriosDetalleJson()));
        setField(r, "honorarios", readHonorarioItems(historico.getHonorariosDetalleJson()));

        return r;
    }

    private EmergenciaHabitacionesController.ResumenCuenta buildResumenEmergenciaDesdeHistorico(GmResumenHistorico historico) {
        EmergenciaHabitacionesController.ResumenCuenta r = new EmergenciaHabitacionesController.ResumenCuenta();

        setField(r, "habitacionId", historico.getHabitacionId());
        setField(r, "habitacionNombre", historico.getHabitacionNombre());
        setField(r, "estadoAntes", "FINALIZADA");

        setField(r, "pacienteNombre", historico.getPacienteNombre());
        setField(r, "pacienteEdad", historico.getPacienteEdad());
        setField(r, "pacienteDpi", historico.getPacienteDpi());
        setField(r, "pacienteCorreo", historico.getPacienteCorreo());
        setField(r, "pacienteTelefono", historico.getPacienteTelefono());

        setField(r, "diagnostico", historico.getDiagnostico());
        setField(r, "tituloProcedimiento", historico.getDiagnostico());
        setField(r, "planTratamiento", historico.getPlanTratamiento());

        List<EmergenciaHabitacionesController.ResumenFarmaciaItem> farmaciaEmergencia =
                readResumenFarmaciaEmergencia(historico.getFarmaciaDetalleJson());
        BigDecimal totalFarmaciaGlobalEmergencia = BigDecimal.ZERO;
        BigDecimal totalFarmaciaPublicoEmergencia = BigDecimal.ZERO;
        for (EmergenciaHabitacionesController.ResumenFarmaciaItem item : safeList(farmaciaEmergencia)) {
            if (item == null) continue;
            BigDecimal subtotal = readFieldAsBigDecimal(item, "subtotal");
            String origen = readFieldAsString(item, "origen");
            if ("EXTERNA".equalsIgnoreCase(safe(origen))) {
                totalFarmaciaPublicoEmergencia = totalFarmaciaPublicoEmergencia.add(subtotal);
            } else {
                totalFarmaciaGlobalEmergencia = totalFarmaciaGlobalEmergencia.add(subtotal);
            }
        }
        if (totalFarmaciaGlobalEmergencia.add(totalFarmaciaPublicoEmergencia).compareTo(BigDecimal.ZERO) == 0) {
            totalFarmaciaGlobalEmergencia = zeroIfNull(historico.getTotalFarmacia());
        }

        setField(r, "totalFarmacia", zeroIfNull(historico.getTotalFarmacia()));
        setField(r, "totalFarmaciaGlobal", totalFarmaciaGlobalEmergencia);
        setField(r, "totalFarmaciaPublico", totalFarmaciaPublicoEmergencia);
        setField(r, "totalMedicamentos", zeroIfNull(historico.getTotalFarmacia()));
        setField(r, "totalInsumos", zeroIfNull(historico.getTotalInsumos()));
        setField(r, "totalLaboratorios", zeroIfNull(historico.getTotalLaboratorios()));
        setField(r, "totalHonorarios", zeroIfNull(historico.getTotalHonorarios()));
        setField(r, "totalHonorariosMedicos", zeroIfNull(historico.getTotalHonorarios()));
        setField(r, "totalIntervencion", zeroIfNull(historico.getTotalGeneral()));
        setField(r, "totalCuenta", zeroIfNull(historico.getTotalGeneral()));
        setField(r, "saldoPendiente", BigDecimal.ZERO);
        setField(r, "tipoCierre", "RESUMEN");

        setField(r, "farmacia", farmaciaEmergencia);
        setField(r, "medicamentos", farmaciaEmergencia);
        setField(r, "insumos", readResumenInsumoEmergencia(historico.getInsumosDetalleJson()));
        setField(r, "laboratorios", readResumenInsumoEmergencia(historico.getLaboratoriosDetalleJson()));
        setField(r, "honorarios", readResumenHonorarioEmergencia(historico.getHonorariosDetalleJson()));

        return r;
    }

    private List<GastosMedicosHabitacionesController.ResumenFarmaciaItem> readFarmaciaItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<GastosMedicosHabitacionesController.ResumenFarmaciaItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            GastosMedicosHabitacionesController.ResumenFarmaciaItem item =
                    new GastosMedicosHabitacionesController.ResumenFarmaciaItem();

            setField(item, "nombre", firstText(row, "nombre", "item", "medicamento", "producto", "descripcion"));
            setField(item, "presentacion", firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            setField(item, "origen", firstText(row, "origen", "source", "tipoOrigen"));
            setField(item, "precioUnitario", firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario"));
            setField(item, "cantidad", firstInteger(row, "cantidad", "cant", "unidades"));
            setField(item, "subtotal", firstBigDecimal(row, "subtotal", "total", "importe", "monto"));

            out.add(item);
        }

        return out;
    }

    private List<GastosMedicosHabitacionesController.ResumenHonorarioItem> readHonorarioItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<GastosMedicosHabitacionesController.ResumenHonorarioItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            GastosMedicosHabitacionesController.ResumenHonorarioItem item =
                    new GastosMedicosHabitacionesController.ResumenHonorarioItem();

            setField(item, "doctorNombre", firstText(row, "doctorNombre", "nombreDoctor", "doctor", "nombre", "medico"));
            setField(item, "cargo", firstText(row, "cargo", "rol", "especialidad", "puesto"));
            setField(item, "monto", firstBigDecimal(row, "monto", "subtotal", "total", "importe", "valor"));

            out.add(item);
        }

        return out;
    }

    private List<HonorarioExcelRow> buildHonorariosExcelRows(List<GmResumenHistorico> historicos) {
        List<HonorarioExcelRow> out = new ArrayList<>();

        for (GmResumenHistorico historico : safeList(historicos)) {
            if (historico == null) {
                continue;
            }

            String habitacionNombre = fallbackHabitacionNombre(
                    historico.getHabitacionId(),
                    normalizeHabitacionDisplayName(historico.getHabitacionNombre(), historico.getHabitacionId())
            );

            String pacienteNombre = !isBlank(historico.getPacienteNombre())
                    ? historico.getPacienteNombre().trim()
                    : "-";

            List<GastosMedicosHabitacionesController.ResumenHonorarioItem> honorarios =
                    readHonorarioItems(historico.getHonorariosDetalleJson());

            if (honorarios.isEmpty()) {
                continue;
            }

            BigDecimal totalPaciente = BigDecimal.ZERO;
            for (GastosMedicosHabitacionesController.ResumenHonorarioItem item : honorarios) {
                BigDecimal monto = extractHonorarioMonto(item);
                totalPaciente = totalPaciente.add(monto);
            }

            for (GastosMedicosHabitacionesController.ResumenHonorarioItem item : honorarios) {
                HonorarioExcelRow row = new HonorarioExcelRow();
                row.habitacionNombre = habitacionNombre;
                row.pacienteNombre = pacienteNombre;
                row.honorarioNombre = extractHonorarioDoctor(item);
                row.cargo = extractHonorarioCargo(item);
                row.cantidad = extractHonorarioMonto(item);
                row.total = totalPaciente;
                out.add(row);
            }
        }

        out.sort((a, b) -> {
            int byRoom = String.CASE_INSENSITIVE_ORDER.compare(
                    safe(a == null ? null : a.habitacionNombre),
                    safe(b == null ? null : b.habitacionNombre)
            );
            if (byRoom != 0) {
                return byRoom;
            }

            int byPatient = String.CASE_INSENSITIVE_ORDER.compare(
                    safe(a == null ? null : a.pacienteNombre),
                    safe(b == null ? null : b.pacienteNombre)
            );
            if (byPatient != 0) {
                return byPatient;
            }

            return String.CASE_INSENSITIVE_ORDER.compare(
                    safe(a == null ? null : a.honorarioNombre),
                    safe(b == null ? null : b.honorarioNombre)
            );
        });

        return out;
    }

    private String extractHonorarioDoctor(GastosMedicosHabitacionesController.ResumenHonorarioItem item) {
        Object value = getFieldValue(item, "doctorNombre");
        String out = value == null ? "" : String.valueOf(value).trim();
        return out.isBlank() ? "Honorario médico" : out;
    }

    private String extractHonorarioCargo(GastosMedicosHabitacionesController.ResumenHonorarioItem item) {
        Object value = getFieldValue(item, "cargo");
        String out = value == null ? "" : String.valueOf(value).trim();
        return out.isBlank() ? "-" : out;
    }

    private BigDecimal extractHonorarioMonto(GastosMedicosHabitacionesController.ResumenHonorarioItem item) {
        Object value = getFieldValue(item, "monto");
        return asBigDecimal(value);
    }

    private Object getFieldValue(Object target, String fieldName) {
        if (target == null || fieldName == null) {
            return null;
        }

        Class<?> type = target.getClass();
        while (type != null) {
            try {
                java.lang.reflect.Field field = type.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ex) {
                type = type.getSuperclass();
            } catch (Exception ex) {
                return null;
            }
        }
        return null;
    }

    private List<GastosMedicosHabitacionesController.ResumenInsumoItem> readInsumoItems(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<GastosMedicosHabitacionesController.ResumenInsumoItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            GastosMedicosHabitacionesController.ResumenInsumoItem item =
                    new GastosMedicosHabitacionesController.ResumenInsumoItem();

            setField(item, "nombre", firstText(row, "nombre", "item", "insumo", "laboratorio", "descripcion"));
            setField(item, "presentacion", firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            setField(item, "precioUnitario", firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario"));
            setField(item, "cantidad", firstInteger(row, "cantidad", "cant", "unidades"));
            setField(item, "subtotal", firstBigDecimal(row, "subtotal", "total", "importe", "monto"));

            out.add(item);
        }

        return out;
    }

    private List<EmergenciaHabitacionesController.ResumenFarmaciaItem> readResumenFarmaciaEmergencia(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<EmergenciaHabitacionesController.ResumenFarmaciaItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            EmergenciaHabitacionesController.ResumenFarmaciaItem item =
                    new EmergenciaHabitacionesController.ResumenFarmaciaItem();

            setField(item, "nombre", firstText(row, "nombre", "item", "medicamento", "producto", "descripcion"));
            setField(item, "presentacion", firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            setField(item, "origen", firstText(row, "origen", "source", "tipoOrigen"));
            setField(item, "precioUnitario", firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario"));
            setField(item, "cantidad", firstInteger(row, "cantidad", "cant", "unidades"));
            setField(item, "subtotal", firstBigDecimal(row, "subtotal", "total", "importe", "monto"));

            out.add(item);
        }

        return out;
    }

    private List<EmergenciaHabitacionesController.ResumenInsumoItem> readResumenInsumoEmergencia(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<EmergenciaHabitacionesController.ResumenInsumoItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            BigDecimal precio = firstBigDecimal(row, "precioUnitario", "precio", "pu", "costoUnitario", "valorUnitario");

            EmergenciaHabitacionesController.ResumenInsumoItem item =
                    new EmergenciaHabitacionesController.ResumenInsumoItem();

            setField(item, "nombre", firstText(row, "nombre", "item", "insumo", "laboratorio", "descripcion"));
            setField(item, "presentacion", firstText(row, "presentacion", "detalle", "descripcion", "tipo"));
            setField(item, "descripcion", firstText(row, "descripcion", "presentacion", "detalle", "tipo"));
            setField(item, "precio", precio);
            setField(item, "costoUnitario", precio);
            setField(item, "cantidad", firstInteger(row, "cantidad", "cant", "unidades"));
            setField(item, "subtotal", firstBigDecimal(row, "subtotal", "total", "importe", "monto"));

            out.add(item);
        }

        return out;
    }

    private List<EmergenciaHabitacionesController.ResumenHonorarioItem> readResumenHonorarioEmergencia(String json) {
        List<Map<String, Object>> raw = readJsonList(json);
        List<EmergenciaHabitacionesController.ResumenHonorarioItem> out = new ArrayList<>();

        for (Map<String, Object> row : raw) {
            if (row == null || row.isEmpty()) {
                continue;
            }

            EmergenciaHabitacionesController.ResumenHonorarioItem item =
                    new EmergenciaHabitacionesController.ResumenHonorarioItem();

            setField(item, "doctorNombre", firstText(row, "doctorNombre", "nombreDoctor", "doctor", "nombre", "medico"));
            setField(item, "cargo", firstText(row, "cargo", "rol", "especialidad", "puesto"));
            setField(item, "monto", firstBigDecimal(row, "monto", "subtotal", "total", "importe", "valor"));

            out.add(item);
        }

        return out;
    }

    private List<Map<String, Object>> readJsonList(String json) {
        try {
            String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
            Object parsed = objectMapper.readValue(source, Object.class);
            return normalizeJsonList(parsed);
        } catch (Exception ex) {
            try {
                String source = (json == null || json.trim().isEmpty()) ? "[]" : json.trim();
                String unwrapped = objectMapper.readValue(source, String.class);
                Object parsed = objectMapper.readValue(unwrapped, Object.class);
                return normalizeJsonList(parsed);
            } catch (Exception innerEx) {
                return new ArrayList<>();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizeJsonList(Object parsed) {
        List<Map<String, Object>> out = new ArrayList<>();

        if (parsed == null) {
            return out;
        }

        if (parsed instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    out.add((Map<String, Object>) map);
                } else if (entry instanceof String str) {
                    try {
                        Object nested = objectMapper.readValue(str, Object.class);
                        if (nested instanceof Map<?, ?> nestedMap) {
                            out.add((Map<String, Object>) nestedMap);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            return out;
        }

        if (parsed instanceof Map<?, ?> map) {
            Object possibleList = null;

            for (String key : List.of("items", "detalle", "detalles", "lista", "data")) {
                if (map.containsKey(key)) {
                    possibleList = map.get(key);
                    break;
                }
            }

            if (possibleList != null) {
                return normalizeJsonList(possibleList);
            }

            out.add((Map<String, Object>) map);
            return out;
        }

        if (parsed instanceof String str) {
            try {
                Object nested = objectMapper.readValue(str, Object.class);
                return normalizeJsonList(nested);
            } catch (Exception ignored) {
                return out;
            }
        }

        return out;
    }

    private String firstText(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            String value = asText(row.get(key));
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private Integer firstInteger(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value != null) {
                return asInteger(value);
            }
        }
        return 0;
    }

    private BigDecimal firstBigDecimal(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value != null) {
                return asBigDecimal(value);
            }
        }
        return BigDecimal.ZERO;
    }

    private String asText(Object value) {
        if (value == null) {
            return null;
        }
        String out = String.valueOf(value).trim();
        return out.isEmpty() ? null : out;
    }

    private Integer asInteger(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            String raw = String.valueOf(value).trim().replace(",", "");
            if (raw.isEmpty()) {
                return 0;
            }
            return new BigDecimal(raw).intValue();
        } catch (Exception ex) {
            return 0;
        }
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            String raw = String.valueOf(value).trim()
                    .replace("Q.", "")
                    .replace("Q", "")
                    .replace(",", "");
            if (raw.isEmpty()) {
                return BigDecimal.ZERO;
            }
            return new BigDecimal(raw);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private void setField(Object target, String fieldName, Object value) {
        if (target == null || fieldName == null) {
            return;
        }

        Class<?> type = target.getClass();
        while (type != null) {
            try {
                java.lang.reflect.Field field = type.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ex) {
                type = type.getSuperclass();
            } catch (Exception ex) {
                return;
            }
        }
    }

    private String readFieldAsString(Object target, String fieldName) {
        Object value = readField(target, fieldName);
        return value == null ? "" : String.valueOf(value).trim();
    }

    private BigDecimal readFieldAsBigDecimal(Object target, String fieldName) {
        return asBigDecimal(readField(target, fieldName));
    }

    private Object readField(Object target, String fieldName) {
        if (target == null || fieldName == null) {
            return null;
        }
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                java.lang.reflect.Field field = type.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ex) {
                type = type.getSuperclass();
            } catch (Exception ex) {
                return null;
            }
        }
        return null;
    }

    private void addInfoCell(PdfPTable table,
                             String label,
                             String value,
                             com.itextpdf.text.Font labelFont,
                             com.itextpdf.text.Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setPadding(6f);
        labelCell.setBackgroundColor(PdfEstiloInstitucional.COLOR_LABEL_INFO);
        labelCell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setPadding(6f);
        valueCell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        table.addCell(valueCell);
    }

    private List<Long> resolveHabitacionIdsConFallback(Long habitacionId) {
        List<Long> idsABuscar = new ArrayList<>();
        if (habitacionId == null) {
            return idsABuscar;
        }

        idsABuscar.add(habitacionId);

        if (isEmergenciaId(habitacionId)) {
            Long habitacionRealEmergencia = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
            if (habitacionRealEmergencia != null && !idsABuscar.contains(habitacionRealEmergencia)) {
                idsABuscar.add(habitacionRealEmergencia);
            }
        } else if (isCirugiaMenorId(habitacionId)) {
            Long habitacionReal = cmHabitacionService.fromMovimientoHabitacionId(habitacionId);
            if (habitacionReal != null && !idsABuscar.contains(habitacionReal)) {
                idsABuscar.add(habitacionReal);
            }
        }
        return idsABuscar;
    }

    private void addMoneyHeader(PdfPTable table, String label, com.itextpdf.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(label, font));
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(PdfEstiloInstitucional.COLOR_LABEL_INFO);
        cell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        table.addCell(cell);
    }

    private void addMoneyValue(PdfPTable table, BigDecimal amount, com.itextpdf.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(formatMoney(amount), font));
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell.setBorderColor(PdfEstiloInstitucional.COLOR_BORDE_TABLA);
        table.addCell(cell);
    }

    private String formatMoney(BigDecimal amount) {
        return "Q. " + zeroIfNull(amount).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private String safe(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.isBlank() ? "" : t;
    }

    private <T> List<T> safeList(List<T> x) {
        return (x == null) ? Collections.emptyList() : x;
    }

    private boolean perteneceAEmergencia(GmMovimientoCuenta mov) {
        if (mov == null) {
            return false;
        }

        Long habitacionId = mov.getHabitacionId();
        if (habitacionId != null && isEmergenciaId(habitacionId)) {
            return true;
        }

        String nombre = cleanDisplayName(mov.getHabitacionNombre());
        if (!isBlank(nombre) && startsWithEmergencia(nombre)) {
            return true;
        }

        String catalogo = cleanDisplayName(findCatalogHabitacionNombre(habitacionId));
        return !isBlank(catalogo) && startsWithEmergencia(catalogo);
    }

    private boolean perteneceACirugiaMenor(GmMovimientoCuenta mov) {
        if (mov == null) return false;
        Long habitacionId = mov.getHabitacionId();
        if (isCirugiaMenorId(habitacionId)) return true;
        String nombre = cleanDisplayName(mov.getHabitacionNombre());
        if (!isBlank(nombre) && startsWithCirugiaMenor(nombre)) return true;
        String catalogo = cleanDisplayName(findCatalogHabitacionNombre(habitacionId));
        return !isBlank(catalogo) && startsWithCirugiaMenor(catalogo);
    }

    private boolean isEmergenciaId(Long habitacionId) {
        return habitacionId != null
                && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET
                && habitacionId < CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private boolean isCirugiaMenorId(Long habitacionId) {
        return habitacionId != null && habitacionId >= CirugiaMenorHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private int grupoModulo(Long habitacionId) {
        if (isEmergenciaId(habitacionId)) return 0;
        if (isCirugiaMenorId(habitacionId)) return 1;
        return 2;
    }

    private boolean startsWithEmergencia(String s) {
        if (s == null) {
            return false;
        }
        return s.toLowerCase(Locale.ROOT).startsWith("emergencia");
    }

    private boolean startsWithCirugiaMenor(String s) {
        if (s == null) return false;
        String normalized = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return normalized.startsWith("cirugia menor");
    }

    private String emergenciaLabel(String nombre, Long emId) {
        String limpio = cleanDisplayName(nombre);
        if (!isBlank(limpio)) {
            return limpio;
        }

        Integer num = extractFirstNumber(nombre);
        if (num == null && emId != null) {
            try {
                num = Math.toIntExact(emId);
            } catch (Exception ignored) {
            }
        }
        if (num == null) {
            return "Emergencia";
        }
        return "Emergencia " + num;
    }

    private Integer extractFirstNumber(String s) {
        if (s == null) {
            return null;
        }
        Matcher m = FIRST_NUMBER.matcher(s);
        if (!m.find()) {
            return null;
        }
        try {
            return Integer.parseInt(m.group(1));
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeHabitacionDisplayName(String raw, Long habitacionId) {
        String fromCatalog = findCatalogHabitacionNombre(habitacionId);
        if (!isBlank(fromCatalog)) {
            return cleanDisplayName(fromCatalog);
        }

        String limpio = cleanDisplayName(raw);
        if (!isBlank(limpio)) {
            return limpio;
        }

        if (habitacionId != null && isCirugiaMenorId(habitacionId)) {
            Long cmId = cmHabitacionService.fromMovimientoHabitacionId(habitacionId);
            return cmId == null ? "Cirugía Menor" : "Cirugía Menor No." + cmId;
        }

        if (habitacionId != null && isEmergenciaId(habitacionId)) {
            Long emId = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
            if (emId != null) {
                return "Emergencia " + emId;
            }
            return "Emergencia";
        }

        if (habitacionId != null) {
            return "Habitación " + habitacionId;
        }

        return "-";
    }

    private String findCatalogHabitacionNombre(Long habitacionId) {
        if (habitacionId == null) {
            return null;
        }

        if (isCirugiaMenorId(habitacionId)) {
            for (CmHabitacion h : safeList(cmHabitacionService.listar())) {
                if (h == null || h.getId() == null) continue;
                if (Objects.equals(cmHabitacionService.toMovimientoHabitacionId(h.getId()), habitacionId)) {
                    return h.getNombre();
                }
            }
            return null;
        }

        if (isEmergenciaId(habitacionId)) {
            for (EmHabitacion h : safeList(emHabitacionService.listar())) {
                if (h == null || h.getId() == null) {
                    continue;
                }
                Long movId = emHabitacionService.toMovimientoHabitacionId(h.getId());
                if (Objects.equals(movId, habitacionId)) {
                    return h.getNombre();
                }
            }
            return null;
        }

        for (GmHabitacion h : safeList(gmHabitacionService.listar())) {
            if (h == null || h.getId() == null) {
                continue;
            }
            if (Objects.equals(h.getId(), habitacionId)) {
                return h.getNombre();
            }
        }

        return null;
    }

    private String fallbackHabitacionNombre(Long habitacionId, String nombre) {
        String limpio = cleanDisplayName(nombre);
        if (!isBlank(limpio)) {
            return limpio;
        }

        String catalogo = cleanDisplayName(findCatalogHabitacionNombre(habitacionId));
        if (!isBlank(catalogo)) {
            return catalogo;
        }

        if (habitacionId != null && isCirugiaMenorId(habitacionId)) {
            Long cmId = cmHabitacionService.fromMovimientoHabitacionId(habitacionId);
            return cmId == null ? "Cirugía Menor" : "Cirugía Menor No." + cmId;
        }

        if (habitacionId != null && isEmergenciaId(habitacionId)) {
            Long emId = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
            if (emId != null) {
                return "Emergencia " + emId;
            }
            return "Emergencia";
        }

        if (habitacionId != null) {
            return "Habitación " + habitacionId;
        }

        return "-";
    }

    private String cleanDisplayName(String value) {
        if (value == null) {
            return null;
        }
        String limpio = value.replaceAll("\\s{2,}", " ").trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private String sortKeyFila(Fila fila) {
        if (fila == null) {
            return "";
        }
        return sortKeyText(fila.habitacionNombre);
    }

    private int compareFilasPorHabitacion(Fila a, Fila b) {
        return compareHabitacionesNaturales(
                a == null ? null : a.habitacionId,
                a == null ? null : a.habitacionNombre,
                b == null ? null : b.habitacionId,
                b == null ? null : b.habitacionNombre
        );
    }

    private int compareHabitacionesNaturales(Long idA, String nombreA, Long idB, String nombreB) {
        Integer numeroA = extractFirstNumber(nombreA);
        Integer numeroB = extractFirstNumber(nombreB);

        if (numeroA != null && numeroB != null) {
            int porNumero = Integer.compare(numeroA, numeroB);
            if (porNumero != 0) {
                return porNumero;
            }
        } else if (numeroA != null) {
            return -1;
        } else if (numeroB != null) {
            return 1;
        }

        int porNombre = String.CASE_INSENSITIVE_ORDER.compare(
                sortKeyText(nombreA),
                sortKeyText(nombreB)
        );
        if (porNombre != 0) {
            return porNombre;
        }

        if (idA == null && idB == null) return 0;
        if (idA == null) return 1;
        if (idB == null) return -1;
        return idA.compareTo(idB);
    }

    private String sortKeyText(String value) {
        String limpio = cleanDisplayName(value);
        return limpio == null ? "" : limpio.toLowerCase(Locale.ROOT);
    }

    private String buildHistorialRedirect(
            String vista,
            String periodo,
            String desdeStr,
            String hastaStr,
            Long habitacionId,
            String modulo
    ) {
        StringBuilder sb = new StringBuilder("redirect:/gastos-medicos/historial?vista=");
        sb.append(urlEncode(isBlank(vista) ? "habitaciones" : vista));
        sb.append("&periodo=").append(urlEncode(isBlank(periodo) ? "dia" : periodo));

        if (!isBlank(desdeStr)) {
            sb.append("&desde=").append(urlEncode(desdeStr));
        }
        if (!isBlank(hastaStr)) {
            sb.append("&hasta=").append(urlEncode(hastaStr));
        }
        if (habitacionId != null) {
            sb.append("&habitacionId=").append(habitacionId);
        }
        if (!isBlank(modulo)) {
            sb.append("&modulo=").append(urlEncode(modulo));
        }
        return sb.toString();
    }

    private boolean correspondeMovimientoACuenta(GmMovimientoCuenta movimiento, GmResumenHistorico resumen) {
        if (movimiento == null || resumen == null) {
            return false;
        }

        if (!Objects.equals(movimiento.getHabitacionId(), resumen.getHabitacionId())) {
            return false;
        }

        String pacienteMov = safe(movimiento.getPacienteNombre());
        String pacienteResumen = safe(resumen.getPacienteNombre());
        if (!isBlank(pacienteResumen) && !pacienteResumen.equalsIgnoreCase(pacienteMov)) {
            return false;
        }

        String dxMov = safe(movimiento.getDiagnostico());
        String dxResumen = safe(resumen.getDiagnostico());
        if (!isBlank(dxResumen) && !dxResumen.equalsIgnoreCase(dxMov)) {
            return false;
        }

        Integer edadMov = movimiento.getPacienteEdad();
        Integer edadResumen = resumen.getPacienteEdad();
        if (edadResumen != null && edadMov != null && !Objects.equals(edadMov, edadResumen)) {
            return false;
        }

        return true;
    }

    private CleanupCuentaResult eliminarRastrosCuentaFinalizada(String uuid, GmResumenHistorico resumen) {
        CleanupCuentaResult result = new CleanupCuentaResult();
        result.cobrosEliminados = cobroCuentaHospitalariaRepository.deleteByResumenUuid(uuid);

        LocalDateTime marcaCierre = resumen.getFechaFinalizacion() != null
                ? resumen.getFechaFinalizacion()
                : LocalDateTime.now();

        LocalDateTime desdeMov = marcaCierre.minusMinutes(10);
        LocalDateTime hastaMov = marcaCierre.plusMinutes(10);

        List<GmMovimientoCuenta> candidatos = safeList(
                movimientoRepo.listarPorRango(desdeMov, hastaMov, resumen.getHabitacionId())
        );

        List<GmMovimientoCuenta> movimientosACancelar = new ArrayList<>();
        for (GmMovimientoCuenta mov : candidatos) {
            if (!correspondeMovimientoACuenta(mov, resumen)) {
                continue;
            }
            movimientosACancelar.add(mov);
        }

        result.movimientosEliminados = movimientosACancelar.size();
        if (!movimientosACancelar.isEmpty()) {
            movimientoRepo.deleteAll(movimientosACancelar);
        }

        result.resumenesEliminados = resumenHistoricoRepository.deleteByResumenUuid(uuid);
        return result;
    }

    private boolean usuarioActualEsAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .anyMatch(rol -> "ROLE_ADMIN".equalsIgnoreCase(rol) || "ADMIN".equalsIgnoreCase(rol));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static class HistorialVM {
        String vista;
        String periodo;
        LocalDate desde;
        LocalDate hasta;

        Long habitacionId;
        String habitacionLabel;
        List<HabitacionOpt> habitacionesDisponibles;
        List<HabitacionOpt> habitacionesEmergencia;
        List<HabitacionOpt> habitacionesCirugiaMenor;
        List<HabitacionOpt> habitacionesGastosMedicos;

        List<Fila> filas;
        List<Fila> filasEmergencia;
        List<Fila> filasCirugiaMenor;
        List<Fila> filasGastosMedicos;
        List<FilaCobro> filasCobro;

        BigDecimal totalFarmacia;
        BigDecimal totalFarmaciaGlobal;
        BigDecimal totalFarmaciaPublico;
        BigDecimal totalHospInsumos;
        BigDecimal totalLaboratorios;
        BigDecimal totalHonorarios;
        BigDecimal totalGeneral;

        BigDecimal totalEfectivo;
        BigDecimal totalTarjeta;
        BigDecimal totalTransferencia;

        BigDecimal subtotalEmergencia;
        BigDecimal subtotalCirugiaMenor;
        BigDecimal subtotalGastosMedicos;
    }

    public static class HabitacionOpt {
        public Long id;
        public String nombre;

        public HabitacionOpt(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }
    }

    private static class HonorarioExcelRow {
        String habitacionNombre;
        String pacienteNombre;
        String honorarioNombre;
        String cargo;
        BigDecimal cantidad = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
    }

    public static class FilaCobro {
        public Long id;
        public String resumenUuid;
        public LocalDateTime fechaHora;

        public Long habitacionId;
        public String habitacionNombre;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String diagnostico;

        public CobroCuentaHospitalaria.ModuloCuentaHospitalaria modulo;
        public String accionLabel;

        public com.medident.medident.model.MetodoPagoHospitalario metodoPago;
        public String metodoPagoLabel;
        public String metodoPagoDetalleLabel;

        public BigDecimal total = BigDecimal.ZERO;

        public String cuentaBanco;
        public String cuentaTipo;
        public String cuentaNombre;
        public String cuentaNumero;
        public String numeroTransaccion;

        public boolean tieneVoucher;
        public String pdfUrl;
    }

    public static class Fila {
        public Long habitacionId;
        public String habitacionNombre;

        public String resumenUuid;
        public LocalDateTime fechaFinalizacion;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String diagnostico;

        public BigDecimal totalFarmacia = BigDecimal.ZERO;
        public BigDecimal totalFarmaciaGlobal = BigDecimal.ZERO;
        public BigDecimal totalFarmaciaPublico = BigDecimal.ZERO;
        public BigDecimal totalHospInsumos = BigDecimal.ZERO;
        public BigDecimal totalLaboratorios = BigDecimal.ZERO;
        public BigDecimal totalHonorarios = BigDecimal.ZERO;
        public BigDecimal totalGeneral = BigDecimal.ZERO;

        public LocalDateTime fechaCobro;
        public String metodoPagoLabel;
        public String metodoPagoDetalleLabel;
        public String accionCobroLabel;
        public String numeroTransaccion;
        public String cuentaBanco;
        public String cuentaTipo;
        public String cuentaNombre;
        public String cuentaNumero;
        public boolean tieneVoucher;
        public BigDecimal totalCobrado = BigDecimal.ZERO;

        public String pdfUrl;
        public boolean permiteRestaurar;
        public String editadoPor;
    }

    private static class CleanupCuentaResult {
        long cobrosEliminados;
        int movimientosEliminados;
        long resumenesEliminados;
    }

    private record FarmaciaTotales(BigDecimal totalGlobal, BigDecimal totalPublico, BigDecimal total) {
    }
}
