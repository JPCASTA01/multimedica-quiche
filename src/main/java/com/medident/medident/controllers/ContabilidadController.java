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
import com.medident.medident.services.ContabilidadNominaService;
import com.medident.medident.services.NominaBoletaEmailService;
import com.medident.medident.services.NominaBoletaPdfService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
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

@Controller
@RequestMapping("/contabilidad")
public class ContabilidadController {

    private final ContabilidadHonorariosService contabilidadHonorariosService;
    private final ContabilidadNominaService contabilidadNominaService;
    private final NominaPagoHistorialRepository nominaPagoHistorialRepository;
    private final NominaBoletaPdfService nominaBoletaPdfService;
    private final NominaBoletaEmailService nominaBoletaEmailService;

    public ContabilidadController(ContabilidadHonorariosService contabilidadHonorariosService,
                                  ContabilidadNominaService contabilidadNominaService,
                                  NominaPagoHistorialRepository nominaPagoHistorialRepository,
                                  NominaBoletaPdfService nominaBoletaPdfService,
                                  NominaBoletaEmailService nominaBoletaEmailService) {
        this.contabilidadHonorariosService = contabilidadHonorariosService;
        this.contabilidadNominaService = contabilidadNominaService;
        this.nominaPagoHistorialRepository = nominaPagoHistorialRepository;
        this.nominaBoletaPdfService = nominaBoletaPdfService;
        this.nominaBoletaEmailService = nominaBoletaEmailService;
    }

    @GetMapping
    public String index() {
        return "contabilidad/index";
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
            String[] cols = {"Fecha", "Modulo", "Habitacion", "Paciente", "Doctor", "Rol", "Monto"};
            for (int i = 0; i < cols.length; i++) {
                var c = header.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            for (ContabilidadHonorariosService.HonorarioFila fila : filasFiltradas) {
                var r = sheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(formatDateTime(fila.fecha()));
                r.createCell(1).setCellValue(nonNull(fila.modulo()));
                r.createCell(2).setCellValue(nonNull(fila.habitacionNombre()));
                r.createCell(3).setCellValue(nonNull(fila.pacienteNombre()));
                r.createCell(4).setCellValue(nonNull(fila.doctorNombre()));
                r.createCell(5).setCellValue(nonNull(fila.cargo()));
                var montoCell = r.createCell(6);
                montoCell.setCellValue((fila.monto() == null ? BigDecimal.ZERO : fila.monto()).doubleValue());
                montoCell.setCellStyle(moneyStyle);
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
            BigDecimal totalFiltrado = sumMonto(filasFiltradas);

            Document document = new Document(PageSize.A4.rotate(), 24, 24, 20, 20);
            PdfWriter.getInstance(document, out);
            document.open();

            try {
                Image logo = Image.getInstance(readLogoPngBytes());
                logo.scaleToFit(120, 50);
                logo.setAlignment(Element.ALIGN_LEFT);
                document.add(logo);
            } catch (Exception ignored) {
            }

            var titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, BaseColor.BLACK);
            var textFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.DARK_GRAY);
            var headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BaseColor.WHITE);
            var cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.BLACK);
            var totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BaseColor.BLACK);

            Paragraph title = new Paragraph("Reporte de Honorarios Medicos", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("Periodo: " + desde + " a " + hasta, textFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(10f);
            document.add(subtitle);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 1.1f, 1.3f, 1.7f, 1.6f, 1.4f, 1.1f});
            table.setWidthPercentage(100f);

            addPdfHeader(table, "Fecha", headerFont);
            addPdfHeader(table, "Modulo", headerFont);
            addPdfHeader(table, "Habitacion", headerFont);
            addPdfHeader(table, "Paciente", headerFont);
            addPdfHeader(table, "Doctor", headerFont);
            addPdfHeader(table, "Rol", headerFont);
            addPdfHeader(table, "Monto", headerFont);

            for (ContabilidadHonorariosService.HonorarioFila fila : filasFiltradas) {
                addPdfCell(table, formatDateTime(fila.fecha()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.modulo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.habitacionNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.pacienteNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.doctorNombre()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, nonNull(fila.cargo()), cellFont, Element.ALIGN_LEFT);
                addPdfCell(table, formatMoney(fila.monto()), cellFont, Element.ALIGN_RIGHT);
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
                    normalizeFilterText(nonNull(fila.modulo())),
                    normalizeFilterText(nonNull(fila.habitacionNombre())),
                    normalizeFilterText(nonNull(fila.pacienteNombre())),
                    normalizeFilterText(nonNull(fila.doctorNombre())),
                    normalizeFilterText(nonNull(fila.cargo())),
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
        ClassPathResource resource = new ClassPathResource("static/img/logo-multimedica-quiche.png");
        try (var in = resource.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private void addPdfHeader(PdfPTable table, String text, com.itextpdf.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBackgroundColor(new BaseColor(11, 31, 58));
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void addPdfCell(PdfPTable table, String text, com.itextpdf.text.Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void addInfoRow(PdfPTable table, String label, String value, com.itextpdf.text.Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setBackgroundColor(new BaseColor(243, 244, 246));
        c1.setPadding(6f);

        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setPadding(6f);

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
