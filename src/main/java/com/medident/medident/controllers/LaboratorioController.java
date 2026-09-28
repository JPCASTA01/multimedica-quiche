package com.medident.medident.controllers;

import com.medident.medident.model.Clinica;
import com.medident.medident.model.Laboratorio;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.LaboratorioRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/inventario/laboratorios")
public class LaboratorioController {

    private static final String SHEET_IMPORT = "laboratorios_import";
    private static final String FILE_LABORATORIOS = "plantilla_laboratorios.xlsx";
    private static final int INVENTORY_PAGE_SIZE = 20;

    private final LaboratorioRepository laboratorioRepository;
    private final UsuarioRepository usuarioRepository;

    public LaboratorioController(LaboratorioRepository laboratorioRepository,
                                 UsuarioRepository usuarioRepository) {
        this.laboratorioRepository = laboratorioRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public enum ImportMode { REPLACE, ADD }

    @GetMapping
    public String listar(@RequestParam(value = "q", required = false) String q,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "20") int size,
                         Model model,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        int currentPage = Math.max(1, page);
        int pageSize = INVENTORY_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<Laboratorio> itemsPage;
        if (q != null && !q.trim().isEmpty()) {
            itemsPage = laboratorioRepository.buscarEnLaboratorios(clinicaId, q.trim(), pageable);
        } else {
            itemsPage = laboratorioRepository.findListado(clinicaId, pageable);
        }

        if (currentPage > Math.max(1, itemsPage.getTotalPages())) {
            currentPage = Math.max(1, itemsPage.getTotalPages());
            Pageable lastPage = PageRequest.of(currentPage - 1, pageSize, pageable.getSort());
            itemsPage = q != null && !q.trim().isEmpty()
                    ? laboratorioRepository.buscarEnLaboratorios(clinicaId, q.trim(), lastPage)
                    : laboratorioRepository.findListado(clinicaId, lastPage);
        }

        model.addAttribute("items", itemsPage.getContent());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, itemsPage.getTotalPages()));
        model.addAttribute("totalItems", itemsPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", querySuffix("q", q));

        return "laboratorios/interna";
    }

    private String querySuffix(String nombre, String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return "&" + nombre + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Laboratorio item = new Laboratorio();
        item.setActivo(true);
        item.setCosto(BigDecimal.ZERO);
        item.setPrecioVenta(BigDecimal.ZERO);

        model.addAttribute("item", item);
        return "laboratorios/nuevo";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("item") Laboratorio item,
                          RedirectAttributes ra,
                          Model model,
                          @AuthenticationPrincipal UserDetails userDetails) {

        try {
            Usuario u = usuario(userDetails);
            Clinica clinica = u.getClinica();

            if (clinica == null || clinica.getId() == null) {
                throw new RuntimeException("Usuario sin clínica.");
            }

            normalizarItem(item);
            item.setClinica(clinica);

            laboratorioRepository.save(item);

            ra.addFlashAttribute("ok", "Laboratorio guardado correctamente.");
            return "redirect:/inventario/laboratorios";
        } catch (Exception e) {
            model.addAttribute("item", item);
            model.addAttribute("error", "No se pudo guardar el registro: " + e.getMessage());
            return "laboratorios/nuevo";
        }
    }

    @GetMapping("/editar/{id}")
    public String editar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                         @PathVariable Long id,
                         Model model,
                         RedirectAttributes ra,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        return laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                .map(item -> {
                    model.addAttribute("item", item);
                    return "laboratorios/editar";
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                    return navigation.redirect("/inventario/laboratorios", "q");
                });
    }

    @PostMapping("/actualizar/{id}")
    public String actualizar(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                             @PathVariable Long id,
                             @ModelAttribute("item") Laboratorio form,
                             RedirectAttributes ra,
                             Model model,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        return laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                .map(item -> {
                    try {
                        item.setNombre(trimOrNull(form.getNombre()));
                        item.setCategoria(trimOrNull(form.getCategoria()));
                        item.setDescripcion(trimOrNull(form.getDescripcion()));
                        item.setCosto(nvl(form.getCosto()));
                        item.setPrecioVenta(nvl(form.getPrecioVenta()));
                        item.setActivo(form.isActivo());

                        normalizarItem(item);
                        laboratorioRepository.save(item);

                        ra.addFlashAttribute("ok", "Registro actualizado correctamente.");
                        return navigation.redirect("/inventario/laboratorios", "q");
                    } catch (Exception e) {
                        model.addAttribute("item", form);
                        model.addAttribute("error", "No se pudo actualizar: " + e.getMessage());
                        return "laboratorios/editar";
                    }
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                    return navigation.redirect("/inventario/laboratorios", "q");
                });
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
                           RedirectAttributes ra,
                           @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Usuario u = usuario(userDetails);
            Long clinicaId = clinicaId(u);

            Laboratorio item = laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                    .orElseThrow(() -> new RuntimeException("No se encontró el registro solicitado."));

            laboratorioRepository.delete(item);
            ra.addFlashAttribute("ok", "Registro eliminado correctamente.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo eliminar el registro: " + e.getMessage());
        }

        return "redirect:/inventario/laboratorios";
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("modo") ImportMode modo,
                                @RequestParam("file") MultipartFile file,
                                RedirectAttributes ra,
                                @AuthenticationPrincipal UserDetails userDetails) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona un archivo Excel válido.");
            return "redirect:/inventario/laboratorios";
        }

        String originalName = safe(file.getOriginalFilename());
        if (!originalName.toLowerCase().endsWith(".xlsx")) {
            ra.addFlashAttribute("error", "El archivo debe ser .xlsx");
            return "redirect:/inventario/laboratorios";
        }

        if (!originalName.equalsIgnoreCase(FILE_LABORATORIOS)) {
            ra.addFlashAttribute("error",
                    "Archivo incorrecto. Para Laboratorios debes usar exactamente: " + FILE_LABORATORIOS);
            return "redirect:/inventario/laboratorios";
        }

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {

            Usuario u = usuario(userDetails);
            Long clinicaId = clinicaId(u);
            Clinica clinica = u.getClinica();

            List<LaboratorioImportDto> items = leerExcel(workbook);

            int creados = 0;
            int actualizados = 0;
            int ignorados = 0;

            for (LaboratorioImportDto dto : items) {
                String nombreRaw = safe(dto.nombre);
                if (nombreRaw.isBlank()) {
                    ignorados++;
                    continue;
                }

                Optional<Laboratorio> opt = laboratorioRepository.findForImport(
                        clinicaId,
                        nombreRaw,
                        dto.categoria
                );

                Laboratorio item;
                if (opt.isPresent()) {
                    item = opt.get();
                    actualizados++;
                } else {
                    item = new Laboratorio();
                    item.setClinica(clinica);
                    creados++;
                }

                item.setNombre(nombreRaw.trim());
                item.setCategoria(trimOrNull(dto.categoria));
                item.setDescripcion(trimOrNull(dto.descripcion));
                item.setActivo(dto.activo == null || dto.activo);

                if (dto.costo != null) {
                    if (modo == ImportMode.ADD) {
                        item.setCosto(nvl(item.getCosto()).add(dto.costo));
                    } else {
                        item.setCosto(dto.costo);
                    }
                }

                if (dto.precioVenta != null) {
                    if (modo == ImportMode.ADD) {
                        item.setPrecioVenta(nvl(item.getPrecioVenta()).add(dto.precioVenta));
                    } else {
                        item.setPrecioVenta(dto.precioVenta);
                    }
                }

                normalizarItem(item);
                laboratorioRepository.save(item);
            }

            ra.addFlashAttribute(
                    "ok",
                    "Importación Excel completa. Modo: " + modo +
                            " | Creados: " + creados +
                            " | Actualizados: " + actualizados +
                            " | Ignorados: " + ignorados
            );

        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo importar el Excel: " + e.getMessage());
        }

        return "redirect:/inventario/laboratorios";
    }

    @GetMapping("/template-excel")
    public ResponseEntity<byte[]> descargarPlantillaExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT);

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle moneyStyle = buildMoneyStyle(workbook);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue("Plantilla de Importación - Laboratorios");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Usa exactamente este archivo y esta estructura para importar datos.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));

            Row header = sheet.createRow(3);
            String[] headers = {
                    "Nombre",
                    "Categoría",
                    "Descripción",
                    "Costo",
                    "Precio Venta"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Row sample = sheet.createRow(4);
            createCell(sample, 0, "Hemograma completo", textStyle);
            createCell(sample, 1, "01 HEMATOLOGIA", textStyle);
            createCell(sample, 2, "Estudio básico de sangre", textStyle);
            createCell(sample, 3, 45.00, moneyStyle);
            createCell(sample, 4, 90.00, moneyStyle);

            for (int i = 0; i <= 4; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_LABORATORIOS)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar la plantilla Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportarExcel(@AuthenticationPrincipal UserDetails userDetails) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT);

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle moneyStyle = buildMoneyStyle(workbook);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue("Exportación de Inventario - Laboratorios");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Inventario de costos de laboratorios.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 5));

            Row header = sheet.createRow(3);
            String[] headers = {
                    "Nombre",
                    "Categoría",
                    "Descripción",
                    "Costo",
                    "Precio Venta",
                    "Activo"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Usuario u = usuario(userDetails);
            Long clinicaId = clinicaId(u);

            List<Laboratorio> items = laboratorioRepository.findListado(clinicaId);

            int rowIndex = 4;
            for (Laboratorio item : items) {
                Row row = sheet.createRow(rowIndex++);

                createCell(row, 0, safe(item.getNombre()), textStyle);
                createCell(row, 1, safe(item.getCategoria()), textStyle);
                createCell(row, 2, safe(item.getDescripcion()), textStyle);
                createCell(row, 3, item.getCosto() != null ? item.getCosto().doubleValue() : 0d, moneyStyle);
                createCell(row, 4, item.getPrecioVenta() != null ? item.getPrecioVenta().doubleValue() : 0d, moneyStyle);
                createCell(row, 5, item.isActivo() ? "SI" : "NO", textStyle);
            }

            for (int i = 0; i <= 5; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventario_laboratorios.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo exportar el Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/suggest")
    @ResponseBody
    public List<String> suggest(@RequestParam("q") String q,
                                @AuthenticationPrincipal UserDetails userDetails) {
        if (q == null || q.trim().isEmpty()) {
            return Collections.emptyList();
        }

        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        return laboratorioRepository
                .findTop10ByClinica_IdAndActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(clinicaId, q.trim())
                .stream()
                .map(Laboratorio::getNombre)
                .distinct()
                .toList();
    }

    private List<LaboratorioImportDto> leerExcel(Workbook workbook) {
        Sheet sheet = workbook.getSheet(SHEET_IMPORT);
        if (sheet == null) {
            sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
        }
        if (sheet == null) {
            throw new RuntimeException("No se encontró ninguna hoja en el archivo Excel.");
        }

        DataFormatter formatter = new DataFormatter();
        List<LaboratorioImportDto> items = new ArrayList<>();
        String categoriaActual = null;

        for (int rowIndex = 4; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || filaVacia(row, formatter)) {
                continue;
            }

            try {
                String colNombre = getString(row, 0, formatter);
                String colDescripcion = getString(row, 1, formatter);
                String colCosto = getString(row, 2, formatter);
                String colPrecio = getString(row, 3, formatter);

                boolean esFilaCategoria = !safe(colNombre).isBlank()
                        && safe(colDescripcion).isBlank()
                        && safe(colCosto).isBlank()
                        && safe(colPrecio).isBlank();

                if (esFilaCategoria) {
                    categoriaActual = trimOrNull(colNombre);
                    continue;
                }

                LaboratorioImportDto dto = new LaboratorioImportDto();
                dto.nombre = colNombre;
                dto.categoria = categoriaActual;
                dto.descripcion = colDescripcion;
                dto.costo = getBigDecimal(row, 2, formatter);
                dto.precioVenta = getBigDecimal(row, 3, formatter);
                dto.activo = true;

                items.add(dto);
            } catch (Exception e) {
                throw new RuntimeException("Error en la fila " + (rowIndex + 1) + ": " + e.getMessage(), e);
            }
        }

        return items;
    }

    private boolean filaVacia(Row row, DataFormatter formatter) {
        for (int i = 0; i <= 3; i++) {
            if (!safe(getString(row, i, formatter)).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String getString(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        String value = formatter.formatCellValue(cell);
        return safe(value).isBlank() ? null : value.trim();
    }

    private BigDecimal getBigDecimal(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value));
        } catch (Exception e) {
            throw new RuntimeException("Valor decimal inválido en columna " + (index + 1) + ": " + value);
        }
    }

    private void normalizarItem(Laboratorio item) {
        item.setNombre(trimOrNull(item.getNombre()));
        item.setCategoria(trimOrNull(item.getCategoria()));
        item.setDescripcion(trimOrNull(item.getDescripcion()));
        item.setCosto(nvl(item.getCosto()));
        item.setPrecioVenta(nvl(item.getPrecioVenta()));

        if (item.getNombre() == null || item.getNombre().isBlank()) {
            throw new RuntimeException("El nombre es obligatorio.");
        }
    }

    private CellStyle buildTitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildSubtitleStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.GREY_80_PERCENT.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle buildTextStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle buildMoneyStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));
        return style;
    }

    private void createCell(Row row, int index, String value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, double value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private Usuario usuario(UserDetails ud) {
        if (ud == null || ud.getUsername() == null) {
            throw new RuntimeException("No autenticado.");
        }

        return usuarioRepository.findByUsername(ud.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado."));
    }

    private Long clinicaId(Usuario u) {
        if (u.getClinica() == null || u.getClinica().getId() == null) {
            throw new RuntimeException("Usuario sin clínica.");
        }
        return u.getClinica().getId();
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String cleanNumeric(String value) {
        return value.replace(",", "").trim();
    }

    private static class LaboratorioImportDto {
        public String nombre;
        public String categoria;
        public String descripcion;
        public BigDecimal costo;
        public BigDecimal precioVenta;
        public Boolean activo;
    }
}
