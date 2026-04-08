package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.Clinica;
import com.medident.medident.model.InventarioEnfermeriaItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.InventarioEnfermeriaItemRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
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
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping({"/medicamentos/enfermeria", "/inventario/enfermeria"})
public class InventarioEnfermeriaController {

    private static final String SHEET_IMPORT = "medicamentos_import";
    private static final String FILE_IMPORT_ENFERMERIA = "import_enfermeria.xlsx";
    private static final String FILE_EXPORT_ENFERMERIA = "inventario_enfermeria.xlsx";
    private static final String FILE_NO_IMPORTADOS = "items_no_importados_enfermeria.xlsx";
    private static final String SESSION_NO_IMPORTADOS = "enfermeria_no_importados";

    private final InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProveedorRepository proveedorRepository;
    private final AlertaStockDescartadaRepository alertaStockDescartadaRepository;

    public InventarioEnfermeriaController(InventarioEnfermeriaItemRepository inventarioEnfermeriaItemRepository,
                                          MedicamentoRepository medicamentoRepository,
                                          UsuarioRepository usuarioRepository,
                                          ProveedorRepository proveedorRepository,
                                          AlertaStockDescartadaRepository alertaStockDescartadaRepository) {
        this.inventarioEnfermeriaItemRepository = inventarioEnfermeriaItemRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.proveedorRepository = proveedorRepository;
        this.alertaStockDescartadaRepository = alertaStockDescartadaRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String buscar,
                         Model model,
                         @AuthenticationPrincipal UserDetails userDetails,
                         HttpSession session) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        List<InventarioEnfermeriaItem> itemsBase;
        if (buscar != null && !buscar.isBlank()) {
            itemsBase = inventarioEnfermeriaItemRepository.buscar(buscar.trim());
        } else {
            itemsBase = inventarioEnfermeriaItemRepository.findAllConMedicamento();
        }

        List<InventarioEnfermeriaItem> items = itemsBase.stream()
                .filter(Objects::nonNull)
                .filter(it -> it.getMedicamento() != null)
                .filter(it -> it.getMedicamento().getClinica() != null)
                .filter(it -> Objects.equals(it.getMedicamento().getClinica().getId(), clinicaId))
                .collect(Collectors.toList());

        @SuppressWarnings("unchecked")
        List<NoImportadoDto> noImportados = (List<NoImportadoDto>) session.getAttribute(SESSION_NO_IMPORTADOS);

        model.addAttribute("items", items);
        model.addAttribute("buscar", buscar != null ? buscar : "");
        model.addAttribute("tituloFarmacia", "Inventario de Enfermería");
        model.addAttribute("tipoFarmacia", TipoFarmacia.INTERNA);
        model.addAttribute("hasNoImportados", noImportados != null && !noImportados.isEmpty());
        model.addAttribute("noImportadosCount", noImportados != null ? noImportados.size() : 0);

        return "medicamentos/enfermeria";
    }

    @GetMapping("/template-excel")
    public ResponseEntity<byte[]> descargarPlantillaExcel(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        List<Medicamento> medicamentosInterna = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, TipoFarmacia.INTERNA);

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
            titleRow.createCell(0).setCellValue("Plantilla de Importación - Inventario de Enfermería");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Basada en farmacia interna. Edita la columna 'Stock Actual' con la cantidad a trasladar o sustituir en enfermería.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));

            Row header = sheet.createRow(3);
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

            int rowIndex = 4;
            for (Medicamento m : medicamentosInterna) {
                Row row = sheet.createRow(rowIndex++);

                createCell(row, 0, safe(m.getNombre()), textStyle);
                createCell(row, 1, safe(m.getPresentacion()), textStyle);
                createCell(row, 2, 0, numberStyle);
                createCell(row, 3, m.getStockMinimo() != null ? m.getStockMinimo() : 0, numberStyle);
                createCell(row, 4, m.getCosto() != null ? m.getCosto().doubleValue() : 0d, moneyStyle);
                createCell(row, 5, m.getPrecioVenta() != null ? m.getPrecioVenta().doubleValue() : 0d, moneyStyle);
                createCell(row, 6, m.getPorcentajeGanancia() != null ? m.getPorcentajeGanancia().doubleValue() : 0d, numberStyle);
                createCell(row, 7, safe(m.getLote()), textStyle);

                Cell dateCell = row.createCell(8);
                if (m.getFechaVencimiento() != null) {
                    dateCell.setCellValue(java.sql.Date.valueOf(m.getFechaVencimiento()));
                    dateCell.setCellStyle(dateStyle);
                } else {
                    dateCell.setCellValue("");
                    dateCell.setCellStyle(textStyle);
                }

                createCell(row, 9, m.isActivo() ? "SI" : "NO", textStyle);
                createCell(row, 10, m.getProveedor() != null && m.getProveedor().getId() != null ? m.getProveedor().getId() : null, textStyle);
                createCell(row, 11, m.getProveedor() != null ? safe(m.getProveedor().getNombre()) : "", textStyle);
            }

            for (int i = 0; i <= 11; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_IMPORT_ENFERMERIA)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar la plantilla de enfermería: " + e.getMessage(), e);
        }
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportarExcel(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        List<InventarioEnfermeriaItem> items = inventarioEnfermeriaItemRepository.findAllConMedicamento().stream()
                .filter(Objects::nonNull)
                .filter(it -> it.getMedicamento() != null)
                .filter(it -> it.getMedicamento().getClinica() != null)
                .filter(it -> Objects.equals(it.getMedicamento().getClinica().getId(), clinicaId))
                .collect(Collectors.toList());

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("inventario_enfermeria");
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
            titleRow.createCell(0).setCellValue("Exportación de Inventario - Enfermería");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Clínica: " + usuario.getClinica().getNombre() + " | Fecha: " + LocalDate.now());
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 12));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 12));

            Row header = sheet.createRow(3);
            String[] headers = {
                    "Nombre",
                    "Presentación",
                    "Stock Enfermería",
                    "Disponible en Interna",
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

            int rowIndex = 4;
            for (InventarioEnfermeriaItem item : items) {
                Medicamento m = item.getMedicamento();
                Row row = sheet.createRow(rowIndex++);

                createCell(row, 0, safe(m.getNombre()), textStyle);
                createCell(row, 1, safe(m.getPresentacion()), textStyle);
                createCell(row, 2, item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0, numberStyle);
                createCell(row, 3, m.getStockActual() != null ? m.getStockActual() : 0, numberStyle);
                createCell(row, 4, m.getStockMinimo() != null ? m.getStockMinimo() : 0, numberStyle);
                createCell(row, 5, m.getCosto() != null ? m.getCosto().doubleValue() : 0d, moneyStyle);
                createCell(row, 6, m.getPrecioVenta() != null ? m.getPrecioVenta().doubleValue() : 0d, moneyStyle);
                createCell(row, 7, m.getPorcentajeGanancia() != null ? m.getPorcentajeGanancia().doubleValue() : 0d, numberStyle);
                createCell(row, 8, safe(m.getLote()), textStyle);

                Cell dateCell = row.createCell(9);
                if (m.getFechaVencimiento() != null) {
                    dateCell.setCellValue(java.sql.Date.valueOf(m.getFechaVencimiento()));
                    dateCell.setCellStyle(dateStyle);
                } else {
                    dateCell.setCellValue("");
                    dateCell.setCellStyle(textStyle);
                }

                createCell(row, 10, m.isActivo() ? "SI" : "NO", textStyle);
                createCell(row, 11, m.getProveedor() != null && m.getProveedor().getId() != null ? m.getProveedor().getId() : null, textStyle);
                createCell(row, 12, m.getProveedor() != null ? safe(m.getProveedor().getNombre()) : "", textStyle);
            }

            for (int i = 0; i <= 12; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 19000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_EXPORT_ENFERMERIA)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo exportar el Excel de enfermería: " + e.getMessage(), e);
        }
    }

    @GetMapping("/no-importados-excel")
    public ResponseEntity<byte[]> descargarNoImportados(HttpSession session) {
        @SuppressWarnings("unchecked")
        List<NoImportadoDto> noImportados = (List<NoImportadoDto>) session.getAttribute(SESSION_NO_IMPORTADOS);

        if (noImportados == null || noImportados.isEmpty()) {
            throw new RuntimeException("No hay items no importados para descargar.");
        }

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("no_importados");

            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);

            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(24);
            titleRow.createCell(0).setCellValue("Items no importados - Enfermería");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Medicamentos no importados o con incidencias durante la comparación con farmacia interna.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));

            Row header = sheet.createRow(3);
            String[] headers = {"Fila", "Nombre", "Presentación", "Cantidad solicitada", "Motivo"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 4;
            for (NoImportadoDto dto : noImportados) {
                Row row = sheet.createRow(rowIndex++);
                createCell(row, 0, dto.fila, numberStyle);
                createCell(row, 1, safe(dto.nombre), textStyle);
                createCell(row, 2, safe(dto.presentacion), textStyle);
                createCell(row, 3, dto.cantidad != null ? dto.cantidad : 0, numberStyle);
                createCell(row, 4, safe(dto.motivo), textStyle);
            }

            for (int i = 0; i <= 4; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 20000));
            }

            workbook.write(baos);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_NO_IMPORTADOS)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());

        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar el Excel de no importados: " + e.getMessage(), e);
        }
    }

    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("file") MultipartFile file,
                                @RequestParam(name = "modoImportacion", defaultValue = "SUMAR") String modoImportacion,
                                @AuthenticationPrincipal UserDetails userDetails,
                                RedirectAttributes ra,
                                HttpSession session) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("msgError", "Selecciona un archivo Excel válido.");
            return redirectEnfermeria();
        }

        String originalName = safe(file.getOriginalFilename());
        if (!originalName.toLowerCase().endsWith(".xlsx")) {
            ra.addFlashAttribute("msgError", "El archivo debe ser .xlsx");
            return redirectEnfermeria();
        }

        if (!originalName.equalsIgnoreCase(FILE_IMPORT_ENFERMERIA)) {
            ra.addFlashAttribute("msgError", "Archivo incorrecto. Debes usar exactamente: " + FILE_IMPORT_ENFERMERIA);
            return redirectEnfermeria();
        }

        ModoImportacion modo;
        try {
            modo = ModoImportacion.from(modoImportacion);
        } catch (Exception e) {
            ra.addFlashAttribute("msgError", "Modo de importación inválido.");
            return redirectEnfermeria();
        }

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Clinica clinica = usuario.getClinica();

        if (clinica == null || clinica.getId() == null) {
            ra.addFlashAttribute("msgError", "El usuario autenticado no tiene clínica asignada.");
            return redirectEnfermeria();
        }

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {

            List<MedicamentoImportDto> items = leerExcel(workbook);
            List<NoImportadoDto> noImportados = new ArrayList<>();

            int creados = 0;
            int actualizados = 0;
            int ignorados = 0;

            for (MedicamentoImportDto dto : items) {
                String nombreRaw = safe(dto.nombre);
                if (nombreRaw.isBlank()) {
                    ignorados++;
                    continue;
                }

                Integer cantidadSolicitada = dto.stockActual;

                if (modo == ModoImportacion.SUMAR) {
                    if (cantidadSolicitada == null || cantidadSolicitada <= 0) {
                        ignorados++;
                        continue;
                    }
                } else {
                    if (cantidadSolicitada == null || cantidadSolicitada < 0) {
                        ignorados++;
                        continue;
                    }
                }

                String nombre = normalize(nombreRaw);
                String presentacion = normalizeNullable(dto.presentacion);

                Optional<Medicamento> opt = medicamentoRepository.findForImport(
                        clinica.getId(),
                        TipoFarmacia.INTERNA,
                        nombre,
                        presentacion
                );

                if (opt.isEmpty()) {
                    noImportados.add(new NoImportadoDto(dto.rowNumber, dto.nombre, dto.presentacion, cantidadSolicitada,
                            "No se encontró el medicamento en farmacia interna."));
                    continue;
                }

                Medicamento medicamento = opt.get();
                int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;

                InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByMedicamento_Id(medicamento.getId())
                        .orElse(null);

                if (modo == ModoImportacion.SUMAR) {
                    int cantidadMover = cantidadSolicitada;

                    if (cantidadMover > stockInterna) {
                        noImportados.add(new NoImportadoDto(dto.rowNumber, dto.nombre, dto.presentacion, cantidadMover,
                                "Stock insuficiente en farmacia interna. Disponible: " + stockInterna));
                        continue;
                    }

                    if (item == null) {
                        item = new InventarioEnfermeriaItem(medicamento, cantidadMover);
                        creados++;
                    } else {
                        int stockEnfermeriaActual = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
                        item.setStockEnfermeria(stockEnfermeriaActual + cantidadMover);
                        actualizados++;
                    }

                    if (item.getId() == null) {
                        item.setStockEnfermeria(cantidadMover);
                    }

                    medicamento.setStockActual(stockInterna - cantidadMover);

                    inventarioEnfermeriaItemRepository.save(item);
                    medicamentoRepository.save(medicamento);
                    limpiarDescarteEnfermeriaSiYaNoHayAlerta(medicamento, item);
                    limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);
                    continue;
                }

                int nuevoStockEnfermeria = cantidadSolicitada;
                int stockActualEnfermeria = item != null && item.getStockEnfermeria() != null
                        ? item.getStockEnfermeria()
                        : 0;

                int diferencia = nuevoStockEnfermeria - stockActualEnfermeria;

                if (diferencia > 0 && diferencia > stockInterna) {
                    noImportados.add(new NoImportadoDto(dto.rowNumber, dto.nombre, dto.presentacion, cantidadSolicitada,
                            "Stock insuficiente en farmacia interna para sustituir. Disponible: " + stockInterna));
                    continue;
                }

                if (item == null) {
                    item = new InventarioEnfermeriaItem(medicamento, nuevoStockEnfermeria);
                    creados++;
                } else {
                    item.setStockEnfermeria(nuevoStockEnfermeria);
                    actualizados++;
                }

                if (diferencia > 0) {
                    medicamento.setStockActual(stockInterna - diferencia);
                } else if (diferencia < 0) {
                    medicamento.setStockActual(stockInterna + Math.abs(diferencia));
                }

                inventarioEnfermeriaItemRepository.save(item);
                medicamentoRepository.save(medicamento);
                limpiarDescarteEnfermeriaSiYaNoHayAlerta(medicamento, item);
                limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);
            }

            session.setAttribute(SESSION_NO_IMPORTADOS, noImportados);

            String mensaje = "Importación completada en modo "
                    + (modo == ModoImportacion.SUMAR ? "Agregar stock" : "Sustituir stock")
                    + ". Creados: " + creados
                    + " | Actualizados: " + actualizados
                    + " | Ignorados: " + ignorados
                    + " | No importados: " + noImportados.size();

            if (!noImportados.isEmpty()) {
                mensaje += ". Puedes descargar el Excel de incidencias.";
            }

            ra.addFlashAttribute("msgOk", mensaje);
            return redirectEnfermeria();

        } catch (Exception e) {
            ra.addFlashAttribute("msgError", "No se pudo importar el Excel de enfermería: " + e.getMessage());
            return redirectEnfermeria();
        }
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model,
                        @AuthenticationPrincipal UserDetails userDetails) {
        Long clinicaId = obtenerClinicaIdDesdeUserDetails(userDetails);

        model.addAttribute("medicamento", new Medicamento());
        model.addAttribute("proveedores", proveedorRepository.findAll());
        model.addAttribute("tipoFarmacia", TipoFarmacia.INTERNA);
        model.addAttribute("tituloFarmacia", "Inventario de Enfermería");
        model.addAttribute("clinicaId", clinicaId);

        return "medicamentos/enfermeria-nuevo";
    }

    @PostMapping("/agregar")
    public String agregar(@RequestParam Long medicamentoId,
                          @RequestParam Integer cantidadMover,
                          RedirectAttributes ra,
                          @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        Medicamento medicamento = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.INTERNA)
                .orElse(null);

        if (medicamento == null || medicamento.getClinica() == null || !Objects.equals(medicamento.getClinica().getId(), clinicaId)) {
            ra.addFlashAttribute("msgError", "El medicamento seleccionado no pertenece a farmacia interna.");
            return redirectEnfermeria();
        }

        int cantidad = cantidadMover != null ? cantidadMover : 0;
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;

        if (cantidad <= 0) {
            ra.addFlashAttribute("msgError", "La cantidad a mover debe ser mayor a 0.");
            return redirectEnfermeria();
        }

        if (cantidad > stockInterna) {
            ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para realizar el traslado.");
            return redirectEnfermeria();
        }

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByMedicamento_Id(medicamentoId).orElse(null);
        if (item == null) {
            item = new InventarioEnfermeriaItem(medicamento, cantidad);
        } else {
            int actual = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
            item.setStockEnfermeria(actual + cantidad);
        }

        medicamento.setStockActual(stockInterna - cantidad);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.save(item);

        limpiarDescarteEnfermeriaSiYaNoHayAlerta(medicamento, item);
        limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);

        ra.addFlashAttribute("msgOk", "Item agregado a enfermería y stock trasladado correctamente.");
        return redirectEnfermeria();
    }

    @PostMapping("/{id}/sumar")
    public String sumarStock(@PathVariable Long id,
                             @RequestParam Integer cantidadAgregar,
                             RedirectAttributes ra,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id).orElse(null);

        if (item == null || item.getMedicamento() == null || item.getMedicamento().getClinica() == null ||
                !Objects.equals(item.getMedicamento().getClinica().getId(), clinicaId)) {
            ra.addFlashAttribute("msgError", "No se encontró el item de enfermería.");
            return redirectEnfermeria();
        }

        int cantidad = cantidadAgregar != null ? cantidadAgregar : 0;
        if (cantidad <= 0) {
            ra.addFlashAttribute("msgError", "La cantidad a agregar debe ser mayor a 0.");
            return redirectEnfermeria();
        }

        Medicamento medicamento = item.getMedicamento();
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        if (cantidad > stockInterna) {
            ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para trasladar esa cantidad.");
            return redirectEnfermeria();
        }

        medicamento.setStockActual(stockInterna - cantidad);
        item.setStockEnfermeria(stockEnfermeria + cantidad);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.save(item);

        limpiarDescarteEnfermeriaSiYaNoHayAlerta(medicamento, item);
        limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);

        ra.addFlashAttribute("msgOk", "Se agregaron unidades al inventario de enfermería.");
        return redirectEnfermeria();
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id,
                             @RequestParam Integer stockEnfermeria,
                             RedirectAttributes ra,
                             @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id).orElse(null);

        if (item == null || item.getMedicamento() == null || item.getMedicamento().getClinica() == null ||
                !Objects.equals(item.getMedicamento().getClinica().getId(), clinicaId)) {
            ra.addFlashAttribute("msgError", "No se encontró el item de enfermería.");
            return redirectEnfermeria();
        }

        int nuevoStockEnfermeria = stockEnfermeria != null ? stockEnfermeria : 0;
        if (nuevoStockEnfermeria < 0) {
            ra.addFlashAttribute("msgError", "La cantidad de enfermería no puede ser negativa.");
            return redirectEnfermeria();
        }

        Medicamento medicamento = item.getMedicamento();

        int stockActualEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;

        int diferencia = nuevoStockEnfermeria - stockActualEnfermeria;

        if (diferencia > 0) {
            if (diferencia > stockInterna) {
                ra.addFlashAttribute("msgError", "No hay suficiente stock en farmacia interna para aumentar esa cantidad en enfermería.");
                return redirectEnfermeria();
            }
            medicamento.setStockActual(stockInterna - diferencia);
        } else if (diferencia < 0) {
            medicamento.setStockActual(stockInterna + Math.abs(diferencia));
        }

        item.setStockEnfermeria(nuevoStockEnfermeria);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.save(item);

        limpiarDescarteEnfermeriaSiYaNoHayAlerta(medicamento, item);
        limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);

        ra.addFlashAttribute("msgOk", "Inventario de enfermería actualizado correctamente.");
        return redirectEnfermeria();
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
                           RedirectAttributes ra,
                           @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = obtenerClinicaId(usuario);

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByIdConMedicamento(id).orElse(null);

        if (item == null || item.getMedicamento() == null || item.getMedicamento().getClinica() == null ||
                !Objects.equals(item.getMedicamento().getClinica().getId(), clinicaId)) {
            ra.addFlashAttribute("msgError", "No se encontró el item para eliminar.");
            return redirectEnfermeria();
        }

        Medicamento medicamento = item.getMedicamento();
        int stockInterna = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        medicamento.setStockActual(stockInterna + stockEnfermeria);

        medicamentoRepository.save(medicamento);
        inventarioEnfermeriaItemRepository.delete(item);

        limpiarDescarteEnfermeria(medicamento.getId());
        limpiarDescarteFarmaciaSiYaNoHayAlerta(medicamento);

        ra.addFlashAttribute("msgOk", "Item eliminado de enfermería y stock devuelto a farmacia interna.");
        return redirectEnfermeria();
    }

    @PostMapping("/alertas/{medicamentoId}/descartar")
    public String descartarAlerta(@PathVariable Long medicamentoId,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  HttpServletRequest request,
                                  RedirectAttributes ra) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("msgError", "No es posible esta accion sin Administrador.");
            return redirectBackOrEnfermeria(request);
        }
        Long clinicaId = obtenerClinicaId(usuario);

        Medicamento medicamento = medicamentoRepository.findByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.INTERNA)
                .orElse(null);

        if (medicamento == null || medicamento.getClinica() == null || !Objects.equals(medicamento.getClinica().getId(), clinicaId)) {
            ra.addFlashAttribute("msgError", "No se encontró el medicamento de enfermería.");
            return redirectBackOrEnfermeria(request);
        }

        InventarioEnfermeriaItem item = inventarioEnfermeriaItemRepository.findByMedicamento_Id(medicamentoId).orElse(null);
        if (item == null) {
            limpiarDescarteEnfermeria(medicamentoId);
            ra.addFlashAttribute("msgError", "Ese medicamento ya no existe en el inventario de enfermería.");
            return redirectBackOrEnfermeria(request);
        }

        if (!tieneAlertaEnfermeria(medicamento, item)) {
            limpiarDescarteEnfermeria(medicamentoId);
            ra.addFlashAttribute("msgError", "Ese item ya no tiene una alerta activa.");
            return redirectBackOrEnfermeria(request);
        }

        String alertaKey = AlertaStockDescartada.buildAlertaKey(
                AlertaStockDescartada.InventarioOrigen.ENFERMERIA,
                medicamentoId
        );

        AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                .orElseGet(AlertaStockDescartada::new);

        alerta.setAlertaKey(alertaKey);
        alerta.setInventarioOrigen(AlertaStockDescartada.InventarioOrigen.ENFERMERIA);
        alerta.setReferenciaId(medicamentoId);
        alerta.setUsuario(usuario);
        alerta.setNombreItemSnapshot(medicamento.getNombre());
        alerta.setPresentacionSnapshot(medicamento.getPresentacion());
        alerta.setStockActualSnapshot(item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0);
        alerta.setStockMinimoSnapshot(medicamento.getStockMinimo() != null ? medicamento.getStockMinimo() : 0);

        alertaStockDescartadaRepository.save(alerta);

        ra.addFlashAttribute("msgOk", "Alerta de enfermería descartada correctamente.");
        return redirectBackOrEnfermeria(request);
    }

    @PostMapping("/alertas/descartar-todas")
    public String descartarTodasLasAlertas(@AuthenticationPrincipal UserDetails userDetails,
                                           HttpServletRequest request,
                                           RedirectAttributes ra) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        if (usuario == null || !usuario.esAdmin()) {
            ra.addFlashAttribute("msgError", "No es posible esta accion sin Administrador.");
            return redirectBackOrEnfermeria(request);
        }
        Long clinicaId = obtenerClinicaId(usuario);

        List<InventarioEnfermeriaItem> items = inventarioEnfermeriaItemRepository.findAllConMedicamento().stream()
                .filter(Objects::nonNull)
                .filter(it -> it.getMedicamento() != null)
                .filter(it -> it.getMedicamento().getClinica() != null)
                .filter(it -> Objects.equals(it.getMedicamento().getClinica().getId(), clinicaId))
                .filter(it -> tieneAlertaEnfermeria(it.getMedicamento(), it))
                .toList();

        int descartadas = 0;

        for (InventarioEnfermeriaItem item : items) {
            Medicamento medicamento = item.getMedicamento();
            if (medicamento == null || medicamento.getId() == null) {
                continue;
            }

            String alertaKey = AlertaStockDescartada.buildAlertaKey(
                    AlertaStockDescartada.InventarioOrigen.ENFERMERIA,
                    medicamento.getId()
            );

            AlertaStockDescartada alerta = alertaStockDescartadaRepository.findByAlertaKey(alertaKey)
                    .orElseGet(AlertaStockDescartada::new);

            alerta.setAlertaKey(alertaKey);
            alerta.setInventarioOrigen(AlertaStockDescartada.InventarioOrigen.ENFERMERIA);
            alerta.setReferenciaId(medicamento.getId());
            alerta.setUsuario(usuario);
            alerta.setNombreItemSnapshot(medicamento.getNombre());
            alerta.setPresentacionSnapshot(medicamento.getPresentacion());
            alerta.setStockActualSnapshot(item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0);
            alerta.setStockMinimoSnapshot(medicamento.getStockMinimo() != null ? medicamento.getStockMinimo() : 0);

            alertaStockDescartadaRepository.save(alerta);
            descartadas++;
        }

        ra.addFlashAttribute("msgOk", "Se descartaron " + descartadas + " alertas de enfermería.");
        return redirectBackOrEnfermeria(request);
    }

    @GetMapping("/suggest")
    @ResponseBody
    public List<SugerenciaMedicamento> sugerir(@RequestParam("q") String q,
                                               @AuthenticationPrincipal UserDetails userDetails) {
        Long clinicaId = obtenerClinicaIdDesdeUserDetails(userDetails);

        if (q == null || q.trim().length() < 2) {
            return Collections.emptyList();
        }

        return medicamentoRepository.buscarEnInventario(clinicaId, TipoFarmacia.INTERNA, q.trim())
                .stream()
                .map(m -> new SugerenciaMedicamento(
                        m.getId(),
                        safe(m.getNombre()),
                        safe(m.getPresentacion()),
                        m.getStockActual() != null ? m.getStockActual() : 0
                ))
                .collect(Collectors.toList());
    }

    private Usuario obtenerUsuarioAutenticado(UserDetails userDetails) {
        if (userDetails == null) {
            throw new RuntimeException("No hay usuario autenticado.");
        }

        return usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado."));
    }

    private Long obtenerClinicaIdDesdeUserDetails(UserDetails userDetails) {
        return obtenerClinicaId(obtenerUsuarioAutenticado(userDetails));
    }

    private Long obtenerClinicaId(Usuario usuario) {
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new RuntimeException("El usuario autenticado no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
    }

    private boolean tieneAlertaEnfermeria(Medicamento medicamento, InventarioEnfermeriaItem item) {
        if (medicamento == null || item == null) {
            return false;
        }

        int stockMinimo = medicamento.getStockMinimo() != null ? medicamento.getStockMinimo() : 0;
        int stockEnfermeria = item.getStockEnfermeria() != null ? item.getStockEnfermeria() : 0;

        return stockMinimo > 0 && stockEnfermeria <= stockMinimo;
    }

    private void limpiarDescarteEnfermeriaSiYaNoHayAlerta(Medicamento medicamento, InventarioEnfermeriaItem item) {
        if (medicamento == null || medicamento.getId() == null || item == null) {
            return;
        }

        if (!tieneAlertaEnfermeria(medicamento, item)) {
            limpiarDescarteEnfermeria(medicamento.getId());
        }
    }

    private void limpiarDescarteEnfermeria(Long medicamentoId) {
        String alertaKey = AlertaStockDescartada.buildAlertaKey(
                AlertaStockDescartada.InventarioOrigen.ENFERMERIA,
                medicamentoId
        );
        alertaStockDescartadaRepository.deleteByAlertaKey(alertaKey);
    }

    private void limpiarDescarteFarmaciaSiYaNoHayAlerta(Medicamento medicamento) {
        if (medicamento == null || medicamento.getId() == null || medicamento.getTipoFarmacia() == null) {
            return;
        }

        int stockActual = medicamento.getStockActual() != null ? medicamento.getStockActual() : 0;
        int stockMinimo = medicamento.getStockMinimo() != null ? medicamento.getStockMinimo() : 0;

        if (stockActual > stockMinimo || stockMinimo <= 0 || !medicamento.isActivo()) {
            AlertaStockDescartada.InventarioOrigen origen =
                    medicamento.getTipoFarmacia() == TipoFarmacia.INTERNA
                            ? AlertaStockDescartada.InventarioOrigen.FARMACIA_INTERNA
                            : AlertaStockDescartada.InventarioOrigen.FARMACIA_PUBLICO;

            String alertaKey = AlertaStockDescartada.buildAlertaKey(origen, medicamento.getId());
            alertaStockDescartadaRepository.deleteByAlertaKey(alertaKey);
        }
    }

    private String redirectEnfermeria() {
        return "redirect:/medicamentos/enfermeria";
    }

    private String redirectBackOrEnfermeria(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        return redirectEnfermeria();
    }

    private List<MedicamentoImportDto> leerExcel(Workbook workbook) {
        Sheet sheet = workbook.getSheet(SHEET_IMPORT);
        if (sheet == null) {
            throw new RuntimeException("La hoja requerida es '" + SHEET_IMPORT + "'.");
        }

        int headerRowIndex = 3;
        Row headerRow = sheet.getRow(headerRowIndex);
        if (headerRow == null) {
            throw new RuntimeException("No se encontró la fila de encabezados.");
        }

        Map<String, Integer> index = mapHeaderIndexes(headerRow);

        String[] requiredHeaders = {
                "nombre", "presentacion", "stock actual", "stock minimo", "costo", "precio venta",
                "% ganancia", "lote", "fecha vencimiento", "activo", "proveedor id", "proveedor nombre"
        };

        for (String h : requiredHeaders) {
            if (!index.containsKey(h)) {
                throw new RuntimeException("Falta la columna requerida: " + h);
            }
        }

        DataFormatter fmt = new DataFormatter();
        List<MedicamentoImportDto> out = new ArrayList<>();

        for (int r = headerRowIndex + 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            MedicamentoImportDto dto = new MedicamentoImportDto();
            dto.rowNumber = r + 1;
            dto.nombre = readString(row, index.get("nombre"), fmt);
            dto.presentacion = readString(row, index.get("presentacion"), fmt);
            dto.stockActual = readInteger(row, index.get("stock actual"), fmt);
            dto.stockMinimo = readInteger(row, index.get("stock minimo"), fmt);
            dto.costo = readBigDecimal(row, index.get("costo"), fmt);
            dto.precioVenta = readBigDecimal(row, index.get("precio venta"), fmt);
            dto.porcentajeGanancia = readBigDecimal(row, index.get("% ganancia"), fmt);
            dto.lote = readString(row, index.get("lote"), fmt);
            dto.fechaVencimiento = readDateIso(row, index.get("fecha vencimiento"), fmt);
            dto.activo = readBooleanFlexible(row, index.get("activo"), fmt);
            dto.proveedorId = readLong(row, index.get("proveedor id"), fmt);

            if (safe(dto.nombre).isBlank()
                    && dto.stockActual == null
                    && safe(dto.presentacion).isBlank()
                    && safe(dto.lote).isBlank()) {
                continue;
            }

            out.add(dto);
        }

        return out;
    }

    private Map<String, Integer> mapHeaderIndexes(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();
        DataFormatter fmt = new DataFormatter();

        for (Cell cell : headerRow) {
            String key = normalizeHeader(fmt.formatCellValue(cell));
            if (!key.isBlank()) {
                map.put(key, cell.getColumnIndex());
            }
        }

        return map;
    }

    private String normalizeHeader(String s) {
        if (s == null) return "";
        String normalized = Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.replaceAll("\\s+", " ");
    }

    private String normalize(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private String normalizeNullable(String s) {
        String n = normalize(s);
        return n.isBlank() ? null : n;
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private String readString(Row row, Integer col, DataFormatter fmt) {
        if (col == null) return null;
        Cell cell = row.getCell(col);
        if (cell == null) return null;
        String value = fmt.formatCellValue(cell);
        return value != null ? value.trim() : null;
    }

    private Integer readInteger(Row row, Integer col, DataFormatter fmt) {
        String s = readString(row, col, fmt);
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replace(",", "")).intValue();
        } catch (Exception e) {
            throw new RuntimeException("Número entero inválido: " + s);
        }
    }

    private Long readLong(Row row, Integer col, DataFormatter fmt) {
        String s = readString(row, col, fmt);
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replace(",", "")).longValue();
        } catch (Exception e) {
            throw new RuntimeException("Número inválido: " + s);
        }
    }

    private BigDecimal readBigDecimal(Row row, Integer col, DataFormatter fmt) {
        String s = readString(row, col, fmt);
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replace(",", ""));
        } catch (Exception e) {
            throw new RuntimeException("Decimal inválido: " + s);
        }
    }

    private Boolean readBooleanFlexible(Row row, Integer col, DataFormatter fmt) {
        String s = readString(row, col, fmt);
        if (s == null || s.isBlank()) return null;

        String v = s.trim().toLowerCase(Locale.ROOT);
        if (v.equals("si") || v.equals("sí") || v.equals("true") || v.equals("1")) return true;
        if (v.equals("no") || v.equals("false") || v.equals("0")) return false;

        throw new RuntimeException("Valor booleano inválido: " + s + ". Usa SI/NO.");
    }

    private String readDateIso(Row row, Integer col, DataFormatter fmt) {
        if (col == null) return null;
        Cell cell = row.getCell(col);
        if (cell == null) return null;

        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            LocalDate date = cell.getLocalDateTimeCellValue().toLocalDate();
            return date.toString();
        }

        String s = fmt.formatCellValue(cell);
        if (s == null || s.isBlank()) return null;

        try {
            return LocalDate.parse(s.trim()).toString();
        } catch (DateTimeParseException e) {
            throw new RuntimeException("Fecha inválida: " + s + ". Usa formato YYYY-MM-DD.");
        }
    }

    private CellStyle buildTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setFontHeightInPoints((short) 14);

        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle buildSubtitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle buildHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        return style;
    }

    private CellStyle buildTextStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle buildNumberStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setDataFormat(workbook.createDataFormat().getFormat("0"));
        return style;
    }

    private CellStyle buildMoneyStyle(Workbook workbook) {
        CellStyle style = buildTextStyle(workbook);
        style.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        return style;
    }

    private CellStyle buildDateStyle(Workbook workbook, CreationHelper creationHelper) {
        CellStyle style = buildTextStyle(workbook);
        style.setDataFormat(creationHelper.createDataFormat().getFormat("yyyy-mm-dd"));
        return style;
    }

    private void createCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int col, Integer value, CellStyle style) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value);
        } else {
            cell.setCellValue("");
        }
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int col, Long value, CellStyle style) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value);
        } else {
            cell.setCellValue("");
        }
        cell.setCellStyle(style);
    }

    private void createCell(Row row, int col, double value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    public static class SugerenciaMedicamento {
        private final Long id;
        private final String nombre;
        private final String presentacion;
        private final Integer stockActual;

        public SugerenciaMedicamento(Long id, String nombre, String presentacion, Integer stockActual) {
            this.id = id;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.stockActual = stockActual;
        }

        public Long getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPresentacion() {
            return presentacion;
        }

        public Integer getStockActual() {
            return stockActual;
        }
    }

    private enum ModoImportacion {
        SUMAR,
        SUSTITUIR;

        public static ModoImportacion from(String value) {
            if (value == null || value.isBlank()) {
                return SUMAR;
            }
            return ModoImportacion.valueOf(value.trim().toUpperCase(Locale.ROOT));
        }
    }

    private static class MedicamentoImportDto {
        private int rowNumber;
        private String nombre;
        private String presentacion;
        private Integer stockActual;
        private Integer stockMinimo;
        private BigDecimal costo;
        private BigDecimal precioVenta;
        private BigDecimal porcentajeGanancia;
        private String lote;
        private String fechaVencimiento;
        private Boolean activo;
        private Long proveedorId;
    }

    private static class NoImportadoDto {
        private final int fila;
        private final String nombre;
        private final String presentacion;
        private final Integer cantidad;
        private final String motivo;

        public NoImportadoDto(int fila, String nombre, String presentacion, Integer cantidad, String motivo) {
            this.fila = fila;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.cantidad = cantidad;
            this.motivo = motivo;
        }
    }
}
