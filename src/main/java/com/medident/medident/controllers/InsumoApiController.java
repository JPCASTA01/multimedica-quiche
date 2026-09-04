package com.medident.medident.controllers;

import com.medident.medident.model.Insumo;
import com.medident.medident.model.Usuario;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.InsumoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/insumos")
public class InsumoApiController {

    private final InsumoService insumoService;
    private final UsuarioRepository usuarioRepository;

    public InsumoApiController(InsumoService insumoService,
                               UsuarioRepository usuarioRepository) {
        this.insumoService = insumoService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public List<SuggestDto> buscar(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "limit", required = false, defaultValue = "15") Integer limit,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Usuario usuario = usuario(userDetails);
        Long clinicaId = clinicaId(usuario);

        String query = q == null ? "" : q.trim();
        int limite = limitar(limit, 15);

        return insumoService.buscar(clinicaId, query, limite)
                .stream()
                .map(SuggestDto::from)
                .toList();
    }

    public record SuggestDto(
            Long id,
            String titulo,
            String descripcion,
            BigDecimal costo
    ) {
        public static SuggestDto from(Insumo i) {
            return new SuggestDto(
                    i.getId(),
                    i.getTitulo(),
                    i.getDescripcion(),
                    i.getCosto()
            );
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

    private int limitar(Integer solicitado, int maximo) {
        if (solicitado == null) return maximo;
        return Math.max(1, Math.min(solicitado, maximo));
    }
}
