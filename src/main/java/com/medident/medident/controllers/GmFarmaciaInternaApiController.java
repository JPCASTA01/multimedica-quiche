package com.medident.medident.controllers;

import com.medident.medident.model.Medicamento;
import com.medident.medident.services.GmFarmaciaInternaService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/farmacia-interna")
public class GmFarmaciaInternaApiController {

    private final GmFarmaciaInternaService farmaciaInternaService;

    public GmFarmaciaInternaApiController(GmFarmaciaInternaService farmaciaInternaService) {
        this.farmaciaInternaService = farmaciaInternaService;
    }

    @GetMapping("/medicamentos")
    public List<SuggestDto> buscar(
            @RequestParam(value = "q", required = false, defaultValue = "") String q,
            @RequestParam(value = "clinicaId", required = false) Long clinicaId
    ) {
        String query = (q == null) ? "" : q.trim();

        // Si está vacío, igual devolvemos 10 (para poblar la lista con scroll)
        return farmaciaInternaService.buscar(clinicaId, query, 15)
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
}
