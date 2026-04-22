package com.medident.medident.controllers.api;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/emergencia/farmacia-externa")
public class EmFarmaciaExternaApiController {

    private final MedicamentoRepository medicamentoRepository;

    public EmFarmaciaExternaApiController(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    @GetMapping("/buscar")
    public List<FarmaciaExternaDto> buscar(
            @RequestParam(required = false, defaultValue = "") String q
    ) {
        String query = (q == null) ? "" : q.trim();

        return medicamentoRepository.buscarEnInventarioPorUso(null, TipoFarmacia.PUBLICO, query)
                .stream()
                .filter(m -> m != null && m.getId() != null)
                .limit(15)
                .map(FarmaciaExternaDto::from)
                .toList();
    }

    public record FarmaciaExternaDto(
            Long id,
            String nombre,
            String presentacion,
            Integer stockActual,
            BigDecimal precioVenta
    ) {
        public static FarmaciaExternaDto from(Medicamento m) {
            return new FarmaciaExternaDto(
                    m.getId(),
                    m.getNombre(),
                    m.getPresentacion(),
                    m.getStockActual() != null ? m.getStockActual() : 0,
                    m.getPrecioVenta() != null ? m.getPrecioVenta() : BigDecimal.ZERO
            );
        }
    }
}
