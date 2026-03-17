package com.medident.medident.controllers;

import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Proveedor;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.ProveedorRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/inventario/sala-operaciones")
public class InventarioSalaOperacionesController {

    private static final String SHEET_IMPORT = "medicamentos_import";

    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final ProveedorRepository proveedorRepository;

    public InventarioSalaOperacionesController(
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            ProveedorRepository proveedorRepository
    ) {
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.proveedorRepository = proveedorRepository;
    }

    public enum ImportMode { REPLACE, ADD }

    @GetMapping
    public String listar(@RequestParam(value = "q", required = false) String q,
                         Model model) {

        List<InventarioSalaOperaciones> items;

        if (q != null && !q.trim().isEmpty()) {
            items = inventarioSalaOperacionesRepository.buscarEnInventario(q.trim());
        } else {
            items = inventarioSalaOperacionesRepository.findAll()
                    .stream()
                    .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                    .toList();
        }

        model.addAttribute("items", items);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("totalItems", items.size());

        return "inventario-sala-operaciones/interna";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        InventarioSalaOperaciones item = new InventarioSalaOperaciones();
        item.setActivo(true);
        item.setStockActual(0);
        item.setStockMinimo(0);
        item.setCosto(BigDecimal.ZERO);
        item.setPorcentajeGanancia(BigDecimal.ZERO);
        item.setPrecioVenta(BigDecimal.ZERO);

        model.addAttribute("item", item);
        model.addAttribute("proveedores", obtenerProveedoresSeguros());

        return "inventario-sala-operaciones/nuevo";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("item") InventarioSalaOperaciones item,
                          @RequestParam(value = "proveedorId", required = false) Long proveedorId,
                          RedirectAttributes ra,
                          Model model) {

        try {
            normalizarItem(item);
            item.setProveedor(obtenerProveedorSiExiste(proveedorId));

            inventarioSalaOperacionesRepository.save(item);

            ra.addFlashAttribute("ok", "Producto de Sala de Operaciones guardado correctamente.");
            return "redirect:/inventario/sala-operaciones";
        } catch (Exception e) {
            model.addAttribute("item", item);
            model.addAttribute("proveedores", obtenerProveedoresSeguros());
            model.addAttribute("error", "No se pudo guardar el registro: " + e.getMessage());
            return "inventario-sala-operaciones/nuevo";
        }
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return inventarioSalaOperacionesRepository.findById(id)
                .map(item -> {
                    model.addAttribute("item", item);
                    model.addAttribute("proveedores", obtenerProveedoresSeguros());
                    return "inventario-sala-operaciones/editar";
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                    return "redirect:/inventario/sala-operaciones";
                });
    }

    @PostMapping("/actualizar/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute("item") InventarioSalaOperaciones form,
                             @RequestParam(value = "proveedorId", required = false) Long proveedorId,
                             RedirectAttributes ra,
                             Model model) {

        return inventarioSalaOperacionesRepository.findById(id)
                .map(item -> {
                    try {
                        item.setNombre(trimOrNull(form.getNombre()));
                        item.setPresentacion(trimOrNull(form.getPresentacion()));
                        item.setLote(trimOrNull(form.getLote()));
                        item.setFechaVencimiento(form.getFechaVencimiento());
                        item.setCosto(nvl(form.getCosto()));
                        item.setPorcentajeGanancia(nvl(form.getPorcentajeGanancia()));
                        item.setPrecioVenta(nvl(form.getPrecioVenta()));
                        item.setStockActual(form.getStockActual() == null ? 0 : form.getStockActual());
                        item.setStockMinimo(form.getStockMinimo() == null ? 0 : form.getStockMinimo());
                        item.setActivo(form.isActivo());
                        item.setProveedor(obtenerProveedorSiExiste(proveedorId));

                        inventarioSalaOperacionesRepository.save(item);

                        ra.addFlashAttribute("ok", "Registro actualizado correctamente.");
                        return "redirect:/inventario/sala-operaciones";
                    } catch (Exception e) {
                        model.addAttribute("item", form);
                        model.addAttribute("proveedores", obtenerProveedoresSeguros());
                        model.addAttribute("error", "No se pudo actualizar: " + e.getMessage());
                        return "inventario-sala-operaciones/editar";
                    }
                })
                .orElseGet(() -> {
                    ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                    return "redirect:/inventario/sala-operaciones";
                });
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        try {
            if (!inventarioSalaOperacionesRepository.existsById(id)) {
                ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                return "redirect:/inventario/sala-operaciones";
            }

            inventarioSalaOperacionesRepository.deleteById(id);
            ra.addFlashAttribute("ok", "Registro eliminado correctamente.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo eliminar el registro: " + e.getMessage());
        }

        return "redirect:/inventario/sala-operaciones";
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("modo") ImportMode modo,
                                @RequestParam("file") MultipartFile file,
                                RedirectAttributes ra) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona un archivo Excel válido.");
            return "redirect:/inventario/sala-operaciones";
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        if (!originalName.endsWith(".xlsx")) {
            ra.addFlashAttribute("error", "El archivo debe ser .xlsx");
            return "redirect:/inventario/sala-operaciones";
        }

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {

            List<InventarioSalaOperacionesImportDto> items = leerExcel(workbook);

            int creados = 0;
            int actualizados = 0;
            int ignorados = 0;

            for (InventarioSalaOperacionesImportDto dto : items) {
                String nombreRaw = safe(dto.nombre);
                if (nombreRaw.isBlank()) {
                    ignorados++;
                    continue;
                }

                String nombre = normalize(nombreRaw);
                String presentacion = normalizeNullable(dto.presentacion);

                Optional<InventarioSalaOperaciones> opt = inventarioSalaOperacionesRepository.findForImport(nombre, presentacion);

                InventarioSalaOperaciones item;
                if (opt.isPresent()) {
                    item = opt.get();
                    actualizados++;
                } else {
                    item = new InventarioSalaOperaciones();
                    item.setNombre(nombreRaw.trim());
                    item.setPresentacion(!safe(dto.presentacion).isBlank() ? dto.presentacion.trim() : null);
                    item.setActivo(true);
                    creados++;
                }

                if (dto.stockActual != null) {
                    Integer current = item.getStockActual() != null ? item.getStockActual() : 0;
                    if (modo == ImportMode.ADD) {
                        item.setStockActual(current + dto.stockActual);
                    } else {
                        item.setStockActual(dto.stockActual);
                    }
                }

                if (dto.stockMinimo != null) item.setStockMinimo(dto.stockMinimo);
                if (dto.costo != null) item.setCosto(dto.costo);
                if (dto.precioVenta != null) item.setPrecioVenta(dto.precioVenta);
                if (dto.porcentajeGanancia != null) item.setPorcentajeGanancia(dto.porcentajeGanancia);
                if (dto.lote != null) item.setLote(dto.lote);

                if (dto.fechaVencimiento != null && !dto.fechaVencimiento.isBlank()) {
                    try {
                        item.setFechaVencimiento(LocalDate.parse(dto.fechaVencimiento.trim()));
                    } catch (DateTimeParseException e) {
                        throw new RuntimeException("Fecha inválida para '" + nombreRaw + "': " + dto.fechaVencimiento + ". Usa formato YYYY-MM-DD.");
                    }
                }

                if (dto.activo != null) item.setActivo(dto.activo);

                if (dto.proveedorId != null) {
                    Proveedor proveedor = proveedorRepository.findById(dto.proveedorId).orElse(null);
                    item.setProveedor(proveedor);
                }

                normalizarItem(item);
                inventarioSalaOperacionesRepository.save(item);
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

        return "redirect:/inventario/sala-operaciones";
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportarExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("inventario_sala_operaciones");

            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("nombre");
            header.createCell(1).setCellValue("presentacion");
            header.createCell(2).setCellValue("stockActual");
            header.createCell(3).setCellValue("stockMinimo");
            header.createCell(4).setCellValue("costo");
            header.createCell(5).setCellValue("precioVenta");
            header.createCell(6).setCellValue("porcentajeGanancia");
            header.createCell(7).setCellValue("lote");
            header.createCell(8).setCellValue("fechaVencimiento");
            header.createCell(9).setCellValue("activo");
            header.createCell(10).setCellValue("proveedorId");
            header.createCell(11).setCellValue("proveedorNombre");

            List<InventarioSalaOperaciones> items = inventarioSalaOperacionesRepository.findAll()
                    .stream()
                    .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                    .toList();

            int rowIndex = 1;
            for (InventarioSalaOperaciones item : items) {
                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(safe(item.getNombre()));
                row.createCell(1).setCellValue(safe(item.getPresentacion()));
                row.createCell(2).setCellValue(item.getStockActual() != null ? item.getStockActual() : 0);
                row.createCell(3).setCellValue(item.getStockMinimo() != null ? item.getStockMinimo() : 0);
                row.createCell(4).setCellValue(item.getCosto() != null ? item.getCosto().doubleValue() : 0d);
                row.createCell(5).setCellValue(item.getPrecioVenta() != null ? item.getPrecioVenta().doubleValue() : 0d);
                row.createCell(6).setCellValue(item.getPorcentajeGanancia() != null ? item.getPorcentajeGanancia().doubleValue() : 0d);
                row.createCell(7).setCellValue(safe(item.getLote()));
                row.createCell(8).setCellValue(item.getFechaVencimiento() != null ? item.getFechaVencimiento().toString() : "");
                row.createCell(9).setCellValue(item.isActivo());
                row.createCell(10).setCellValue(item.getProveedor() != null && item.getProveedor().getId() != null ? item.getProveedor().getId() : 0L);
                row.createCell(11).setCellValue(item.getProveedor() != null ? safe(item.getProveedor().getNombre()) : "");
            }

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventario_sala_operaciones.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo exportar el Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/suggest")
    @ResponseBody
    public List<String> suggest(@RequestParam("q") String q) {
        if (q == null || q.trim().isEmpty()) {
            return Collections.emptyList();
        }

        return inventarioSalaOperacionesRepository
                .findTop10ByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(q.trim())
                .stream()
                .map(InventarioSalaOperaciones::getNombre)
                .distinct()
                .toList();
    }

    private List<InventarioSalaOperacionesImportDto> leerExcel(Workbook workbook) {
        Sheet sheet = workbook.getSheet(SHEET_IMPORT);
        if (sheet == null) {
            sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
        }
        if (sheet == null) {
            throw new RuntimeException("No se encontró ninguna hoja en el archivo Excel.");
        }

        DataFormatter formatter = new DataFormatter();
        List<InventarioSalaOperacionesImportDto> items = new ArrayList<>();

        int firstRow = sheet.getFirstRowNum();
        for (int rowIndex = firstRow + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || filaVacia(row, formatter)) {
                continue;
            }

            try {
                InventarioSalaOperacionesImportDto dto = new InventarioSalaOperacionesImportDto();
                dto.nombre = getString(row, 0, formatter);
                dto.presentacion = getString(row, 1, formatter);
                dto.stockActual = getInteger(row, 2, formatter);
                dto.stockMinimo = getInteger(row, 3, formatter);
                dto.costo = getBigDecimal(row, 4, formatter);
                dto.precioVenta = getBigDecimal(row, 5, formatter);
                dto.porcentajeGanancia = getBigDecimal(row, 6, formatter);
                dto.lote = getString(row, 7, formatter);
                dto.fechaVencimiento = getDateString(row, 8, formatter);
                dto.activo = getBoolean(row, 9, formatter);
                dto.proveedorId = getLong(row, 10, formatter);

                items.add(dto);
            } catch (Exception e) {
                throw new RuntimeException("Error en la fila " + (rowIndex + 1) + ": " + e.getMessage(), e);
            }
        }

        return items;
    }

    private boolean filaVacia(Row row, DataFormatter formatter) {
        for (int i = 0; i <= 10; i++) {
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

    private Integer getInteger(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).intValue();
        } catch (Exception e) {
            throw new RuntimeException("Valor numérico inválido en columna " + (index + 1) + ": " + value);
        }
    }

    private Long getLong(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).longValue();
        } catch (Exception e) {
            throw new RuntimeException("Valor entero inválido en columna " + (index + 1) + ": " + value);
        }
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

    private Boolean getBoolean(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;

        String v = value.trim().toLowerCase();
        if ("true".equals(v) || "1".equals(v) || "si".equals(v) || "sí".equals(v) || "activo".equals(v)) return true;
        if ("false".equals(v) || "0".equals(v) || "no".equals(v) || "inactivo".equals(v)) return false;

        throw new RuntimeException("Valor inválido para activo: " + value);
    }

    private String getDateString(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;

        if (DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }

        String value = formatter.formatCellValue(cell);
        return safe(value).isBlank() ? null : value.trim();
    }

    private List<Proveedor> obtenerProveedoresSeguros() {
        try {
            return proveedorRepository.findAll()
                    .stream()
                    .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                    .toList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Proveedor obtenerProveedorSiExiste(Long proveedorId) {
        if (proveedorId == null) {
            return null;
        }
        return proveedorRepository.findById(proveedorId).orElse(null);
    }

    private void normalizarItem(InventarioSalaOperaciones item) {
        item.setNombre(trimOrNull(item.getNombre()));
        item.setPresentacion(trimOrNull(item.getPresentacion()));
        item.setLote(trimOrNull(item.getLote()));
        item.setCosto(nvl(item.getCosto()));
        item.setPorcentajeGanancia(nvl(item.getPorcentajeGanancia()));
        item.setPrecioVenta(nvl(item.getPrecioVenta()));
        item.setStockActual(item.getStockActual() == null ? 0 : item.getStockActual());
        item.setStockMinimo(item.getStockMinimo() == null ? 0 : item.getStockMinimo());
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

    private static String normalize(String s) {
        String t = safe(s).toLowerCase();
        t = t.replaceAll("\\s+", " ");
        return t;
    }

    private static String normalizeNullable(String s) {
        String t = safe(s);
        if (t.isBlank()) return "";
        t = t.toLowerCase().replaceAll("\\s+", " ");
        return t;
    }

    private static String cleanNumeric(String value) {
        return value.replace(",", "").trim();
    }

    private static class InventarioSalaOperacionesImportDto {
        public String nombre;
        public String presentacion;
        public Integer stockActual;
        public Integer stockMinimo;
        public BigDecimal costo;
        public BigDecimal precioVenta;
        public BigDecimal porcentajeGanancia;
        public String lote;
        public String fechaVencimiento;
        public Boolean activo;
        public Long proveedorId;
    }
}