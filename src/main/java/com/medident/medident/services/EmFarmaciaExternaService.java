package com.medident.medident.services;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class EmFarmaciaExternaService {

    private final MedicamentoRepository medicamentoRepository;

    public EmFarmaciaExternaService(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    @Transactional
    public Medicamento consumir(Long clinicaId, Long medicamentoId, int cantidad) {
        Objects.requireNonNull(clinicaId, "clinicaId requerido");
        Objects.requireNonNull(medicamentoId, "medicamentoId requerido");
        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad inválida.");

        Medicamento m = medicamentoRepository.findByIdAndClinica_Id(medicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));

        if (m.getTipoFarmacia() != TipoFarmacia.PUBLICO) {
            throw new IllegalArgumentException("Este medicamento no pertenece a Farmacia Externa (PUBLICO).");
        }

        m.validarDisponible();
        Integer stock = (m.getStockActual() == null) ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    @Transactional
    public void devolver(Long clinicaId, Long medicamentoId, int cantidad) {
        if (cantidad <= 0) return;

        Medicamento m = medicamentoRepository.findByIdAndClinica_Id(medicamentoId, clinicaId)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));

        Integer stock = (m.getStockActual() == null) ? 0 : m.getStockActual();
        m.setStockActual(stock + cantidad);
        medicamentoRepository.save(m);
    }
}
