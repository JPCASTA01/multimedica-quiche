package com.medident.medident.controllers;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.GmFarmaciaInternaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/farmacia-interna")
public class GmFarmaciaInternaApiController {

    private final GmFarmaciaInternaService farmaciaInternaService;
    private final UsuarioRepository usuarioRepository;

    public GmFarmaciaInternaApiController(GmFarmaciaInternaService farmaciaInternaService,
                                          UsuarioRepository usuarioRepository) {
        this.farmaciaInternaService = farmaciaInternaService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/medicamentos")
    public List<SuggestDto> buscar(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "limit", required = false, defaultValue = "15") Integer limit,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String query = (q == null) ? "" : q.trim();
        Long clinicaId = obtenerClinicaId(userDetails);

        return farmaciaInternaService.buscar(clinicaId, query, limitar(limit, 15))
                .stream()
                .map(SuggestDto::from)
                .toList();
    }

    public record SuggestDto(
            Long id,
            String nombre,
            String presentacion,
            Integer stockActual,
            BigDecimal precioVenta
    ) {
        public static SuggestDto from(Medicamento m) {
            return new SuggestDto(
                    m.getId(),
                    m.getNombre(),
                    m.getPresentacion(),
                    m.getStockActual(),
                    m.getPrecioVenta()
            );
        }
    }

    private Long obtenerClinicaId(UserDetails userDetails) {
        if (userDetails == null || userDetails.getUsername() == null) {
            throw new IllegalArgumentException("No hay usuario autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado."));
        if (usuario.getClinica() == null || usuario.getClinica().getId() == null) {
            throw new IllegalArgumentException("El usuario no tiene clínica asignada.");
        }
        return usuario.getClinica().getId();
    }

    private int limitar(Integer solicitado, int maximo) {
        if (solicitado == null) return maximo;
        return Math.max(1, Math.min(solicitado, maximo));
    }
}
