package com.medident.medident.services;

import com.medident.medident.model.Doctor;
import com.medident.medident.repositories.DoctorRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class DoctorImportService {

    public static final String SHEET_IMPORT_NAME = "doctores_import";

    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;

    public DoctorImportService(DoctorRepository doctorRepository,
                               PasswordEncoder passwordEncoder) {
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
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
            crearCelda(row0, 0, "Plantilla de importaciÃ³n - Doctores", titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));

            Row row1 = sheet.createRow(1);
            row1.setHeightInPoints(22);
            crearCelda(row1, 0, "Completa una fila por doctor. No cambies el nombre de la hoja ni el orden de las columnas.", subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 10));

            Row row2 = sheet.createRow(2);
            crearCelda(row2, 0, "Notas importantes:", infoStyle);

            Row row3 = sheet.createRow(3);
            crearCelda(row3, 0, "1) Nombre es obligatorio.", infoStyle);

            Row row4 = sheet.createRow(4);
            crearCelda(row4, 0, "2) Especialidad (Rol Medico) debe ser uno de: CIRUJANO, MEDICINA INTERNA, GINECOLOGO, PEDIATRA, TRAUMATOLOGIA, TECNICO ANESTESIA, ANESTESISTA, TERAPISTA, OTORRINOLARINGOLOGO.", infoStyle);
            sheet.addMergedRegion(new CellRangeAddress(4, 4, 0, 10));

            Row row5 = sheet.createRow(5);
            crearCelda(row5, 0, "3) Color Agenda es opcional. Si lo dejas vacio o pones AUTO, se asigna automaticamente por Rol Medico. Tambien puedes usar: AZUL_OSCURO, VERDE_OSCURO, MORADO_OSCURO, VINO, NARANJA_QUEMADO, TEAL_OSCURO, GRIS_GRAFITO.", infoStyle);

            Row row6 = sheet.createRow(6);
            crearCelda(row6, 0, "4) Activo acepta: SI / NO / TRUE / FALSE / 1 / 0.", infoStyle);

            Row row7 = sheet.createRow(7);
            crearCelda(row7, 0, "5) PIN es opcional, pero si lo escribes debe tener exactamente 4 digitos.", infoStyle);

            Row headerRow = sheet.createRow(8);
            String[] headers = {
                    "Nombre",
                    "TelÃ©fono",
                    "Correo",
                    "Especialidad",
                    "Subespecialidad",
                    "Colegiado",
                    "ClÃ­nica",
                    "Color Agenda (Opcional)",
                    "Activo",
                    "PIN",
                    "Observaciones"
            };

            for (int i = 0; i < headers.length; i++) {
                crearCelda(headerRow, i, headers[i], headerStyle);
            }

            Row exampleRow = sheet.createRow(9);
            String[] example = {
                    "Dr. Juan PÃ©rez",
                    "5555-0000",
                    "doctor@multimedica.com",
                    "GINECOLOGO",
                    "LaparoscopÃ­a",
                    "COL-1001",
                    "Multimedica Quiche",
                    "AUTO",
                    "SI",
                    "1234",
                    "Registro de ejemplo"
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

            String filename = "plantilla_doctores.xlsx";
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
                return ImportacionResultado.conErrorGeneral("No se pudo encontrar una hoja vÃ¡lida en el archivo Excel.");
            }

            DataFormatter formatter = new DataFormatter();

            for (int i = 9; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (filaVacia(row, formatter)) {
                    continue;
                }

                try {
                    String nombre = valor(row, 0, formatter);
                    String telefono = valor(row, 1, formatter);
                    String correo = valor(row, 2, formatter);
                    String especialidad = valor(row, 3, formatter);
                    String subespecialidad = valor(row, 4, formatter);
                    String colegiado = valor(row, 5, formatter);
                    String clinica = valor(row, 6, formatter);
                    String colorAgendaRaw = valor(row, 7, formatter);
                    String activoRaw = valor(row, 8, formatter);
                    String pinRaw = valor(row, 9, formatter);
                    String observaciones = valor(row, 10, formatter);

                    if (nombre.isBlank()) {
                        omitidos++;
                        errores.add("Fila " + (i + 1) + ": el nombre es obligatorio.");
                        continue;
                    }

                    Doctor doctor = buscarDoctorParaImportacion(colegiado, correo).orElseGet(Doctor::new);
                    boolean esNuevo = doctor.getId() == null;

                    doctor.setNombre(nombre);
                    doctor.setTelefono(telefono.isBlank() ? null : telefono);
                    doctor.setCorreo(correo.isBlank() ? null : correo);
                    Doctor.RolMedico rolMedico = resolverRolMedico(especialidad);
                    if (rolMedico == null) {
                        omitidos++;
                        errores.add("Fila " + (i + 1) + ": Especialidad invalida. Usa uno de los roles medicos permitidos.");
                        continue;
                    }
                    doctor.setRolMedico(rolMedico);
                    doctor.setSubespecialidad(subespecialidad.isBlank() ? null : subespecialidad);
                    doctor.setColegiado(colegiado.isBlank() ? null : colegiado);
                    doctor.setClinica(clinica.isBlank() ? null : clinica);
                    doctor.setObservaciones(observaciones.isBlank() ? null : observaciones);
                    doctor.setColorAgenda(resolverColorAgenda(colorAgendaRaw, rolMedico));
                    doctor.setActivo(resolverActivo(activoRaw));

                    if (!pinRaw.isBlank()) {
                        if (!esPinValido(pinRaw)) {
                            omitidos++;
                            errores.add("Fila " + (i + 1) + ": el PIN debe tener exactamente 4 dÃ­gitos.");
                            continue;
                        }
                        doctor.setPinHash(passwordEncoder.encode(pinRaw));
                        doctor.setPinConfigurado(true);
                    } else if (doctor.getId() == null) {
                        doctor.setPinHash(null);
                        doctor.setPinConfigurado(false);
                    }

                    doctorRepository.save(doctor);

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

    private Optional<Doctor> buscarDoctorParaImportacion(String colegiado, String correo) {
        if (colegiado != null && !colegiado.isBlank()) {
            Optional<Doctor> porColegiado = doctorRepository.findFirstByColegiadoIgnoreCase(colegiado.trim());
            if (porColegiado.isPresent()) {
                return porColegiado;
            }
        }

        if (correo != null && !correo.isBlank()) {
            return doctorRepository.findFirstByCorreoIgnoreCase(correo.trim());
        }

        return Optional.empty();
    }

    private Doctor.ColorAgenda resolverColorAgenda(String valor, Doctor.RolMedico rolMedico) {
        if (valor == null || valor.isBlank()) {
            return Doctor.colorAgendaPorRol(rolMedico);
        }

        String normalizado = valor.trim()
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');

        if ("AUTO".equals(normalizado)) {
            return Doctor.colorAgendaPorRol(rolMedico);
        }

        try {
            return Doctor.ColorAgenda.valueOf(normalizado);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Color Agenda invÃ¡lido: " + valor);
        }
    }

    private Doctor.RolMedico resolverRolMedico(String valor) {
        return Doctor.RolMedico.fromInput(valor);
    }

    private boolean resolverActivo(String valor) {
        if (valor == null || valor.isBlank()) {
            return true;
        }

        String normalizado = valor.trim().toLowerCase(Locale.ROOT);
        return normalizado.equals("si")
                || normalizado.equals("sÃ­")
                || normalizado.equals("true")
                || normalizado.equals("1")
                || normalizado.equals("activo");
    }

    private boolean filaVacia(Row row, DataFormatter formatter) {
        if (row == null) {
            return true;
        }

        for (int i = 0; i <= 10; i++) {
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

    private boolean esPinValido(String pin) {
        return pin != null && pin.matches("\\d{4}");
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

        public int getCreados() {
            return creados;
        }

        public int getActualizados() {
            return actualizados;
        }

        public int getOmitidos() {
            return omitidos;
        }

        public List<String> getErrores() {
            return errores;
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
            return "ImportaciÃ³n finalizada. Creados: " + creados
                    + " | Actualizados: " + actualizados
                    + " | Omitidos: " + omitidos + ".";
        }

        public String construirMensajeErrores() {
            int limite = Math.min(errores.size(), 8);
            StringBuilder sb = new StringBuilder("Se encontraron errores en la importaciÃ³n: ");

            for (int i = 0; i < limite; i++) {
                if (i > 0) {
                    sb.append(" | ");
                }
                sb.append(errores.get(i));
            }

            if (errores.size() > limite) {
                sb.append(" | ... y ").append(errores.size() - limite).append(" mÃ¡s.");
            }

            return sb.toString();
        }
    }
}

