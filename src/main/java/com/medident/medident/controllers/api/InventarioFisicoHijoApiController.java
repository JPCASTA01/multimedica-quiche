package com.medident.medident.controllers.api;

import com.medident.medident.model.InventarioFisicoHijoItem;
import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoInventarioFisicoHijo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InventarioFisicoHijoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/inventario-{slug:uso-paciente-interno|carrito-rojo}")
public class InventarioFisicoHijoApiController {

    private final InventarioFisicoHijoService inventarioService;
    private final UsuarioRepository usuarioRepository;

    public InventarioFisicoHijoApiController(InventarioFisicoHijoService inventarioService,
                                             UsuarioRepository usuarioRepository) {
        this.inventarioService = inventarioService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public List<InventarioFisicoHijoDto> listar(@PathVariable String slug,
                                                @RequestParam(value = "q", required = false) String q,
                                                @RequestParam(value = "limit", required = false) Integer limit,
                                                @AuthenticationPrincipal UserDetails userDetails) {
        TipoInventarioFisicoHijo tipo = TipoInventarioFisicoHijo.fromSlug(slug);
        Long clinicaId = obtenerClinicaId(userDetails);
        String query = q == null ? "" : q.trim();
        if (limit == null) {
            return inventarioService.listar(clinicaId, tipo, query)
                    .stream()
                    .map(InventarioFisicoHijoDto::from)
                    .toList();
        }
        int limite = Math.max(1, Math.min(limit, 15));
        return inventarioService.listarDisponiblesParaCuenta(
                        clinicaId, tipo, query, PageRequest.of(0, limite))
                .stream()
                .map(InventarioFisicoHijoDto::from)
                .toList();
    }

    private Long obtenerClinicaId(UserDetails userDetails) {
        if (userDetails == null) throw new IllegalArgumentException("No hay usuario autenticado.");
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new IllegalArgumentException("El usuario no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
    }

    public record InventarioFisicoHijoDto(
            Long id,
            Long parentMedicamentoId,
            String nombre,
            String presentacion,
            Integer stockActual,
            Integer stockMinimo,
            BigDecimal precioVenta,
            String tipo
    ) {
        private static InventarioFisicoHijoDto from(InventarioFisicoHijoItem item) {
            Medicamento padre = item.getParentMedicamento();
            return new InventarioFisicoHijoDto(
                    item.getId(),
                    padre.getId(),
                    padre.getNombre(),
                    padre.getPresentacion(),
                    item.getStockActual(),
                    item.getStockMinimo(),
                    padre.getPrecioVenta(),
                    item.getTipo().name()
            );
        }
    }
}
