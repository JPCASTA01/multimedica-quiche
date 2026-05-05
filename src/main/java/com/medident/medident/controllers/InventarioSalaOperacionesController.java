package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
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
    private static final String FILE_SALA_OPERACIONES = "plantilla_sala_operaciones.xlsx";

    private static final int FILA_HEADER = 3;
    private static final int FILA_EJEMPLO = 4;
    private static final int FILA_INICIO_DATOS = 5;

    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final ProveedorRepository proveedorRepository;
    private final AlertaStockDescartadaRepository alertaStockDescartadaRepository;
    private final UsuarioRepository usuarioRepository;

    public InventarioSalaOperacionesController(
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            ProveedorRepository proveedorRepository,
            AlertaStockDescartadaRepository alertaStockDescartadaRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.proveedorRepository = proveedorRepository;
        this.alertaStockDescartadaRepository = alertaStockDescartadaRepository;
        this.usuarioRepository = usuarioRepository;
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
            limpiarDescarteSalaSiYaNoHayAlerta(item);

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
                        limpiarDescarteSalaSiYaNoHayAlerta(item);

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

            limpiarDescarteSala(id);
            inventarioSalaOperacionesRepository.deleteById(id);
            ra.addFlashAttribute("ok", "Registro eliminado correctamente.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo eliminar el registro: " + e.getMessage());
        }

        return "redirect:/inventario/sala-operaciones";
    }

    @PostMapping("/agregar-stock/{id}")
    public String agregarStock(@PathVariable Long id,
                               @RequestParam Integer cantidadAgregar,
                               RedirectAttributes ra) {
        try {
            InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(id).orElse(null);
            if (item == null) {
                ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                return "redirect:/inventario/sala-operaciones";
            }

            int cantidad = cantidadAgregar != null ? cantidadAgregar : 0;
            if (cantidad <= 0) {
                ra.addFlashAttribute("error", "La cantidad a agregar debe ser mayor a 0.");
                return "redirect:/inventario/sala-operaciones";
            }

            int stockActual = item.getStockActual() != null ? item.getStockActual() : 0;
            item.setStockActual(stockActual + cantidad);
            inventarioSalaOperacionesRepository.save(item);
            limpiarDescarteSalaSiYaNoHayAlerta(item);
            ra.addFlashAttribute("ok", "Stock actualizado correctamente.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo actualizar el stock: " + e.getMessage());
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

        String originalName = safe(file.getOriginalFilename());
        if (!originalName.toLowerCase().endsWith(".xlsx")) {
            ra.addFlashAttribute("error", "El archivo debe ser .xlsx");
            return "redirect:/inventario/sala-operaciones";
        }

        if (!originalName.equalsIgnoreCase(FILE_SALA_OPERACIONES)) {
            ra.addFlashAttribute("error",
                    "Archivo incorrecto. Para Sala de Operaciones debes usar exactamente: " + FILE_SALA_OPERACIONES);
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
                        throw new RuntimeException("Fecha inválida para el producto '" + nombreRaw + "': " + dto.fechaVencimiento + ". Usa formato YYYY-MM-DD.");
                    }
                }

                if (dto.activo != null) item.setActivo(dto.activo);

                if (dto.proveedorId != null) {
                    Proveedor proveedor = proveedorRepository.findById(dto.proveedorId).orElse(null);
                    item.setProveedor(proveedor);
                }

                inventarioSalaOperacionesRepository.save(item);
                limpiarDescarteSalaSiYaNoHayAlerta(item);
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

    @PostMapping("/alertas/{id}/descartar")
    public String descartarAlerta(@PathVariable Long id,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("error", "No es posible esta accion sin Administrador.");
            return redirectBackOrSala(request);
        }

        InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(id).orElse(null);
        if (item == null) {
            limpiarDescarteSala(id);
            ra.addFlashAttribute("error", "Ese item ya no existe en Sala de Operaciones.");
            return redirectBackOrSala(request);
        }

        if (!tieneAlertaSala(item)) {
            limpiarDescarteSala(id);
            ra.addFlashAttribute("error", "Ese item ya no tiene una alerta activa.");
            return redirectBackOrSala(request);
        }

        String alertaKey = AlertaStockDescartada.buildAlertaKey(
                AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES,
                id
        );

        AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                .orElseGet(AlertaStockDescartada::new);

        alerta.setAlertaKey(alertaKey);
        alerta.setInventarioOrigen(AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES);
        alerta.setReferenciaId(id);
        alerta.setUsuario(usuario);
        alerta.setNombreItemSnapshot(item.getNombre());
        alerta.setPresentacionSnapshot(item.getPresentacion());
        alerta.setStockActualSnapshot(item.getStockActual() != null ? item.getStockActual() : 0);
        alerta.setStockMinimoSnapshot(item.getStockMinimo() != null ? item.getStockMinimo() : 0);

        alertaStockDescartadaRepository.save(alerta);

        ra.addFlashAttribute("ok", "Alerta de Sala de Operaciones descartada correctamente.");
        return redirectBackOrSala(request);
    }

    @PostMapping("/alertas/descartar-todas")
    public String descartarTodasLasAlertas(@AuthenticationPrincipal UserDetails userDetails,
                                           HttpServletRequest request,
                                           RedirectAttributes ra) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("error", "No es posible esta accion sin Administrador.");
            return redirectBackOrSala(request);
        }

        List<InventarioSalaOperaciones> items = inventarioSalaOperacionesRepository.findAlertasStockActivas();
        int descartadas = 0;

        for (InventarioSalaOperaciones item : items) {
            if (item == null || item.getId() == null || !tieneAlertaSala(item)) {
                continue;
            }

            String alertaKey = AlertaStockDescartada.buildAlertaKey(
                    AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES,
                    item.getId()
            );

            AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                    .orElseGet(AlertaStockDescartada::new);

            alerta.setAlertaKey(alertaKey);
            alerta.setInventarioOrigen(AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES);
            alerta.setReferenciaId(item.getId());
            alerta.setUsuario(usuario);
            alerta.setNombreItemSnapshot(item.getNombre());
            alerta.setPresentacionSnapshot(item.getPresentacion());
            alerta.setStockActualSnapshot(item.getStockActual() != null ? item.getStockActual() : 0);
            alerta.setStockMinimoSnapshot(item.getStockMinimo() != null ? item.getStockMinimo() : 0);

            alertaStockDescartadaRepository.save(alerta);
            descartadas++;
        }

        ra.addFlashAttribute("ok", "Se descartaron " + descartadas + " alertas de Sala de Operaciones.");
        return redirectBackOrSala(request);
    }

    @GetMapping("/template-excel")
    public ResponseEntity<byte[]> descargarPlantillaExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT);
            CreationHelper creationHelper = workbook.getCreationHelper();

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);
            CellStyle dateStyle = buildDateStyle(workbook, creationHelper);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue("Plantilla de Importación - Sala de Operaciones");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Usa exactamente este archivo y esta estructura para importar datos.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            Row noteRow = sheet.createRow(2);
            noteRow.setHeightInPoints(20);
            noteRow.createCell(0).setCellValue("Las primeras 5 filas se ignoran en la importación. Ingresa los datos reales a partir de la fila 6.");
            noteRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 11));

            Row header = sheet.createRow(FILA_HEADER);
            String[] headers = {
                    "Nombre",
                    "Presentación",
                    "Stock Actual",
                    "Stock Mínimo",
                    "Costo",
                    "Precio Venta",
                    "% Ganancia",
                    "Lote",
                    "Fecha Vencimiento",
                    "Activo",
                    "Proveedor ID",
                    "Proveedor Nombre"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Row sample = sheet.createRow(FILA_EJEMPLO);
            createCell(sample, 0, "Ejemplo producto", textStyle);
            createCell(sample, 1, "Unidad", textStyle);
            createCell(sample, 2, 15, numberStyle);
            createCell(sample, 3, 5, numberStyle);
            createCell(sample, 4, 25.00, numberStyle);
            createCell(sample, 5, 35.00, numberStyle);
            createCell(sample, 6, 40.00, numberStyle);
            createCell(sample, 7, "SO-2026-001", textStyle);

            Cell dateCell = sample.createCell(8);
            dateCell.setCellValue(java.sql.Date.valueOf(LocalDate.now().plusMonths(12)));
            dateCell.setCellStyle(dateStyle);

            createCell(sample, 9, "SI", textStyle);
            createCell(sample, 10, "", textStyle);
            createCell(sample, 11, "", textStyle);

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_SALA_OPERACIONES)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar la plantilla Excel: " + e.getMessage(), e);
        }
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportarExcel() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT);
            CreationHelper creationHelper = workbook.getCreationHelper();

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);
            CellStyle moneyStyle = buildMoneyStyle(workbook);
            CellStyle dateStyle = buildDateStyle(workbook, creationHelper);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue("Exportación de Inventario - Sala de Operaciones");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Fecha de exportación: " + LocalDate.now());
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            Row noteRow = sheet.createRow(2);
            noteRow.setHeightInPoints(20);
            noteRow.createCell(0).setCellValue("Las primeras 5 filas se ignoran en la importación. Puedes dejar encabezados y ejemplo sin que se carguen.");
            noteRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 11));

            Row header = sheet.createRow(FILA_HEADER);
            String[] headers = {
                    "Nombre",
                    "Presentación",
                    "Stock Actual",
                    "Stock Mínimo",
                    "Costo",
                    "Precio Venta",
                    "% Ganancia",
                    "Lote",
                    "Fecha Vencimiento",
                    "Activo",
                    "Proveedor ID",
                    "Proveedor Nombre"
            };

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            Row sample = sheet.createRow(FILA_EJEMPLO);
            createCell(sample, 0, "Ejemplo producto", textStyle);
            createCell(sample, 1, "Unidad", textStyle);
            createCell(sample, 2, 15, numberStyle);
            createCell(sample, 3, 5, numberStyle);
            createCell(sample, 4, 25.00, numberStyle);
            createCell(sample, 5, 35.00, numberStyle);
            createCell(sample, 6, 40.00, numberStyle);
            createCell(sample, 7, "SO-2026-001", textStyle);

            Cell dateCellSample = sample.createCell(8);
            dateCellSample.setCellValue(java.sql.Date.valueOf(LocalDate.now().plusMonths(12)));
            dateCellSample.setCellStyle(dateStyle);

            createCell(sample, 9, "SI", textStyle);
            createCell(sample, 10, "", textStyle);
            createCell(sample, 11, "", textStyle);

            List<InventarioSalaOperaciones> items = inventarioSalaOperacionesRepository.findAll()
                    .stream()
                    .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                    .toList();

            int rowIndex = FILA_INICIO_DATOS;
            for (InventarioSalaOperaciones item : items) {
                Row row = sheet.createRow(rowIndex++);

                createCell(row, 0, safe(item.getNombre()), textStyle);
                createCell(row, 1, safe(item.getPresentacion()), textStyle);
                createCell(row, 2, item.getStockActual() != null ? item.getStockActual() : 0, numberStyle);
                createCell(row, 3, item.getStockMinimo() != null ? item.getStockMinimo() : 0, numberStyle);
                createCell(row, 4, item.getCosto() != null ? item.getCosto().doubleValue() : 0d, moneyStyle);
                createCell(row, 5, item.getPrecioVenta() != null ? item.getPrecioVenta().doubleValue() : 0d, moneyStyle);
                createCell(row, 6, item.getPorcentajeGanancia() != null ? item.getPorcentajeGanancia().doubleValue() : 0d, numberStyle);
                createCell(row, 7, safe(item.getLote()), textStyle);

                Cell dateCell = row.createCell(8);
                if (item.getFechaVencimiento() != null) {
                    dateCell.setCellValue(java.sql.Date.valueOf(item.getFechaVencimiento()));
                } else {
                    dateCell.setCellValue("");
                }
                dateCell.setCellStyle(dateStyle);

                createCell(row, 9, item.isActivo() ? "SI" : "NO", textStyle);
                createCell(row, 10, item.getProveedor() != null && item.getProveedor().getId() != null ? item.getProveedor().getId() : 0L, numberStyle);
                createCell(row, 11, item.getProveedor() != null ? safe(item.getProveedor().getNombre()) : "", textStyle);
            }

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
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

    private Usuario obtenerUsuarioAutenticado(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            throw new RuntimeException("No autenticado.");
        }
        return usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado."));
    }

    private boolean tieneAlertaSala(InventarioSalaOperaciones item) {
        if (item == null) {
            return false;
        }

        int stockActual = item.getStockActual() != null ? item.getStockActual() : 0;
        int stockMinimo = item.getStockMinimo() != null ? item.getStockMinimo() : 0;

        return item.isActivo() && stockMinimo > 0 && stockActual <= stockMinimo;
    }

    private void limpiarDescarteSalaSiYaNoHayAlerta(InventarioSalaOperaciones item) {
        if (item == null || item.getId() == null) {
            return;
        }

        if (!tieneAlertaSala(item)) {
            limpiarDescarteSala(item.getId());
        }
    }

    private void limpiarDescarteSala(Long itemId) {
        String alertaKey = AlertaStockDescartada.buildAlertaKey(
                AlertaStockDescartada.InventarioOrigen.SALA_OPERACIONES,
                itemId
        );
        alertaStockDescartadaRepository.deleteByAlertaKey(alertaKey);
    }

    private String redirectBackOrSala(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        return "redirect:/inventario/sala-operaciones";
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

        for (int rowIndex = FILA_INICIO_DATOS; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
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

    private CellStyle buildNumberStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
        return style;
    }

    private CellStyle buildMoneyStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setDataFormat(workbook.createDataFormat().getFormat("\"Q\" #,##0.00"));
        return style;
    }

    private CellStyle buildDateStyle(Workbook workbook, CreationHelper creationHelper) {
        CellStyle style = buildTextStyle(workbook);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setDataFormat(creationHelper.createDataFormat().getFormat("yyyy-mm-dd"));
        return style;
    }

    private void createCell(Row row, int index, String value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, int value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, long value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int index, double value, CellStyle style) {
        Cell cell = row.createCell(index);
        cell.setCellValue(value);
        cell.setCellStyle(style);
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
