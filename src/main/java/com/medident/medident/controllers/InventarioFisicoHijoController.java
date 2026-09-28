package com.medident.medident.controllers;

import com.medident.medident.model.AlertaStockDescartada;
import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.AlertaStockDescartadaRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InventarioFisicoHijoService;
import jakarta.servlet.http.HttpSession;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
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
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/inventario/{slug:uso-paciente-interno|carrito-rojo}")
public class InventarioFisicoHijoController {

    private static final String SESSION_NO_IMPORTADOS = "inventarioFisicoHijoNoImportados_";
    private static final long MAX_IMPORT_BYTES = 10L * 1024L * 1024L;
    private static final int MAX_IMPORT_ROWS = 5_000;
    private static final int MAX_ERROR_ROWS = 1_000;
    private static final int INVENTORY_PAGE_SIZE = 20;

    private final InventarioFisicoHijoService inventarioService;
    private final UsuarioRepository usuarioRepository;
    private final AlertaStockDescartadaRepository alertaRepository;

    public InventarioFisicoHijoController(InventarioFisicoHijoService inventarioService,
                                          UsuarioRepository usuarioRepository,
                                          AlertaStockDescartadaRepository alertaRepository) {
        this.inventarioService = inventarioService;
        this.usuarioRepository = usuarioRepository;
        this.alertaRepository = alertaRepository;
    }

    @GetMapping
    public String listar(@PathVariable String slug,
                         @RequestParam(value = "q", required = false) String q,
                         @RequestParam(defaultValue = "1") int page,
                         @RequestParam(defaultValue = "20") int size,
                         @AuthenticationPrincipal UserDetails userDetails,
                         Model model) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        int currentPage = Math.max(1, page);
        int pageSize = INVENTORY_PAGE_SIZE;
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<InventarioFisicoHijoItem> itemsPage = inventarioService.listar(clinicaId, tipo, q, pageable);
        if (currentPage > Math.max(1, itemsPage.getTotalPages())) {
            currentPage = Math.max(1, itemsPage.getTotalPages());
            Pageable lastPage = PageRequest.of(currentPage - 1, pageSize, pageable.getSort());
            itemsPage = inventarioService.listar(clinicaId, tipo, q, lastPage);
        }

        configurarModelo(model, tipo, itemsPage.getContent(), q);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", Math.max(1, itemsPage.getTotalPages()));
        model.addAttribute("totalItems", itemsPage.getTotalElements());
        model.addAttribute("pageQuerySuffix", querySuffix("q", q));
        return "inventario-fisico-hijo/lista";
    }

    private String querySuffix(String nombre, String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        return "&" + nombre + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    @PostMapping("/{id}/agregar-stock")
    public String agregarStock(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                               @PathVariable String slug,
                               @PathVariable Long id,
                               @RequestParam Integer cantidadAgregar,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        try {
            InventarioFisicoHijoItem item = inventarioService.obtener(clinicaId, tipo, id);
            inventarioService.moverDesdeFarmaciaGeneral(
                    clinicaId,
                    item.getParentMedicamento().getId(),
                    tipo,
                    cantidadAgregar != null ? cantidadAgregar : 0
            );
            limpiarDescarteSiYaNoHayAlerta(tipo, item.getId(), clinicaId);
            ra.addFlashAttribute("ok", "Stock enviado desde Farmacia General correctamente.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "No se pudo agregar el stock: " + ex.getMessage());
        }
        return navigation.redirect("/inventario/" + slug, "q");
    }

    @PostMapping("/{id}/actualizar-stock")
    public String actualizarStock(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                  @PathVariable String slug,
                                  @PathVariable Long id,
                                  @RequestParam Integer stockActual,
                                  @RequestParam(value = "ajustarFarmaciaGeneral", defaultValue = "false") boolean ajustarFarmaciaGeneral,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        try {
            int objetivo = stockActual != null ? stockActual : 0;
            InventarioFisicoHijoItem item = inventarioService.obtener(clinicaId, tipo, id);
            if (ajustarFarmaciaGeneral) {
                inventarioService.ajustarObjetivo(clinicaId, item.getParentMedicamento().getId(), tipo, objetivo);
            } else {
                inventarioService.ajustarFisico(clinicaId, tipo, id, objetivo);
            }
            limpiarDescarteSiYaNoHayAlerta(tipo, id, clinicaId);
            ra.addFlashAttribute("ok", "Cantidad actualizada correctamente.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "No se pudo actualizar la cantidad: " + ex.getMessage());
        }
        return navigation.redirect("/inventario/" + slug, "q");
    }

    @PostMapping("/actualizar-minimos")
    public String actualizarMinimos(@ModelAttribute("inventoryNavigation") InventoryNavigation navigation,
                                    @PathVariable String slug,
                                    @RequestParam(name = "itemIds", required = false) List<Long> itemIds,
                                    @RequestParam(name = "minimos", required = false) List<Integer> minimos,
                                    @AuthenticationPrincipal UserDetails userDetails,
                                    RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        if (itemIds != null && minimos != null) {
            int total = Math.min(itemIds.size(), minimos.size());
            for (int i = 0; i < total; i++) {
                if (itemIds.get(i) == null) continue;
                int minimo = minimos.get(i) != null ? minimos.get(i) : 0;
                inventarioService.actualizarMinimo(clinicaId, tipo, itemIds.get(i), minimo);
                limpiarDescarteSiYaNoHayAlerta(tipo, itemIds.get(i), clinicaId);
            }
        }
        ra.addFlashAttribute("ok", "Mínimos actualizados correctamente.");
        return navigation.redirect("/inventario/" + slug, "q");
    }

    @GetMapping("/template-excel")
    public ResponseEntity<byte[]> descargarPlantilla(@PathVariable String slug,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        List<InventarioFisicoHijoItem> items = inventarioService.listar(obtenerClinicaId(userDetails), tipo, null);
        return crearExcelInventario(tipo, items, true);
    }

    @GetMapping("/export-excel")
    public ResponseEntity<byte[]> exportar(@PathVariable String slug,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        List<InventarioFisicoHijoItem> items = inventarioService.listar(obtenerClinicaId(userDetails), tipo, null);
        return crearExcelInventario(tipo, items, false);
    }

    @PostMapping("/import-excel")
    public String importar(@PathVariable String slug,
                           @RequestParam("file") MultipartFile file,
                           @RequestParam(value = "modo", defaultValue = "AGREGAR") String modo,
                           @AuthenticationPrincipal UserDetails userDetails,
                           HttpSession session,
                           RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        List<NoImportado> noImportados = new ArrayList<>();
        int procesados = 0;
        try {
            if (file == null || file.isEmpty()) throw new IllegalArgumentException("Selecciona un archivo Excel.");
            if (file.getSize() > MAX_IMPORT_BYTES) {
                throw new IllegalArgumentException("El archivo excede el límite de 10 MB.");
            }
            List<InventarioFisicoHijoItem> items = inventarioService.listar(clinicaId, tipo, null);
            Map<Long, InventarioFisicoHijoItem> porPadre = new HashMap<>();
            Map<String, InventarioFisicoHijoItem> porNombre = new HashMap<>();
            for (InventarioFisicoHijoItem item : items) {
                Medicamento padre = item.getParentMedicamento();
                porPadre.put(padre.getId(), item);
                porNombre.put(clave(padre.getNombre(), padre.getPresentacion()), item);
            }

            boolean sustituir = "SUSTITUIR".equalsIgnoreCase(modo);
            Map<Long, Integer> objetivos = new HashMap<>();

            try (XSSFWorkbook workbook = new XSSFWorkbook(file.getInputStream())) {
                Sheet sheet = workbook.getNumberOfSheets() > 0 ? workbook.getSheetAt(0) : null;
                if (sheet == null) throw new IllegalArgumentException("El archivo no contiene hojas.");
                if (sheet.getLastRowNum() > MAX_IMPORT_ROWS) {
                    throw new IllegalArgumentException("El archivo excede el límite de " + MAX_IMPORT_ROWS + " filas.");
                }
                DataFormatter formatter = new DataFormatter();
                for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                    Row row = sheet.getRow(rowIndex);
                    if (row == null) continue;
                    String idRaw = formatter.formatCellValue(row.getCell(0)).trim();
                    String nombre = formatter.formatCellValue(row.getCell(1)).trim();
                    String presentacion = formatter.formatCellValue(row.getCell(2)).trim();
                    String cantidadRaw = formatter.formatCellValue(row.getCell(3)).trim();
                    if (idRaw.isBlank() && nombre.isBlank() && cantidadRaw.isBlank()) continue;
                    try {
                        InventarioFisicoHijoItem item = null;
                        Long parentId = parseLong(idRaw);
                        if (parentId != null) item = porPadre.get(parentId);
                        if (item == null) item = porNombre.get(clave(nombre, presentacion));
                        if (item == null) throw new IllegalArgumentException("No existe el medicamento padre en Farmacia General.");
                        int cantidad = parseCantidad(cantidadRaw);
                        Long parentIdObjetivo = item.getParentMedicamento().getId();
                        int base = objetivos.getOrDefault(parentIdObjetivo, 0);
                        objetivos.put(parentIdObjetivo, sustituir ? cantidad : Math.addExact(base, cantidad));
                        procesados++;
                    } catch (Exception ex) {
                        if (noImportados.size() < MAX_ERROR_ROWS) {
                            noImportados.add(new NoImportado(
                                    rowIndex + 1, idRaw, nombre, presentacion, cantidadRaw, ex.getMessage()));
                        }
                    }
                }
            }

            // Ninguna existencia se modifica hasta que el libro completo haya sido validado.
            inventarioService.aplicarImportacion(clinicaId, tipo, objetivos, sustituir);
            session.setAttribute(SESSION_NO_IMPORTADOS + tipo.name(), noImportados);
            ra.addFlashAttribute("ok", "Importación finalizada. Registros procesados: " + procesados + ".");
            if (!noImportados.isEmpty()) {
                ra.addFlashAttribute("error", "Algunas filas no se importaron. Descarga el archivo de errores.");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "No se pudo importar el Excel: " + ex.getMessage());
        }
        return redirect(tipo);
    }

    @SuppressWarnings("unchecked")
    @GetMapping("/no-importados-excel")
    public ResponseEntity<byte[]> descargarNoImportados(@PathVariable String slug, HttpSession session) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Object raw = session.getAttribute(SESSION_NO_IMPORTADOS + tipo.name());
        List<NoImportado> rows = raw instanceof List<?> ? (List<NoImportado>) raw : List.of();
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("No importados");
            Row header = sheet.createRow(0);
            String[] headers = {"Fila", "ID Padre", "Nombre", "Presentación", "Cantidad", "Error"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int index = 1;
            for (NoImportado item : rows) {
                Row row = sheet.createRow(index++);
                row.createCell(0).setCellValue(item.fila);
                row.createCell(1).setCellValue(item.parentId);
                row.createCell(2).setCellValue(item.nombre);
                row.createCell(3).setCellValue(item.presentacion);
                row.createCell(4).setCellValue(item.cantidad);
                row.createCell(5).setCellValue(item.error);
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            workbook.write(out);
            return excelResponse(out.toByteArray(), "no_importados_" + tipo.getSlug() + ".xlsx");
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/alertas/{id}/descartar")
    public String descartarAlerta(@PathVariable String slug,
                                  @PathVariable Long id,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Usuario usuario = obtenerUsuario(userDetails);
        InventarioFisicoHijoItem item = inventarioService.obtener(usuario.getClinica().getId(), tipo, id);
        guardarDescarte(tipo, item, usuario);
        ra.addFlashAttribute("ok", "Alerta descartada.");
        return redirect(tipo);
    }

    @PostMapping("/alertas/descartar-todas")
    public String descartarTodas(@PathVariable String slug,
                                 @AuthenticationPrincipal UserDetails userDetails,
                                 RedirectAttributes ra) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Usuario usuario = obtenerUsuario(userDetails);
        List<InventarioFisicoHijoItem> items = inventarioService.listar(usuario.getClinica().getId(), tipo, null);
        for (InventarioFisicoHijoItem item : items) {
            if (item.isAlertasActivas() && stock(item) <= item.getStockMinimo()) {
                guardarDescarte(tipo, item, usuario);
            }
        }
        ra.addFlashAttribute("ok", "Alertas descartadas.");
        return redirect(tipo);
    }

    private ResponseEntity<byte[]> crearExcelInventario(TipoInventarioFisicoHijo tipo,
                                                         List<InventarioFisicoHijoItem> items,
                                                         boolean plantilla) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(tipo.getLabel());
            Row header = sheet.createRow(0);
            String[] headers = {"ID Padre", "Nombre", "Presentación", plantilla ? "Cantidad a enviar" : "Stock actual", "Mínimo"};
            for (int i = 0; i < headers.length; i++) header.createCell(i).setCellValue(headers[i]);
            int rowIndex = 1;
            for (InventarioFisicoHijoItem item : items) {
                Medicamento padre = item.getParentMedicamento();
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(padre.getId());
                row.createCell(1).setCellValue(safe(padre.getNombre()));
                row.createCell(2).setCellValue(safe(padre.getPresentacion()));
                row.createCell(3).setCellValue(plantilla ? 0 : stock(item));
                row.createCell(4).setCellValue(item.getStockMinimo() != null ? item.getStockMinimo() : 0);
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            workbook.write(out);
            String prefijo = plantilla ? "plantilla_" : "inventario_";
            return excelResponse(out.toByteArray(), prefijo + tipo.getSlug() + ".xlsx");
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private ResponseEntity<byte[]> excelResponse(byte[] bytes, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    private void configurarModelo(Model model,
                                  TipoInventarioFisicoHijo tipo,
                                  List<InventarioFisicoHijoItem> items,
                                  String q) {
        model.addAttribute("items", items);
        model.addAttribute("tipo", tipo);
        model.addAttribute("titulo", "Inventario de " + tipo.getLabel());
        model.addAttribute("basePath", "/inventario/" + tipo.getSlug());
        model.addAttribute("q", q != null ? q : "");
        model.addAttribute("totalItems", items.size());
    }

    private void guardarDescarte(TipoInventarioFisicoHijo tipo,
                                 InventarioFisicoHijoItem item,
                                 Usuario usuario) {
        AlertaStockDescartada.InventarioOrigen origen = origenAlerta(tipo);
        String key = AlertaStockDescartada.buildAlertaKey(origen, item.getId());
        if (alertaRepository.existsByAlertaKey(key)) return;
        AlertaStockDescartada descarte = new AlertaStockDescartada();
        descarte.setAlertaKey(key);
        descarte.setInventarioOrigen(origen);
        descarte.setReferenciaId(item.getId());
        descarte.setUsuario(usuario);
        descarte.setNombreItemSnapshot(item.getParentMedicamento().getNombre());
        descarte.setPresentacionSnapshot(item.getParentMedicamento().getPresentacion());
        descarte.setStockActualSnapshot(stock(item));
        descarte.setStockMinimoSnapshot(item.getStockMinimo() != null ? item.getStockMinimo() : 0);
        alertaRepository.save(descarte);
    }

    private void limpiarDescarteSiYaNoHayAlerta(TipoInventarioFisicoHijo tipo, Long itemId, Long clinicaId) {
        InventarioFisicoHijoItem item = inventarioService.obtener(clinicaId, tipo, itemId);
        if (!item.isAlertasActivas() || stock(item) > item.getStockMinimo()) {
            alertaRepository.deleteByAlertaKey(
                    AlertaStockDescartada.buildAlertaKey(origenAlerta(tipo), item.getId()));
        }
    }

    private AlertaStockDescartada.InventarioOrigen origenAlerta(TipoInventarioFisicoHijo tipo) {
        return tipo == TipoInventarioFisicoHijo.USO_PACIENTE_INTERNO
                ? AlertaStockDescartada.InventarioOrigen.USO_PACIENTE_INTERNO
                : AlertaStockDescartada.InventarioOrigen.CARRITO_ROJO;
    }

    private Usuario obtenerUsuario(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            throw new IllegalArgumentException("No hay usuario autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new IllegalArgumentException("El usuario no tiene clínica asignada.");
        }
        return usuario;
    }

    private Long obtenerClinicaId(UserDetails userDetails) {
        return obtenerUsuario(userDetails).getClinica().getId();
    }

    private String redirect(TipoInventarioFisicoHijo tipo) {
        return "redirect:/inventario/" + tipo.getSlug();
    }

    private int stock(InventarioFisicoHijoItem item) {
        return item.getStockActual() != null ? item.getStockActual() : 0;
    }

    private Long parseLong(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String value = raw.trim().replaceAll("\\.0+$", "");
        return Long.valueOf(value);
    }

    private int parseCantidad(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("La cantidad es obligatoria.");
        int cantidad = new java.math.BigDecimal(raw.trim().replace(",", "")).intValueExact();
        if (cantidad < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        return cantidad;
    }

    private String clave(String nombre, String presentacion) {
        return normalizar(nombre) + "|" + normalizar(presentacion);
    }

    private String normalizar(String value) {
        String raw = safe(value).trim().toLowerCase(Locale.ROOT);
        return Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("\\s+", " ");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private static class NoImportado implements Serializable {
        private final int fila;
        private final String parentId;
        private final String nombre;
        private final String presentacion;
        private final String cantidad;
        private final String error;

        private NoImportado(int fila, String parentId, String nombre, String presentacion, String cantidad, String error) {
            this.fila = fila;
            this.parentId = parentId;
            this.nombre = nombre;
            this.presentacion = presentacion;
            this.cantidad = cantidad;
            this.error = error;
        }
    }
}
