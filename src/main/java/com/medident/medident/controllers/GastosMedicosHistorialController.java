package com.medident.medident.controllers;

import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import com.medident.medident.services.EmergenciaHabitacionService;
import com.medident.medident.services.GmHabitacionService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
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

    private static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

    public GastosMedicosHistorialController(
            GmMovimientoCuentaRepository movimientoRepo,
            GmHabitacionService gmHabitacionService,
            EmergenciaHabitacionService emHabitacionService
    ) {
        this.movimientoRepo = movimientoRepo;
        this.gmHabitacionService = gmHabitacionService;
        this.emHabitacionService = emHabitacionService;
    }

    @GetMapping("/gastos-medicos/historial")
    public String historial(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/lista";
    }

    @GetMapping("/gastos-medicos/historial/pdf")
    public String historialPdf(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId,
            Model model
    ) {
        HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId);
        bindModel(model, vm);
        return "gastos-medicos/habitaciones/historial/historial-pdf";
    }

    @GetMapping("/gastos-medicos/historial/excel")
    public ResponseEntity<byte[]> historialExcel(
            @RequestParam(value = "vista", required = false, defaultValue = "general") String vista,
            @RequestParam(value = "periodo", required = false, defaultValue = "dia") String periodo,
            @RequestParam(value = "desde", required = false) String desdeStr,
            @RequestParam(value = "hasta", required = false) String hastaStr,
            @RequestParam(value = "habitacionId", required = false) Long habitacionId
    ) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            HistorialVM vm = buildViewModel(vista, periodo, desdeStr, hastaStr, habitacionId);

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
            tituloCell.setCellValue(vistaHabitaciones
                    ? "Historial de Gastos Médicos - Habitación"
                    : "Historial de Gastos Médicos - General");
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
                            : (f.habitacionId != null ? "Habitación " + f.habitacionId : "—"));
                    c0.setCellStyle(textStyle);

                    Cell c1 = row.createCell(1);
                    c1.setCellValue(f.pacienteNombre != null && !f.pacienteNombre.isBlank() ? f.pacienteNombre : "—");
                    c1.setCellStyle(textStyle);

                    Cell c2 = row.createCell(2);
                    if (f.pacienteEdad != null) {
                        c2.setCellValue(f.pacienteEdad);
                    } else {
                        c2.setCellValue("—");
                    }
                    c2.setCellStyle(centeredStyle);

                    Cell c3 = row.createCell(3);
                    c3.setCellValue(f.diagnostico != null && !f.diagnostico.isBlank() ? f.diagnostico : "—");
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
                            : (f.habitacionId != null ? "Habitación " + f.habitacionId : "—"));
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

            String nombreArchivo = "historial_gastos_medicos_" +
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

    private void bindModel(Model model, HistorialVM vm) {
        model.addAttribute("vista", vm.vista);
        model.addAttribute("periodo", vm.periodo);
        model.addAttribute("desde", vm.desde);
        model.addAttribute("hasta", vm.hasta);

        model.addAttribute("habitacionId", vm.habitacionId);
        model.addAttribute("habitacionLabel", vm.habitacionLabel);
        model.addAttribute("habitacionesDisponibles", vm.habitacionesDisponibles);

        model.addAttribute("filas", vm.filas);

        model.addAttribute("totalFarmacia", vm.totalFarmacia);
        model.addAttribute("totalHospInsumos", vm.totalHospInsumos);
        model.addAttribute("totalLaboratorios", vm.totalLaboratorios);
        model.addAttribute("totalHonorarios", vm.totalHonorarios);
        model.addAttribute("totalGeneral", vm.totalGeneral);
    }

    private HistorialVM buildViewModel(String vista, String periodo, String desdeStr, String hastaStr, Long habitacionId) {
        String vistaNorm = normalizeVista(vista);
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

        List<GmMovimientoCuenta> movsRango = movimientoRepo.listarPorRango(desdeDT, hastaDT, null);
        List<HabitacionOpt> opts = buildHabitacionOptionsUnion(movsRango);

        if ("habitaciones".equals(vistaNorm) && habitacionId == null) {
            HistorialVM vm = new HistorialVM();
            vm.vista = vistaNorm;
            vm.periodo = periodoNorm;
            vm.desde = desde;
            vm.hasta = hasta;
            vm.habitacionId = null;
            vm.habitacionLabel = null;
            vm.habitacionesDisponibles = opts;

            vm.totalFarmacia = BigDecimal.ZERO;
            vm.totalHospInsumos = BigDecimal.ZERO;
            vm.totalLaboratorios = BigDecimal.ZERO;
            vm.totalHonorarios = BigDecimal.ZERO;
            vm.totalGeneral = BigDecimal.ZERO;
            vm.filas = Collections.emptyList();
            return vm;
        }

        Long filtroHabitacion = "habitaciones".equals(vistaNorm) ? habitacionId : null;
        List<GmMovimientoCuenta> movs = movimientoRepo.listarPorRango(desdeDT, hastaDT, filtroHabitacion);

        BigDecimal totalFarmacia = BigDecimal.ZERO;
        BigDecimal totalHospInsumos = BigDecimal.ZERO;
        BigDecimal totalLaboratorios = BigDecimal.ZERO;
        BigDecimal totalHonorarios = BigDecimal.ZERO;
        BigDecimal totalGeneral = BigDecimal.ZERO;

        List<Fila> filas;

        if ("general".equals(vistaNorm)) {
            LinkedHashMap<String, Fila> byName = new LinkedHashMap<>();

            for (HabitacionOpt o : safeList(opts)) {
                if (o == null || o.id == null) {
                    continue;
                }

                String nombre = safe(o.nombre);
                if (nombre.isBlank()) {
                    nombre = "Habitación " + o.id;
                }

                String key = normalizeNameKey(nombre);
                Fila existing = byName.get(key);

                if (existing == null) {
                    Fila f = new Fila();
                    f.habitacionId = o.id;
                    f.habitacionNombre = nombre;
                    byName.put(key, f);
                } else {
                    boolean exIsEm = isEmergenciaId(existing.habitacionId) || startsWithEmergencia(existing.habitacionNombre);
                    boolean newIsEm = isEmergenciaId(o.id) || startsWithEmergencia(nombre);
                    if (newIsEm && !exIsEm) {
                        existing.habitacionId = o.id;
                        existing.habitacionNombre = nombre;
                    }
                }
            }

            for (GmMovimientoCuenta m : safeList(movs)) {
                if (m == null || m.getMonto() == null || m.getTipo() == null) {
                    continue;
                }

                BigDecimal monto = m.getMonto();
                TipoMovimientoCuenta tipoMov = m.getTipo();

                totalGeneral = totalGeneral.add(monto);

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) {
                    totalFarmacia = totalFarmacia.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) {
                    totalHonorarios = totalHonorarios.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    totalHospInsumos = totalHospInsumos.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.LABORATORIO) {
                    totalLaboratorios = totalLaboratorios.add(monto);
                }

                String nombre = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), m.getHabitacionId());
                if (nombre == null || nombre.isBlank()) {
                    if (m.getHabitacionId() != null) {
                        nombre = "Habitación " + m.getHabitacionId();
                    } else {
                        nombre = "—";
                    }
                }

                String key = normalizeNameKey(nombre);

                Fila f = byName.get(key);
                if (f == null) {
                    f = new Fila();
                    f.habitacionId = m.getHabitacionId();
                    f.habitacionNombre = nombre;
                    byName.put(key, f);
                }

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) {
                    f.totalFarmacia = f.totalFarmacia.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) {
                    f.totalHonorarios = f.totalHonorarios.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    f.totalHospInsumos = f.totalHospInsumos.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.LABORATORIO) {
                    f.totalLaboratorios = f.totalLaboratorios.add(monto);
                }

                f.totalGeneral = f.totalGeneral.add(monto);
            }

            List<Fila> em = new ArrayList<>();
            List<Fila> rest = new ArrayList<>();

            for (Fila f : byName.values()) {
                if (f == null) {
                    continue;
                }
                if (isEmergenciaId(f.habitacionId) || startsWithEmergencia(f.habitacionNombre)) {
                    em.add(f);
                } else {
                    rest.add(f);
                }
            }

            em.sort(Comparator.comparing(x -> x.habitacionNombre == null ? "" : x.habitacionNombre, String.CASE_INSENSITIVE_ORDER));
            rest.sort(Comparator.comparing(x -> x.habitacionNombre == null ? "" : x.habitacionNombre, String.CASE_INSENSITIVE_ORDER));

            filas = new ArrayList<>();
            filas.addAll(em);
            filas.addAll(rest);

        } else {
            Map<String, Fila> rows = new LinkedHashMap<>();

            for (GmMovimientoCuenta m : safeList(movs)) {
                if (m == null || m.getMonto() == null || m.getTipo() == null || m.getHabitacionId() == null) {
                    continue;
                }

                BigDecimal monto = m.getMonto();
                TipoMovimientoCuenta tipoMov = m.getTipo();

                totalGeneral = totalGeneral.add(monto);

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) {
                    totalFarmacia = totalFarmacia.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) {
                    totalHonorarios = totalHonorarios.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    totalHospInsumos = totalHospInsumos.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.LABORATORIO) {
                    totalLaboratorios = totalLaboratorios.add(monto);
                }

                String key = m.getHabitacionId()
                        + "|" + safe(m.getPacienteNombre())
                        + "|" + safe(m.getDiagnostico())
                        + "|" + (m.getPacienteEdad() == null ? "" : m.getPacienteEdad());

                Fila r = rows.get(key);
                if (r == null) {
                    r = new Fila();
                    r.habitacionId = m.getHabitacionId();
                    r.habitacionNombre = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), m.getHabitacionId());
                    r.pdfUrl = buildFilaPdfUrl(periodoNorm, desde, hasta, m.getHabitacionId());

                    r.pacienteNombre = safe(m.getPacienteNombre());
                    r.pacienteEdad = m.getPacienteEdad();
                    r.diagnostico = safe(m.getDiagnostico());

                    rows.put(key, r);
                }

                if (tipoMov == TipoMovimientoCuenta.FARMACIA) {
                    r.totalFarmacia = r.totalFarmacia.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.HONORARIO) {
                    r.totalHonorarios = r.totalHonorarios.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.INSUMO || tipoMov == TipoMovimientoCuenta.HOSPITALIZACION) {
                    r.totalHospInsumos = r.totalHospInsumos.add(monto);
                }
                if (tipoMov == TipoMovimientoCuenta.LABORATORIO) {
                    r.totalLaboratorios = r.totalLaboratorios.add(monto);
                }

                r.totalGeneral = r.totalGeneral.add(monto);
            }

            filas = new ArrayList<>(rows.values());
            filas.sort(Comparator.comparing(
                    (Fila f) -> (f.habitacionNombre == null ? "" : f.habitacionNombre),
                    String.CASE_INSENSITIVE_ORDER
            ));
        }

        HistorialVM vm = new HistorialVM();
        vm.vista = vistaNorm;
        vm.periodo = periodoNorm;
        vm.desde = desde;
        vm.hasta = hasta;

        vm.habitacionId = filtroHabitacion;
        vm.habitacionLabel = buildHabitacionLabel(filtroHabitacion, opts);
        vm.habitacionesDisponibles = opts;

        vm.filas = filas;

        vm.totalFarmacia = totalFarmacia;
        vm.totalHospInsumos = totalHospInsumos;
        vm.totalLaboratorios = totalLaboratorios;
        vm.totalHonorarios = totalHonorarios;
        vm.totalGeneral = totalGeneral;

        return vm;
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
            map.putIfAbsent(movId, emergenciaLabel(h.getNombre(), h.getId()));
        }

        for (GmHabitacion h : safeList(gmHabitacionService.listar())) {
            if (h == null || h.getId() == null) {
                continue;
            }
            String nombre = safe(h.getNombre());
            if (nombre.isBlank()) {
                nombre = "Habitación " + h.getId();
            }
            map.putIfAbsent(h.getId(), nombre);
        }

        for (GmMovimientoCuenta m : safeList(movsRango)) {
            if (m == null || m.getHabitacionId() == null) {
                continue;
            }

            Long id = m.getHabitacionId();
            String nombreNorm = normalizeHabitacionDisplayName(safe(m.getHabitacionNombre()), id);
            if (nombreNorm == null || nombreNorm.isBlank()) {
                nombreNorm = "Habitación " + id;
            }

            map.putIfAbsent(id, nombreNorm);
        }

        List<HabitacionOpt> raw = new ArrayList<>();
        for (Map.Entry<Long, String> e : map.entrySet()) {
            String nombre = safe(e.getValue());
            if (nombre.isBlank()) {
                nombre = "Habitación " + e.getKey();
            }
            raw.add(new HabitacionOpt(e.getKey(), nombre));
        }

        LinkedHashMap<String, HabitacionOpt> byName = new LinkedHashMap<>();
        for (HabitacionOpt opt : raw) {
            if (opt == null || opt.id == null) {
                continue;
            }

            String nombre = safe(opt.nombre);
            if (nombre.isBlank()) {
                nombre = "Habitación " + opt.id;
            }

            String key = normalizeNameKey(nombre);
            HabitacionOpt existing = byName.get(key);

            if (existing == null) {
                byName.put(key, new HabitacionOpt(opt.id, nombre));
                continue;
            }

            boolean exIsEm = isEmergenciaId(existing.id) || startsWithEmergencia(existing.nombre);
            boolean newIsEm = isEmergenciaId(opt.id) || startsWithEmergencia(nombre);

            if (newIsEm && !exIsEm) {
                byName.put(key, new HabitacionOpt(opt.id, nombre));
            }
        }

        List<HabitacionOpt> emPart = new ArrayList<>();
        List<HabitacionOpt> rest = new ArrayList<>();

        for (HabitacionOpt opt : byName.values()) {
            if (opt == null) {
                continue;
            }
            if (isEmergenciaId(opt.id) || startsWithEmergencia(opt.nombre)) {
                emPart.add(opt);
            } else {
                rest.add(opt);
            }
        }

        emPart.sort(Comparator.comparing(o -> o.nombre == null ? "" : o.nombre, String.CASE_INSENSITIVE_ORDER));
        rest.sort(Comparator.comparing(o -> o.nombre == null ? "" : o.nombre, String.CASE_INSENSITIVE_ORDER));

        List<HabitacionOpt> out = new ArrayList<>();
        out.addAll(emPart);
        out.addAll(rest);
        return out;
    }

    private String normalizeNameKey(String s) {
        if (s == null) {
            return "";
        }
        String x = s.trim().replaceAll("\\s{2,}", " ");
        return x.toLowerCase(Locale.ROOT);
    }

    private String buildHabitacionLabel(Long habitacionId, List<HabitacionOpt> opts) {
        if (habitacionId == null) {
            return null;
        }
        if (opts != null) {
            for (HabitacionOpt o : opts) {
                if (o != null && Objects.equals(o.id, habitacionId)) {
                    if (o.nombre != null && !o.nombre.isBlank()) {
                        return o.nombre;
                    }
                }
            }
        }
        return "Habitación " + habitacionId;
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

    private String buildFilaPdfUrl(String periodoNorm, LocalDate desde, LocalDate hasta, Long habitacionId) {
        if (habitacionId == null) {
            return null;
        }

        StringBuilder sb = new StringBuilder("/gastos-medicos/historial/pdf");
        sb.append("?vista=habitaciones");
        sb.append("&periodo=").append(periodoNorm == null ? "dia" : periodoNorm);
        sb.append("&desde=").append(desde == null ? "" : desde);
        sb.append("&hasta=").append(hasta == null ? "" : hasta);
        sb.append("&habitacionId=").append(habitacionId);
        return sb.toString();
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

    private boolean isEmergenciaId(Long habitacionId) {
        return habitacionId != null && habitacionId >= EmergenciaHabitacionService.MOVIMIENTO_ID_OFFSET;
    }

    private boolean startsWithEmergencia(String s) {
        if (s == null) {
            return false;
        }
        return s.toLowerCase(Locale.ROOT).startsWith("emergencia");
    }

    private String emergenciaLabel(String nombre, Long emId) {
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
        return "Emergencia (Habitación " + num + ")";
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
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }

        boolean isEm = isEmergenciaId(habitacionId) || s.toLowerCase(Locale.ROOT).contains("emergencia");
        if (isEm) {
            Integer num = extractFirstNumber(s);
            if (num == null && habitacionId != null && isEmergenciaId(habitacionId)) {
                Long emId = emHabitacionService.fromMovimientoHabitacionId(habitacionId);
                if (emId != null) {
                    try {
                        num = Math.toIntExact(emId);
                    } catch (Exception ignored) {
                    }
                }
            }
            if (num == null) {
                return "Emergencia";
            }
            return "Emergencia (Habitación " + num + ")";
        }

        s = s.replaceAll("\\s{2,}", " ").trim();
        return s.isEmpty() ? raw.trim() : s;
    }

    private static class HistorialVM {
        String vista;
        String periodo;
        LocalDate desde;
        LocalDate hasta;

        Long habitacionId;
        String habitacionLabel;
        List<HabitacionOpt> habitacionesDisponibles;

        List<Fila> filas;

        BigDecimal totalFarmacia;
        BigDecimal totalHospInsumos;
        BigDecimal totalLaboratorios;
        BigDecimal totalHonorarios;
        BigDecimal totalGeneral;
    }

    public static class HabitacionOpt {
        public Long id;
        public String nombre;

        public HabitacionOpt(Long id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }
    }

    public static class Fila {
        public Long habitacionId;
        public String habitacionNombre;

        public String pacienteNombre;
        public Integer pacienteEdad;
        public String diagnostico;

        public BigDecimal totalFarmacia = BigDecimal.ZERO;
        public BigDecimal totalHospInsumos = BigDecimal.ZERO;
        public BigDecimal totalLaboratorios = BigDecimal.ZERO;
        public BigDecimal totalHonorarios = BigDecimal.ZERO;
        public BigDecimal totalGeneral = BigDecimal.ZERO;

        public String pdfUrl;
    }
}