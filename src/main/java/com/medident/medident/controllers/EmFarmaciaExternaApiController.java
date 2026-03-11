package com.medident.medident.controllers.api;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/emergencia/farmacia-externa")
public class EmFarmaciaExternaApiController {

    private final MedicamentoRepository medicamentoRepository;

    public EmFarmaciaExternaApiController(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    @GetMapping("/buscar")
    public List<Medicamento> buscar(@RequestParam(required = false, defaultValue = "") String q) {
        // ✅ Solo PUBLICO = Farmacia Externa
        return medicamentoRepository.buscarPorTipoFarmacia(TipoFarmacia.PUBLICO, q == null ? "" : q.trim());
    }
}
