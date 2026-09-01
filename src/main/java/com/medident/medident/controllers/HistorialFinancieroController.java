package com.medident.medident.controllers;

import com.medident.medident.model.MetodoPagoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.model.VentaFarmacia;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.repositories.VentaFarmaciaRepository;
import com.medident.medident.services.CorreccionCuentaCerradaService;
import com.medident.medident.model.CorreccionCuentaCerrada;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
@RequestMapping("/historial-financiero")
public class HistorialFinancieroController {

    private final UsuarioRepository usuarioRepository;
    private final VentaFarmaciaRepository ventaFarmaciaRepository;
    private final CorreccionCuentaCerradaService correccionCuentaCerradaService;

    public HistorialFinancieroController(UsuarioRepository usuarioRepository,
                                         VentaFarmaciaRepository ventaFarmaciaRepository,
                                         CorreccionCuentaCerradaService correccionCuentaCerradaService) {
        this.usuarioRepository = usuarioRepository;
        this.ventaFarmaciaRepository = ventaFarmaciaRepository;
        this.correccionCuentaCerradaService = correccionCuentaCerradaService;
    }

    @GetMapping
    public String index() {
        return "historial-financiero/index";
    }

    @GetMapping("/farmacia")
    public String farmacia(@RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
                           @RequestParam(value = "desde", required = false) String desdeStr,
                           @RequestParam(value = "hasta", required = false) String hastaStr,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        LocalDate hoy = LocalDate.now();
        LocalDate desde;
        LocalDate hasta;

        if ("rango".equalsIgnoreCase(periodo)) {
            desde = parseDateOrDefault(desdeStr, hoy);
            hasta = parseDateOrDefault(hastaStr, hoy);
            if (hasta.isBefore(desde)) {
                LocalDate tmp = desde;
                desde = hasta;
                hasta = tmp;
            }
        } else {
            periodo = "dia";
            LocalDate d = parseDateOrDefault(desdeStr, hoy);
            desde = d;
            hasta = d;
        }

        LocalDateTime desdeDt = desde.atStartOfDay();
        LocalDateTime hastaDt = LocalDateTime.of(hasta, LocalTime.of(23, 59, 59, 999_999_999));

        List<VentaFarmacia> ventas = ventaFarmaciaRepository
                .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(clinicaId, desdeDt, hastaDt);

        BigDecimal totalVentas = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalTarjeta = BigDecimal.ZERO;
        BigDecimal totalTransferencia = BigDecimal.ZERO;

        if (ventas != null) {
            for (VentaFarmacia v : ventas) {
                if (v == null) continue;

                BigDecimal t = (v.getTotal() == null) ? BigDecimal.ZERO : v.getTotal();
                totalVentas = totalVentas.add(t);

                if (v.getPagosDetalle() != null && !v.getPagosDetalle().isEmpty()) {
                    for (var pd : v.getPagosDetalle()) {
                        if (pd == null) continue;
                        BigDecimal monto = pd.getMonto() == null ? BigDecimal.ZERO : pd.getMonto();
                        if (pd.getMetodoPago() == MetodoPagoFarmacia.EFECTIVO) totalEfectivo = totalEfectivo.add(monto);
                        else if (pd.getMetodoPago() == MetodoPagoFarmacia.TARJETA) totalTarjeta = totalTarjeta.add(monto);
                        else if (pd.getMetodoPago() == MetodoPagoFarmacia.TRANSFERENCIA) totalTransferencia = totalTransferencia.add(monto);
                    }
                } else {
                    MetodoPagoFarmacia mp = v.getMetodoPago();
                    if (mp == MetodoPagoFarmacia.EFECTIVO) totalEfectivo = totalEfectivo.add(t);
                    else if (mp == MetodoPagoFarmacia.TARJETA) totalTarjeta = totalTarjeta.add(t);
                    else if (mp == MetodoPagoFarmacia.TRANSFERENCIA) totalTransferencia = totalTransferencia.add(t);
                }
            }
        }

        model.addAttribute("periodo", periodo.toLowerCase());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);

        model.addAttribute("ventas", ventas);
        model.addAttribute("edicionesFarmacia", correccionCuentaCerradaService.ultimasEtiquetas(
                CorreccionCuentaCerrada.TipoCuenta.FARMACIA,
                ventas == null ? List.of() : ventas.stream().map(v -> String.valueOf(v.getId())).toList()
        ));
        model.addAttribute("totalVentas", totalVentas);
        model.addAttribute("totalEfectivo", totalEfectivo);
        model.addAttribute("totalTarjeta", totalTarjeta);
        model.addAttribute("totalTransferencia", totalTransferencia);

        return "historial-financiero/farmacia";
    }

    @GetMapping("/farmacia/excel")
    public ResponseEntity<byte[]> exportarFarmaciaExcel(
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @AuthenticationPrincipal UserDetails userDetails) {

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Usuario u = usuario(userDetails);
            Long clinicaId = clinicaId(u);

            LocalDate hoy = LocalDate.now();
            LocalDate desde;
            LocalDate hasta;

            if ("rango".equalsIgnoreCase(periodo)) {
                desde = parseDateOrDefault(desdeStr, hoy);
                hasta = parseDateOrDefault(hastaStr, hoy);
                if (hasta.isBefore(desde)) {
                    LocalDate tmp = desde;
                    desde = hasta;
                    hasta = tmp;
                }
                periodo = "rango";
            } else {
                periodo = "dia";
                LocalDate d = parseDateOrDefault(desdeStr, hoy);
                desde = d;
                hasta = d;
            }

            LocalDateTime desdeDt = desde.atStartOfDay();
            LocalDateTime hastaDt = LocalDateTime.of(hasta, LocalTime.of(23, 59, 59, 999_999_999));

            List<VentaFarmacia> ventas = ventaFarmaciaRepository
                    .findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(clinicaId, desdeDt, hastaDt);

            BigDecimal totalVentas = BigDecimal.ZERO;
            BigDecimal totalEfectivo = BigDecimal.ZERO;
            BigDecimal totalTarjeta = BigDecimal.ZERO;
            BigDecimal totalTransferencia = BigDecimal.ZERO;

            if (ventas != null) {
                for (VentaFarmacia v : ventas) {
                    if (v == null) continue;

                    BigDecimal t = v.getTotal() == null ? BigDecimal.ZERO : v.getTotal();
                    totalVentas = totalVentas.add(t);

                    if (v.getPagosDetalle() != null && !v.getPagosDetalle().isEmpty()) {
                        for (var pd : v.getPagosDetalle()) {
                            if (pd == null) continue;
                            BigDecimal monto = pd.getMonto() == null ? BigDecimal.ZERO : pd.getMonto();
                            if (pd.getMetodoPago() == MetodoPagoFarmacia.EFECTIVO) totalEfectivo = totalEfectivo.add(monto);
                            else if (pd.getMetodoPago() == MetodoPagoFarmacia.TARJETA) totalTarjeta = totalTarjeta.add(monto);
                            else if (pd.getMetodoPago() == MetodoPagoFarmacia.TRANSFERENCIA) totalTransferencia = totalTransferencia.add(monto);
                        }
                    } else {
                        MetodoPagoFarmacia mp = v.getMetodoPago();
                        if (mp == MetodoPagoFarmacia.EFECTIVO) totalEfectivo = totalEfectivo.add(t);
                        else if (mp == MetodoPagoFarmacia.TARJETA) totalTarjeta = totalTarjeta.add(t);
                        else if (mp == MetodoPagoFarmacia.TRANSFERENCIA) totalTransferencia = totalTransferencia.add(t);
                    }
                }
            }

            Sheet sheet = workbook.createSheet("Farmacia");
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

            Row rowTitulo = sheet.createRow(0);
            rowTitulo.setHeightInPoints(24);
            Cell tituloCell = rowTitulo.createCell(0);
            tituloCell.setCellValue("Historial de Farmacia (Ventas Externas)");
            tituloCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

            Row rowSubtitulo = sheet.createRow(1);
            rowSubtitulo.setHeightInPoints(20);
            Cell subtituloCell = rowSubtitulo.createCell(0);
            subtituloCell.setCellValue(
                    "Período: " + periodo.toUpperCase() +
                            " | Desde: " + desde +
                            " | Hasta: " + hasta +
                            " | Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            );
            subtituloCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 6));

            int resumenStart = 3;

            Row resumen1 = sheet.createRow(resumenStart);
            Cell r10 = resumen1.createCell(0);
            r10.setCellValue("Total efectivo");
            r10.setCellStyle(totalLabelStyle);
            Cell r11 = resumen1.createCell(1);
            r11.setCellValue(totalEfectivo.doubleValue());
            r11.setCellStyle(totalMoneyStyle);

            Cell r12 = resumen1.createCell(3);
            r12.setCellValue("Total tarjeta");
            r12.setCellStyle(totalLabelStyle);
            Cell r13 = resumen1.createCell(4);
            r13.setCellValue(totalTarjeta.doubleValue());
            r13.setCellStyle(totalMoneyStyle);

            Row resumen2 = sheet.createRow(resumenStart + 1);
            Cell r20 = resumen2.createCell(0);
            r20.setCellValue("Total transferencia");
            r20.setCellStyle(totalLabelStyle);
            Cell r21 = resumen2.createCell(1);
            r21.setCellValue(totalTransferencia.doubleValue());
            r21.setCellStyle(totalMoneyStyle);

            Cell r22 = resumen2.createCell(3);
            r22.setCellValue("Total ventas");
            r22.setCellStyle(totalLabelStyle);
            Cell r23 = resumen2.createCell(4);
            r23.setCellValue(totalVentas.doubleValue());
            r23.setCellStyle(totalMoneyStyle);

            int headerRowIndex = 6;
            Row headerRow = sheet.createRow(headerRowIndex);
            headerRow.setHeightInPoints(22);

            String[] headers = {"ID", "Fecha", "Hora", "Cliente", "NIT", "Método", "Total"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = headerRowIndex + 1;
            if (ventas != null) {
                for (VentaFarmacia v : ventas) {
                    Row row = sheet.createRow(rowIdx++);

                    Cell c0 = row.createCell(0);
                    c0.setCellValue(v.getId() != null ? v.getId() : 0);
                    c0.setCellStyle(centeredStyle);

                    String fecha = "";
                    String hora = "";
                    if (v.getFechaHora() != null) {
                        fecha = v.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                        hora = v.getFechaHora().format(DateTimeFormatter.ofPattern("HH:mm"));
                    }

                    Cell c1 = row.createCell(1);
                    c1.setCellValue(fecha);
                    c1.setCellStyle(centeredStyle);

                    Cell c2 = row.createCell(2);
                    c2.setCellValue(hora);
                    c2.setCellStyle(centeredStyle);

                    Cell c3 = row.createCell(3);
                    c3.setCellValue(texto(v.getCliente(), "C/F"));
                    c3.setCellStyle(textStyle);

                    Cell c4 = row.createCell(4);
                    c4.setCellValue(texto(v.getNit(), "C/F"));
                    c4.setCellStyle(textStyle);

                    Cell c5 = row.createCell(5);
                    c5.setCellValue(v.getMetodoPago() != null ? v.getMetodoPago().toString() : "—");
                    c5.setCellStyle(centeredStyle);

                    Cell c6 = row.createCell(6);
                    c6.setCellValue(v.getTotal() != null ? v.getTotal().doubleValue() : 0.0);
                    c6.setCellStyle(moneyStyle);
                }
            }

            sheet.createFreezePane(0, headerRowIndex + 1);
            sheet.setAutoFilter(new CellRangeAddress(headerRowIndex, Math.max(headerRowIndex, rowIdx - 1), 0, 6));

            sheet.setColumnWidth(0, 12 * 256);
            sheet.setColumnWidth(1, 14 * 256);
            sheet.setColumnWidth(2, 12 * 256);
            sheet.setColumnWidth(3, 28 * 256);
            sheet.setColumnWidth(4, 18 * 256);
            sheet.setColumnWidth(5, 18 * 256);
            sheet.setColumnWidth(6, 16 * 256);

            workbook.write(out);

            String nombreArchivo = "historial_farmacia_" +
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

    private String texto(String value, String defecto) {
        if (value == null || value.trim().isEmpty()) return defecto;
        return value.trim();
    }

    private Usuario usuario(UserDetails userDetails) {
        if (userDetails == null) throw new RuntimeException("Sesión inválida.");
        return usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private Long clinicaId(Usuario u) {
        if (u == null || u.getClinica() == null || u.getClinica().getId() == null) {
            throw new RuntimeException("Clínica no configurada.");
        }
        return u.getClinica().getId();
    }

    private LocalDate parseDateOrDefault(String value, LocalDate def) {
        try {
            if (value == null || value.trim().isEmpty()) return def;
            return LocalDate.parse(value.trim());
        } catch (Exception e) {
            return def;
        }
    }
}
