package com.medident.medident.controllers;

import com.medident.medident.model.Insumo;
import com.medident.medident.services.InsumoService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/insumos")
public class InsumoApiController {

    private final InsumoService insumoService;

    public InsumoApiController(InsumoService insumoService) {
        this.insumoService = insumoService;
    }

    @GetMapping
    public List<SuggestDto> buscar(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "clinicaId", required = false) Long clinicaId
    ) {
        String query = (q == null) ? "" : q.trim();

        // Si está vacío, igual devolvemos 10 (para que la lista con scroll muestre opciones)
        return insumoService.buscar(clinicaId, query, 10)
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
}
