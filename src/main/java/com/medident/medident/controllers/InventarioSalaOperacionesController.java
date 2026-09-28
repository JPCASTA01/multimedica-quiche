package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.MedicamentoRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InventarioPadreHijoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/inventario/sala-operaciones")
public class InventarioSalaOperacionesController {

    private static final String SHEET_IMPORT = "medicamentos_import";
    private static final String FILE_SALA_OPERACIONES = "plantilla_sala_operaciones.xlsx";
    private static final String FILE_NO_IMPORTADOS = "items_no_importados_sala_operaciones.xlsx";
    private static final String SESSION_NO_IMPORTADOS = "sala_operaciones_no_importados";
    private static final int INVENTORY_PAGE_SIZE = 20;

    private static final int FILA_HEADER = 3;
    private static final int FILA_EJEMPLO = 4;
    private static final int FILA_INICIO_DATOS = 5;

    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final ProveedorRepository proveedorRepository;
    private final AlertaStockDescartadaRepository alertaStockDescartadaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final InventarioPadreHijoService inventarioPadreHijoService;

    public InventarioSalaOperacionesController(
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            ProveedorRepository proveedorRepository,
            AlertaStockDescartadaRepository alertaStockDescartadaRepository,
            UsuarioRepository usuarioRepository,
            MedicamentoRepository medicamentoRepository,
            InventarioPadreHijoService inventarioPadreHijoService
    ) {
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.proveedorRepository = proveedorRepository;
        this.alertaStockDescartadaRepository = alertaStockDescartadaRepository;
        this.usuarioRepository = usuarioRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.inventarioPadreHijoService = inventarioPadreHijoService;
    }

    public enum ImportMode { REPLACE, ADD }

    @GetMapping
    public String listar(@RequestParam(value = "q", required = false) String q,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "20") int size,
                         Model model,
                         HttpSession session,
                         @AuthenticationPrincipal UserDetails userDetails) {

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario != null && usuario.getClinica() != null ? usuario.getClinica().getId() : null;
        int currentPage = Math.max(1, page);
        int pageSize = INVENTORY_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<InventarioSalaOperaciones> itemsPage = q != null && !q.isBlank()
                ? inventarioSalaOperacionesRepository.buscarEnInventarioPorClinica(clinicaId, q.trim(), pageable)
                : inventarioSalaOperacionesRepository.findAllByClinicaId(clinicaId, pageable);
        if (currentPage > Math.max(1, itemsPage.getTotalPages())) {
            currentPage = Math.max(1, itemsPage.getTotalPages());
            Pageable lastPage = PageRequest.of(currentPage - 1, pageSize, pageable.getSort());
            itemsPage = q != null && !q.isBlank()
                    ? inventarioSalaOperacionesRepository.buscarEnInventarioPorClinica(clinicaId, q.trim(), lastPage)
                    : inventarioSalaOperacionesRepository.findAllByClinicaId(clinicaId, lastPage);
        }

        List<InventarioSalaOperaciones> items = itemsPage.getContent();
        List<InventarioSalaOperaciones> itemsParaDuplicados = filtrarItemsSala(clinicaId, q);

        model.addAttribute("items", items);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, itemsPage.getTotalPages()));
        model.addAttribute("totalItems", itemsPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", querySuffix("q", q));
        model.addAttribute("duplicados", construirDuplicadosSala(itemsParaDuplicados));
        @SuppressWarnings("unchecked")
        List<NoImportadoDto> noImportados = (List<NoImportadoDto>) session.getAttribute(SESSION_NO_IMPORTADOS);
        model.addAttribute("hasNoImportados", noImportados != null && !noImportados.isEmpty());
        model.addAttribute("noImportadosCount", noImportados != null ? noImportados.size() : 0);

        return "inventario-sala-operaciones/interna";
    }

    private String querySuffix(String nombre, String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return "&" + nombre + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        return "redirect:/inventario/sala-operaciones";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("item") InventarioSalaOperaciones item,
                          @RequestParam(value = "proveedorId", required = false) Long proveedorId,
                          RedirectAttributes ra,
                          Model model) {
        ra.addFlashAttribute("error", "La creacion manual esta deshabilitada en Sala. Crea items solo desde Uso Interno.");
        return "redirect:/inventario/sala-operaciones";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "La edicion completa esta deshabilitada en Sala. Solo se permite editar cantidad.");
        return "redirect:/inventario/sala-operaciones";
    }

    @PostMapping("/actualizar/{id}")
    public String actualizar(@PathVariable Long id,
                             @ModelAttribute("item") InventarioSalaOperaciones form,
                             @RequestParam(value = "proveedorId", required = false) Long proveedorId,
                             RedirectAttributes ra,
                             Model model) {
        ra.addFlashAttribute("error", "La edicion completa esta deshabilitada en Sala. Solo se permite editar cantidad.");
        return "redirect:/inventario/sala-operaciones";
    }

    @PostMapping("/actualizar-stock/{id}")
    public String actualizarStock(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                  @PathVariable Long id,
                                  @RequestParam Integer stockActual,
                                  @RequestParam(value = "ajustarUsoInterno", defaultValue = "false") boolean ajustarUsoInterno,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes ra) {
        try {
            Usuario usuario = obtenerUsuarioAutenticado(userDetails);
            Long clinicaId = usuario != null && usuario.getClinica() != null ? usuario.getClinica().getId() : null;
            InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(id).orElse(null);
            if (item == null || item.getParentMedicamentoId() == null || clinicaId == null) {
                ra.addFlashAttribute("error", "No se encontro el item de Sala solicitado.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }
            if (!inventarioPadreHijoService.perteneceAClinica(clinicaId, item.getParentMedicamentoId())) {
                ra.addFlashAttribute("error", "El item no pertenece a la clinica actual.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }
            int objetivo = stockActual != null ? stockActual : 0;
            if (objetivo < 0) {
                ra.addFlashAttribute("error", "La cantidad no puede ser negativa.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }
            if (ajustarUsoInterno) {
                inventarioPadreHijoService.ajustarObjetivoSala(clinicaId, item.getParentMedicamentoId(), objetivo);
            } else {
                item.setStockActual(objetivo);
                inventarioSalaOperacionesRepository.save(item);
            }
            ra.addFlashAttribute("ok", "Cantidad de Sala actualizada correctamente.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo actualizar cantidad en Sala: " + e.getMessage());
        }
        return navigation.redirect("/inventario/sala-operaciones", "q");
    }

    @PostMapping("/actualizar-minimos")
    public String actualizarMinimos(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                    @RequestParam(name = "itemIds", required = false) List<Long> itemIds,
                                    @RequestParam(name = "minimos", required = false) List<Integer> minimos,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    RedirectAttributes ra) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario != null && usuario.getClinica() != null ? usuario.getClinica().getId() : null;
        if (clinicaId == null || itemIds == null || minimos == null || itemIds.isEmpty() || minimos.isEmpty()) {
            return navigation.redirect("/inventario/sala-operaciones", "q");
        }
        int total = Math.min(itemIds.size(), minimos.size());
        for (int i = 0; i < total; i++) {
            Long itemId = itemIds.get(i);
            Integer minimo = minimos.get(i);
            if (itemId == null) continue;
            InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(itemId).orElse(null);
            if (item == null || item.getParentMedicamentoId() == null) continue;
            if (!inventarioPadreHijoService.perteneceAClinica(clinicaId, item.getParentMedicamentoId())) continue;
            item.setStockMinimo(minimo != null ? Math.max(minimo, 0) : 0);
            inventarioSalaOperacionesRepository.save(item);
        }
        ra.addFlashAttribute("ok", "Minimos actualizados correctamente.");
        return navigation.redirect("/inventario/sala-operaciones", "q");
    }

    @Transactional
    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "La eliminacion en Sala esta deshabilitada. Elimina items solo desde Uso Interno.");
        return "redirect:/inventario/sala-operaciones";
    }

    @Transactional
    @PostMapping("/eliminar-duplicados")
    public String eliminarDuplicados(@RequestParam(name = "ids", required = false) List<Long> ids,
                                     RedirectAttributes ra) {
        ra.addFlashAttribute("error", "La eliminacion en Sala esta deshabilitada. Elimina items solo desde Uso Interno.");
        return "redirect:/inventario/sala-operaciones";
    }

    @Transactional
    @PostMapping("/eliminar-inventario")
    public String eliminarInventario(@AuthenticationPrincipal UserDetails userDetails,
                                     RedirectAttributes ra) {
        ra.addFlashAttribute("error", "La eliminacion en Sala esta deshabilitada. Elimina items solo desde Uso Interno.");
        return "redirect:/inventario/sala-operaciones";
    }


    @PostMapping("/agregar-stock/{id}")
    public String agregarStock(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                               @PathVariable Long id,
                               @RequestParam Integer cantidadAgregar,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes ra) {
        try {
            Usuario usuario = obtenerUsuarioAutenticado(userDetails);
            Long clinicaId = usuario.getClinica() != null ? usuario.getClinica().getId() : null;
            InventarioSalaOperaciones item = inventarioSalaOperacionesRepository.findById(id).orElse(null);
            if (item == null) {
                ra.addFlashAttribute("error", "No se encontró el registro solicitado.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }

            int cantidad = cantidadAgregar != null ? cantidadAgregar : 0;
            if (cantidad <= 0) {
                ra.addFlashAttribute("error", "La cantidad a agregar debe ser mayor a 0.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }
            if (item.getParentMedicamentoId() == null || clinicaId == null) {
                ra.addFlashAttribute("error", "El item no tiene vínculo al inventario padre.");
                return navigation.redirect("/inventario/sala-operaciones", "q");
            }

            inventarioPadreHijoService.moverHaciaSala(clinicaId, item.getParentMedicamentoId(), cantidad);
            ra.addFlashAttribute("ok", "Stock actualizado correctamente desde Uso Interno.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo actualizar el stock: " + e.getMessage());
        }

        return navigation.redirect("/inventario/sala-operaciones", "q");
    }


    @PostMapping("/import-excel")
    public String importarExcel(@RequestParam("modo") ImportMode modo,
                                @RequestParam("file") MultipartFile file,
                                @AuthenticationPrincipal UserDetails userDetails,
                                HttpSession session,
                                RedirectAttributes ra) {

        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("error", "Selecciona un archivo Excel vÃƒÂ¡lido.");
            return "redirect:/inventario/sala-operaciones";
        }

        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario.getClinica() != null ? usuario.getClinica().getId() : null;
        if (clinicaId == null) {
            ra.addFlashAttribute("error", "Usuario sin clÃƒÂ­nica asignada.");
            return "redirect:/inventario/sala-operaciones";
        }

        int procesadas = 0;
        int aplicadas = 0;
        List<NoImportadoDto> noImportados = new ArrayList<>();

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheet(SHEET_IMPORT);
            if (sheet == null) {
                sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
            }
            if (sheet == null) {
                throw new RuntimeException("No se encontrÃƒÂ³ ninguna hoja en el archivo.");
            }

            DataFormatter fmt = new DataFormatter();
            Map<String, Long> parentLookup = buildParentLookup(clinicaId);
            if (modo == ImportMode.REPLACE) {
                limpiarInventarioSalaParaSustitucion(clinicaId);
            }
            for (int rowIndex = 5; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) continue;
                String parentIdRaw = getString(row, 0, fmt);
                String nombre = getString(row, 1, fmt);
                String presentacion = getString(row, 2, fmt);
                String cantidadRaw = getString(row, 4, fmt);
                if (safe(parentIdRaw).isBlank() && safe(cantidadRaw).isBlank()) continue;
                procesadas++;
                try {
                    long parentId = resolveParentId(parentIdRaw, nombre, presentacion, parentLookup);
                    int cantidad = safe(cantidadRaw).isBlank() ? 0 : new BigDecimal(cleanNumeric(cantidadRaw)).intValue();
                    if (cantidad < 0) throw new IllegalArgumentException("Cantidad negativa no permitida.");
                    if (!inventarioPadreHijoService.perteneceAClinica(clinicaId, parentId)) {
                        throw new IllegalArgumentException("Padre invÃƒÂ¡lido o fuera de clÃƒÂ­nica.");
                    }
                    if (modo == ImportMode.ADD) {
                        if (cantidad == 0) {
                            inventarioPadreHijoService.asegurarVinculoSala(clinicaId, parentId);
                        } else {
                            inventarioPadreHijoService.moverHaciaSala(clinicaId, parentId, cantidad);
                        }
                    } else {
                        inventarioPadreHijoService.ajustarObjetivoSala(clinicaId, parentId, cantidad);
                    }
                    aplicadas++;
                } catch (Exception ex) {
                    noImportados.add(new NoImportadoDto(rowIndex + 1, nombre, presentacion, parseInteger(cantidadRaw), ex.getMessage()));
                }
            }

            session.setAttribute(SESSION_NO_IMPORTADOS, noImportados);
            ra.addFlashAttribute("ok", "Importacion completa. Procesadas: " + procesadas + " | Aplicadas: " + aplicadas + " | Con error: " + noImportados.size());
            if (!noImportados.isEmpty()) {
                ra.addFlashAttribute("error", "Algunas filas no se importaron. Descarga el Excel de errores.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("error", "No se pudo importar el Excel: " + e.getMessage());
        }

        return "redirect:/inventario/sala-operaciones";
    }

    @GetMapping("/no-importados-excel")
    public ResponseEntity<byte[]> descargarNoImportados(HttpSession session) {
        @SuppressWarnings("unchecked")
        List<NoImportadoDto> noImportados = (List<NoImportadoDto>) session.getAttribute(SESSION_NO_IMPORTADOS);
        if (noImportados == null || noImportados.isEmpty()) {
            throw new RuntimeException("No hay items no importados para descargar.");
        }

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("errores_importaci\u00f3n");
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);

            Row header = sheet.createRow(0);
            String[] headers = {"Fila", "Nombre", "Presentaci\u00f3n", "Cantidad solicitada", "Motivo"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 1;
            for (NoImportadoDto dto : noImportados) {
                Row row = sheet.createRow(rowIndex++);
                createCell(row, 0, dto.fila, numberStyle);
                createCell(row, 1, safe(dto.nombre), textStyle);
                createCell(row, 2, safe(dto.presentacion), textStyle);
                createCell(row, 3, dto.cantidad != null ? dto.cantidad : 0, numberStyle);
                createCell(row, 4, safe(dto.motivo), textStyle);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 900, 18000));
            }

            workbook.write(baos);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + FILE_NO_IMPORTADOS)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(baos.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar el Excel de errores: " + e.getMessage(), e);
        }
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
    public ResponseEntity<byte[]> descargarPlantillaExcel(@AuthenticationPrincipal UserDetails userDetails) {
        Usuario usuario = obtenerUsuarioAutenticado(userDetails);
        Long clinicaId = usuario.getClinica() != null ? usuario.getClinica().getId() : null;
        List<Medicamento> padres = clinicaId == null
                ? Collections.emptyList()
                : medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, TipoFarmacia.INTERNA)
                .stream().sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre()))).toList();

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_IMPORT);
            CellStyle titleStyle = buildTitleStyle(workbook);
            CellStyle subtitleStyle = buildSubtitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle textStyle = buildTextStyle(workbook);
            CellStyle numberStyle = buildNumberStyle(workbook);

            Row titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue("Plantilla Padre -> Sala de Operaciones");
            titleRow.getCell(0).setCellStyle(titleStyle);
            Row subtitleRow = sheet.createRow(1);
            subtitleRow.createCell(0).setCellValue("Edita solo la columna Cantidad para Sala de Operaciones.");
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));

            Row header = sheet.createRow(3);
            String[] headers = {"Padre ID", "Nombre", "Presentaci\u00f3n", "Disponible en Uso Interno", "Cantidad para Sala de Operaciones"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIndex = 5;
            for (Medicamento m : padres) {
                Row row = sheet.createRow(rowIndex++);
                createCell(row, 0, m.getId() != null ? m.getId() : 0L, numberStyle);
                createCell(row, 1, safe(m.getNombre()), textStyle);
                createCell(row, 2, safe(m.getPresentacion()), textStyle);
                createCell(row, 3, m.getStockActual() != null ? m.getStockActual() : 0, numberStyle);
                createCell(row, 4, 0, numberStyle);
            }

            for (int i = 0; i <= 4; i++) {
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
            titleRow.createCell(0).setCellValue("Exportaci\u00f3n de Inventario - Sala de Operaciones");
            titleRow.getCell(0).setCellStyle(titleStyle);

            Row subtitleRow = sheet.createRow(1);
            subtitleRow.setHeightInPoints(20);
            subtitleRow.createCell(0).setCellValue("Fecha de exportaci\u00f3n: " + LocalDate.now());
            subtitleRow.getCell(0).setCellStyle(subtitleStyle);

            Row noteRow = sheet.createRow(2);
            noteRow.setHeightInPoints(20);
            noteRow.createCell(0).setCellValue("Las primeras 5 filas se ignoran en la importaci\u00f3n.");
            noteRow.getCell(0).setCellStyle(subtitleStyle);

            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 11));
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, 11));

            Row header = sheet.createRow(FILA_HEADER);
            String[] headers = {
                    "Nombre",
                    "Presentaci\u00f3n",
                    "Stock Actual",
                    "Stock M\u00ednimo",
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

    private List<InventarioSalaOperaciones> filtrarItemsSala(Long clinicaId, String q) {
        if (clinicaId == null) {
            return Collections.emptyList();
        }
        List<InventarioSalaOperaciones> source = (q != null && !q.trim().isEmpty())
                ? inventarioSalaOperacionesRepository.buscarEnInventario(q.trim())
                : inventarioSalaOperacionesRepository.findAll();
        return source.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getParentMedicamentoId() != null)
                .filter(item -> inventarioPadreHijoService.perteneceAClinica(clinicaId, item.getParentMedicamentoId()))
                .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                .toList();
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
            throw new RuntimeException("No se encontrÃƒÂ³ ninguna hoja en el archivo Excel.");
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
            throw new RuntimeException("Valor numÃƒÂ©rico invÃƒÂ¡lido en columna " + (index + 1) + ": " + value);
        }
    }

    private Long getLong(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).longValue();
        } catch (Exception e) {
            throw new RuntimeException("Valor entero invÃƒÂ¡lido en columna " + (index + 1) + ": " + value);
        }
    }

    private BigDecimal getBigDecimal(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value));
        } catch (Exception e) {
            throw new RuntimeException("Valor decimal invÃƒÂ¡lido en columna " + (index + 1) + ": " + value);
        }
    }

    private Boolean getBoolean(Row row, int index, DataFormatter formatter) {
        String value = getString(row, index, formatter);
        if (safe(value).isBlank()) return null;

        String v = value.trim().toLowerCase();
        if ("true".equals(v) || "1".equals(v) || "sÃƒÂ­".equals(v) || "sÃƒÂ­".equals(v) || "activo".equals(v)) return true;
        if ("false".equals(v) || "0".equals(v) || "no".equals(v) || "inactivo".equals(v)) return false;

        throw new RuntimeException("Valor invÃƒÂ¡lido para activo: " + value);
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
        style.setDataFormat(workbook.createDataFormat().getFormat("0"));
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

    private Integer parseInteger(String value) {
        if (safe(value).isBlank()) return null;
        try {
            return new BigDecimal(cleanNumeric(value)).intValue();
        } catch (Exception e) {
            return null;
        }
    }

    private long resolveParentId(String parentIdRaw, String nombre, String presentacion, Map<String, Long> parentLookup) {
        String cleanParentId = cleanNumeric(parentIdRaw);
        if (!safe(cleanParentId).isBlank()) {
            return new BigDecimal(cleanParentId).longValue();
        }
        String nombreSafe = safe(nombre).trim();
        if (nombreSafe.isBlank()) {
            throw new IllegalArgumentException("Falta ID padre o nombre para localizar item padre.");
        }
        String lookupKey = buildParentLookupKey(nombreSafe, presentacion);
        Long parentId = parentLookup.get(lookupKey);
        if (parentId == null) {
            throw new IllegalArgumentException("No se encontro item padre en Uso Interno para nombre/presentacion.");
        }
        if (parentId == -1L) {
            throw new IllegalArgumentException("Coincidencia ambigua en Uso Interno para nombre/presentacion.");
        }
        return parentId;
    }

    private Map<String, Long> buildParentLookup(Long clinicaId) {
        Map<String, Long> lookup = new HashMap<>();
        List<Medicamento> padres = medicamentoRepository.findByClinica_IdAndTipoFarmacia(clinicaId, TipoFarmacia.INTERNA);
        for (Medicamento padre : padres) {
            if (padre == null || padre.getId() == null) continue;
            String key = buildParentLookupKey(padre.getNombre(), padre.getPresentacion());
            if (lookup.containsKey(key) && !Objects.equals(lookup.get(key), padre.getId())) {
                lookup.put(key, -1L);
            } else {
                lookup.putIfAbsent(key, padre.getId());
            }
        }
        return lookup;
    }

    private String buildParentLookupKey(String nombre, String presentacion) {
        return normalizeForImport(nombre) + "|" + normalizeForImport(presentacion);
    }

    private List<DuplicadoSalaDto> construirDuplicadosSala(List<InventarioSalaOperaciones> source) {
        Map<String, List<InventarioSalaOperaciones>> grouped = new LinkedHashMap<>();
        for (InventarioSalaOperaciones item : source) {
            if (item == null) {
                continue;
            }
            String key = buildParentLookupKey(item.getNombre(), item.getPresentacion());
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        List<DuplicadoSalaDto> duplicados = new ArrayList<>();
        for (List<InventarioSalaOperaciones> bucket : grouped.values()) {
            if (bucket.size() <= 1) {
                continue;
            }
            for (InventarioSalaOperaciones item : bucket) {
                duplicados.add(new DuplicadoSalaDto(
                        item.getId(),
                        safe(item.getNombre()),
                        safe(item.getPresentacion()),
                        item.getStockActual()
                ));
            }
        }
        return duplicados;
    }

    private void limpiarInventarioSalaParaSustitucion(Long clinicaId) {
        Set<Long> parentIds = new HashSet<>();
        for (InventarioSalaOperaciones item : inventarioSalaOperacionesRepository.findAll()) {
            if (item == null || item.getParentMedicamentoId() == null) {
                continue;
            }
            if (!inventarioPadreHijoService.perteneceAClinica(clinicaId, item.getParentMedicamentoId())) {
                continue;
            }
            parentIds.add(item.getParentMedicamentoId());
        }
        for (Long parentId : parentIds) {
            inventarioPadreHijoService.ajustarObjetivoSala(clinicaId, parentId, 0);
        }
    }

    private String normalizeForImport(String value) {
        if (value == null) return "";
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return normalized.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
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

    private static class DuplicadoSalaDto {
        private final Long id;
        private final String nombre;
        private final String presentacion;
        private final Integer stockActual;

        private DuplicadoSalaDto(Long id, String nombre, String presentacion, Integer stockActual) {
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

    private static class NoImportadoDto {
        private final int fila;
        private final String nombre;
        private final String presentacion;
        private final Integer cantidad;
        private final String motivo;

        private NoImportadoDto(int fila, String nombre, String presentacion, Integer cantidad, String motivo) {
            this.fila = fila;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.cantidad = cantidad;
            this.motivo = motivo;
        }
    }
}





