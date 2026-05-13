package com.medident.medident.controllers.api;

import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Proveedor;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.ProveedorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventario-sala-operaciones")
public class InventarioSalaOperacionesApiController {

    private final InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository;
    private final ProveedorRepository proveedorRepository;

    public InventarioSalaOperacionesApiController(
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            ProveedorRepository proveedorRepository
    ) {
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.proveedorRepository = proveedorRepository;
    }

    @GetMapping
    public List<InventarioSalaOperaciones> listar(
            @RequestParam(value = "q", required = false) String q
    ) {
        if (q != null && !q.trim().isEmpty()) {
            return inventarioSalaOperacionesRepository.buscarEnInventario(q.trim());
        }

        return inventarioSalaOperacionesRepository.findAll()
                .stream()
                .sorted((a, b) -> safe(a.getNombre()).compareToIgnoreCase(safe(b.getNombre())))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        return inventarioSalaOperacionesRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado.")));
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody InventarioSalaOperaciones input) {
        try {
            normalizarItem(input);
            input.setProveedor(resolveProveedor(input.getProveedor()));

            InventarioSalaOperaciones guardado = inventarioSalaOperacionesRepository.save(input);
            return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No se pudo crear el registro.", "detalle", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id,
                                        @RequestBody InventarioSalaOperaciones input) {

        return inventarioSalaOperacionesRepository.findById(id)
                .<ResponseEntity<?>>map(item -> {
                    try {
                        item.setNombre(trimOrNull(input.getNombre()));
                        item.setPresentacion(trimOrNull(input.getPresentacion()));
                        item.setLote(trimOrNull(input.getLote()));
                        item.setFechaVencimiento(input.getFechaVencimiento());
                        item.setCosto(nvl(input.getCosto()));
                        item.setPorcentajeGanancia(nvl(input.getPorcentajeGanancia()));
                        item.setPrecioVenta(nvl(input.getPrecioVenta()));
                        item.setStockActual(input.getStockActual() == null ? 0 : input.getStockActual());
                        item.setStockMinimo(input.getStockMinimo() == null ? 0 : input.getStockMinimo());
                        item.setActivo(input.isActivo());
                        item.setProveedor(resolveProveedor(input.getProveedor()));

                        InventarioSalaOperaciones actualizado = inventarioSalaOperacionesRepository.save(item);
                        return ResponseEntity.ok(actualizado);
                    } catch (Exception e) {
                        return ResponseEntity.badRequest()
                                .body(Map.of("error", "No se pudo actualizar el registro.", "detalle", e.getMessage()));
                    }
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado.")));
    }

    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        try {
            if (!inventarioSalaOperacionesRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado."));
            }

            inventarioSalaOperacionesRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Registro eliminado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No se pudo eliminar el registro.", "detalle", e.getMessage()));
        }
    }

    @GetMapping("/suggest")
    public List<String> suggest(@RequestParam("q") String q) {
        if (q == null || q.trim().isEmpty()) {
            return List.of();
        }

        return inventarioSalaOperacionesRepository
                .findTop10ByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(q.trim())
                .stream()
                .map(InventarioSalaOperaciones::getNombre)
                .distinct()
                .toList();
    }

    private Proveedor resolveProveedor(Proveedor proveedor) {
        if (proveedor == null || proveedor.getId() == null) {
            return null;
        }
        return proveedorRepository.findById(proveedor.getId()).orElse(null);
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

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
