package com.medident.medident.controllers.api;

import com.medident.medident.model.InventarioSalaOperaciones;
import com.medident.medident.model.Proveedor;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.InventarioSalaOperacionesRepository;
import com.medident.medident.repositories.ProveedorRepository;
import com.medident.medident.repositories.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.data.domain.PageRequest;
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
    private final UsuarioRepository usuarioRepository;

    public InventarioSalaOperacionesApiController(
            InventarioSalaOperacionesRepository inventarioSalaOperacionesRepository,
            ProveedorRepository proveedorRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.inventarioSalaOperacionesRepository = inventarioSalaOperacionesRepository;
        this.proveedorRepository = proveedorRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public List<?> listar(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "limit", required = false) Integer limit,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long clinicaId = obtenerClinicaId(userDetails);
        if (limit != null) {
            int limite = Math.max(1, Math.min(limit, 15));
            String query = q == null ? "" : q.trim();
            return inventarioSalaOperacionesRepository
                    .buscarDisponiblesParaCuenta(clinicaId, query, PageRequest.of(0, limite))
                    .stream()
                    .map(InventarioSalaPickerDto::from)
                    .toList();
        }
        if (q != null && !q.trim().isEmpty()) {
            return inventarioSalaOperacionesRepository.buscarEnInventarioPorClinica(clinicaId, q.trim());
        }

        return inventarioSalaOperacionesRepository.findAllByClinicaId(clinicaId);
    }

    public record InventarioSalaPickerDto(
            Long id,
            String nombre,
            String presentacion,
            Integer stockActual,
            BigDecimal precioVenta,
            BigDecimal costo
    ) {
        static InventarioSalaPickerDto from(InventarioSalaOperaciones item) {
            return new InventarioSalaPickerDto(
                    item.getId(),
                    item.getNombre(),
                    item.getPresentacion(),
                    item.getStockActual() != null ? item.getStockActual() : 0,
                    item.getPrecioVenta() != null ? item.getPrecioVenta() : BigDecimal.ZERO,
                    item.getCosto() != null ? item.getCosto() : BigDecimal.ZERO
            );
        }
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

    private Long obtenerClinicaId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new RuntimeException("No hay usuario autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new RuntimeException("El usuario autenticado no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
    }
}
