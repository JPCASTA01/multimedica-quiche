package com.medident.medident.controllers.api;

import com.medident.medident.model.Laboratorio;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.LaboratorioRepository;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.LaboratorioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/laboratorios")
public class LaboratorioApiController {

    private final LaboratorioRepository laboratorioRepository;
    private final UsuarioRepository usuarioRepository;
    private final LaboratorioService laboratorioService;

    public LaboratorioApiController(LaboratorioRepository laboratorioRepository,
                                    UsuarioRepository usuarioRepository,
                                    LaboratorioService laboratorioService) {
        this.laboratorioRepository = laboratorioRepository;
        this.usuarioRepository = usuarioRepository;
        this.laboratorioService = laboratorioService;
    }

    @GetMapping
    public List<LaboratorioDto> listar(@RequestParam(value = "q", required = false) String q,
                                       @RequestParam(value = "limit", required = false, defaultValue = "10") Integer limit,
                                       @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);
        String query = q == null ? "" : q.trim();

        List<Laboratorio> items = laboratorioService.buscar(clinicaId, query, limitar(limit, 10));

        return items.stream()
                .map(LaboratorioDto::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        return laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                .<ResponseEntity<?>>map(item -> ResponseEntity.ok(LaboratorioDto.from(item)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado.")));
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Laboratorio input,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Usuario u = usuario(userDetails);

            normalizarItem(input);
            input.setClinica(u.getClinica());

            Laboratorio guardado = laboratorioRepository.save(input);
            return ResponseEntity.status(HttpStatus.CREATED).body(LaboratorioDto.from(guardado));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No se pudo crear el registro.", "detalle", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id,
                                        @RequestBody Laboratorio input,
                                        @AuthenticationPrincipal UserDetails userDetails) {
        Usuario u = usuario(userDetails);
        Long clinicaId = clinicaId(u);

        return laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                .<ResponseEntity<?>>map(item -> {
                    try {
                        item.setNombre(trimOrNull(input.getNombre()));
                        item.setCategoria(trimOrNull(input.getCategoria()));
                        item.setDescripcion(trimOrNull(input.getDescripcion()));
                        item.setCosto(nvl(input.getCosto()));
                        item.setPrecioVenta(nvl(input.getPrecioVenta()));
                        item.setActivo(input.isActivo());

                        normalizarItem(item);

                        Laboratorio actualizado = laboratorioRepository.save(item);
                        return ResponseEntity.ok(LaboratorioDto.from(actualizado));
                    } catch (Exception e) {
                        return ResponseEntity.badRequest()
                                .body(Map.of("error", "No se pudo actualizar el registro.", "detalle", e.getMessage()));
                    }
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado.")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Usuario u = usuario(userDetails);
            Long clinicaId = clinicaId(u);

            Laboratorio item = laboratorioRepository.findByIdAndClinica_Id(id, clinicaId)
                    .orElse(null);

            if (item == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontró el registro solicitado."));
            }

            laboratorioRepository.delete(item);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Registro eliminado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No se pudo eliminar el registro.", "detalle", e.getMessage()));
        }
    }

    @GetMapping("/suggest")
    public List<String> suggest(@RequestParam("q") String q,
                                @AuthenticationPrincipal UserDetails userDetails) {
        if (q == null || q.trim().isEmpty()) {
            return List.of();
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

    public record LaboratorioDto(
            Long id,
            String nombre,
            String categoria,
            String descripcion,
            BigDecimal costo,
            BigDecimal precioVenta,
            boolean activo
    ) {
        public static LaboratorioDto from(Laboratorio item) {
            return new LaboratorioDto(
                    item.getId(),
                    item.getNombre(),
                    item.getCategoria(),
                    item.getDescripcion(),
                    item.getCosto(),
                    item.getPrecioVenta(),
                    item.isActivo()
            );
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

    private int limitar(Integer solicitado, int maximo) {
        if (solicitado == null) return maximo;
        return Math.max(1, Math.min(solicitado, maximo));
    }
}
