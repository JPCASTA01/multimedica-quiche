package com.medident.medident.services;

import com.medident.medident.model.Personal;
import com.medident.medident.repositories.PersonalRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class PersonalImportService {

    public static final String SHEET_IMPORT_NAME = "personal_import";

    private final PersonalRepository personalRepository;

    public PersonalImportService(PersonalRepository personalRepository) {
        this.personalRepository = personalRepository;
    }

    public void descargarPlantillaExcel(HttpServletResponse response) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT_NAME);

            CellStyle titleStyle = crearTitleStyle(workbook);
            CellStyle subtitleStyle = crearSubtitleStyle(workbook);
            CellStyle infoStyle = crearInfoStyle(workbook);
            CellStyle headerStyle = crearHeaderStyle(workbook);
            CellStyle textStyle = crearTextStyle(workbook);
            CellStyle exampleStyle = crearExampleStyle(workbook);

            Row row0 = sheet.createRow(0);
            row0.setHeightInPoints(26);
            crearCelda(row0, 0, "Plantilla de importacion - Personal", titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            Row row1 = sheet.createRow(1);
            row1.setHeightInPoints(22);
            crearCelda(row1, 0, "Completa una fila por colaborador. No cambies el nombre de la hoja ni el orden de columnas.", subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 7));

            Row row2 = sheet.createRow(2);
            crearCelda(row2, 0, "Notas importantes:", infoStyle);

            Row row3 = sheet.createRow(3);
            crearCelda(row3, 0, "1) Nombre, Correo y Puesto son obligatorios.", infoStyle);

            Row row4 = sheet.createRow(4);
            crearCelda(row4, 0, "2) Fecha Nacimiento: formato recomendado yyyy-MM-dd (ejemplo: 1992-03-15).", infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(4, 4, 0, 7));

            Row row5 = sheet.createRow(5);
            crearCelda(row5, 0, "3) Activo acepta: SI / NO / TRUE / FALSE / 1 / 0.", infoStyle);

            Row headerRow = sheet.createRow(8);
            String[] headers = {
                    "Nombre",
                    "Edad",
                    "Fecha Nacimiento",
                    "Correo",
                    "Puesto",
                    "Salario Mensual",
                    "Salario por Turno",
                    "Activo"
            };

            for (int i = 0; i < headers.length; i++) {
                crearCelda(headerRow, i, headers[i], headerStyle);
            }

            Row exampleRow = sheet.createRow(9);
            String[] example = {
                    "Ana Lopez",
                    "29",
                    "1996-08-12",
                    "ana.lopez@multimedica.com",
                    "Enfermeria",
                    "4200",
                    "0",
                    "SI"
            };

            for (int i = 0; i < example.length; i++) {
                crearCelda(exampleRow, i, example[i], exampleStyle);
            }

            for (int col = 0; col < headers.length; col++) {
                sheet.setDefaultColumnStyle(col, textStyle);
                sheet.autoSizeColumn(col);
                int width = sheet.getColumnWidth(col);
                sheet.setColumnWidth(col, Math.min(width + 1200, 18000));
            }

            String filename = "plantilla_personal.xlsx";
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader(
                    "Content-Disposition",
                    "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20")
            );

            workbook.write(response.getOutputStream());
            response.flushBuffer();
        }
    }

    public ImportacionResultado importarExcel(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return ImportacionResultado.conErrorGeneral("Debes seleccionar un archivo Excel para importar.");
        }

        int creados = 0;
        int actualizados = 0;
        int omitidos = 0;
        List<String> errores = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheet(SHEET_IMPORT_NAME);
            if (sheet == null) {
                sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            }

            if (sheet == null) {
                return ImportacionResultado.conErrorGeneral("No se pudo encontrar una hoja valida en el archivo Excel.");
            }

            DataFormatter formatter = new DataFormatter();

            for (int i = 9; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (filaVacia(row, formatter)) {
                    continue;
                }

                try {
                    String nombre = valor(row, 0, formatter);
                    String edadRaw = valor(row, 1, formatter);
                    String fechaNacimientoRaw = valor(row, 2, formatter);
                    String correo = valor(row, 3, formatter);
                    String puesto = valor(row, 4, formatter);
                    String salarioMensualRaw = valor(row, 5, formatter);
                    String salarioTurnoRaw = valor(row, 6, formatter);
                    String activoRaw = valor(row, 7, formatter);

                    if (nombre.isBlank() || correo.isBlank() || puesto.isBlank()) {
                        omitidos++;
                        errores.add("Fila " + (i + 1) + ": nombre, correo y puesto son obligatorios.");
                        continue;
                    }

                    Optional<Personal> existente = personalRepository.findFirstByCorreoIgnoreCase(correo);
                    Personal personal = existente.orElseGet(Personal::new);
                    boolean esNuevo = personal.getId() == null;

                    personal.setNombre(nombre);
                    personal.setCorreo(correo);
                    personal.setPuesto(puesto);
                    personal.setEdad(parseIntegerOrNull(edadRaw));
                    personal.setFechaNacimiento(parseFecha(fechaNacimientoRaw));
                    personal.setSalarioMensual(parseDecimal(salarioMensualRaw));
                    personal.setSalarioPorTurno(parseDecimal(salarioTurnoRaw));
                    personal.setActivo(resolverActivo(activoRaw));

                    personalRepository.save(personal);

                    if (esNuevo) {
                        creados++;
                    } else {
                        actualizados++;
                    }

                } catch (IllegalArgumentException ex) {
                    omitidos++;
                    errores.add("Fila " + (i + 1) + ": " + ex.getMessage());
                } catch (Exception ex) {
                    omitidos++;
                    errores.add("Fila " + (i + 1) + ": error inesperado al importar.");
                }
            }
        }

        return new ImportacionResultado(creados, actualizados, omitidos, errores, null);
    }

    private Integer parseIntegerOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private LocalDate parseFecha(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String txt = value.trim();
        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy")
        );

        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDate.parse(txt, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        throw new IllegalArgumentException("Fecha Nacimiento invalida: " + value);
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }

        String raw = value.trim().replace("Q", "").replace("q", "").replace(",", "");
        try {
            BigDecimal decimal = new BigDecimal(raw);
            if (decimal.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("No se permiten montos negativos.");
            }
            return decimal;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Monto invalido: " + value);
        }
    }

    private boolean resolverActivo(String valor) {
        if (valor == null || valor.isBlank()) {
            return true;
        }

        String normalizado = valor.trim().toLowerCase(Locale.ROOT);
        return normalizado.equals("si")
                || normalizado.equals("si")
                || normalizado.equals("true")
                || normalizado.equals("1")
                || normalizado.equals("activo");
    }

    private boolean filaVacia(Row row, DataFormatter formatter) {
        if (row == null) {
            return true;
        }

        for (int i = 0; i <= 7; i++) {
            if (!valor(row, i, formatter).isBlank()) {
                return false;
            }
        }

        return true;
    }

    private String valor(Row row, int index, DataFormatter formatter) {
        if (row == null) {
            return "";
        }

        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            return "";
        }

        return formatter.formatCellValue(cell).trim();
    }

    private void crearCelda(Row row, int col, String valor, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(valor);
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    private CellStyle crearTitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 15);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle crearSubtitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle crearInfoStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 10);

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setWrapText(true);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle crearHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private CellStyle crearTextStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private CellStyle crearExampleStyle(Workbook workbook) {
        CellStyle style = crearTextStyle(workbook);
        style.setFillForegroundColor(IndexedColors.LEMON_CHIFFON.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void setBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
    }

    public static class ImportacionResultado {
        private final int creados;
        private final int actualizados;
        private final int omitidos;
        private final List<String> errores;
        private final String errorGeneral;

        public ImportacionResultado(int creados,
                                    int actualizados,
                                    int omitidos,
                                    List<String> errores,
                                    String errorGeneral) {
            this.creados = creados;
            this.actualizados = actualizados;
            this.omitidos = omitidos;
            this.errores = errores != null ? errores : new ArrayList<>();
            this.errorGeneral = errorGeneral;
        }

        public static ImportacionResultado conErrorGeneral(String errorGeneral) {
            return new ImportacionResultado(0, 0, 0, new ArrayList<>(), errorGeneral);
        }

        public String getErrorGeneral() {
            return errorGeneral;
        }

        public boolean tieneErrorGeneral() {
            return errorGeneral != null && !errorGeneral.isBlank();
        }

        public boolean tieneErrores() {
            return errores != null && !errores.isEmpty();
        }

        public boolean tieneCambios() {
            return creados > 0 || actualizados > 0;
        }

        public String construirMensajeExito() {
            return "Importacion finalizada. Creados: " + creados
                    + " | Actualizados: " + actualizados
                    + " | Omitidos: " + omitidos + ".";
        }

        public String construirMensajeErrores() {
            int limite = Math.min(errores.size(), 8);
            StringBuilder sb = new StringBuilder("Se encontraron errores en la importacion: ");

            for (int i = 0; i < limite; i++) {
                if (i > 0) {
                    sb.append(" | ");
                }
                sb.append(errores.get(i));
            }

            if (errores.size() > limite) {
                sb.append(" | ... y ").append(errores.size() - limite).append(" mas.");
            }

            return sb.toString();
        }
    }
}

