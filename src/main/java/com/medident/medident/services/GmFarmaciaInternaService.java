package com.medident.medident.services;

import com.medident.medident.model.Medicamento;
import com.medident.medident.model.TipoFarmacia;
import com.medident.medident.repositories.MedicamentoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class GmFarmaciaInternaService {

    private final MedicamentoRepository medicamentoRepository;

    public GmFarmaciaInternaService(MedicamentoRepository medicamentoRepository) {
        this.medicamentoRepository = medicamentoRepository;
    }

    // =========================================================
    // BUSQUEDA (API autocomplete)
    // =========================================================
    @Transactional(readOnly = true)
    public List<Medicamento> buscar(Long clinicaId, String q, int limit) {
        String query = (q == null) ? "" : q.trim();

        int safeLimit = Math.max(1, Math.min(limit, 15));
        List<Medicamento> list = medicamentoRepository.buscarDisponiblesEnInventarioPorUso(
                clinicaId,
                TipoFarmacia.INTERNA,
                query,
                PageRequest.of(0, safeLimit)
        );

        if (list == null || list.isEmpty()) return Collections.emptyList();
        return list;
    }

    // =========================================================
    // OBTENER / CONSUMIR / DEVOLVER (metodos "canonicos")
    // =========================================================
    @Transactional(readOnly = true)
    public Medicamento obtener(Long medicamentoId) {
        Medicamento m = medicamentoRepository.findById(medicamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
        validarFarmaciaInterna(m);
        return m;
    }

    @Transactional
    public Medicamento consumir(Long medicamentoId, int cantidad) {
        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad invalida.");

        Medicamento m = medicamentoRepository.findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.INTERNA)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
        validarFarmaciaInterna(m);
        m.validarDisponible();

        int stock = (m.getStockActual() == null) ? 0 : m.getStockActual();
        if (stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente. Disponible: " + stock);
        }

        m.setStockActual(stock - cantidad);
        return medicamentoRepository.save(m);
    }

    @Transactional
    public Medicamento devolver(Long medicamentoId, int cantidad) {
        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad invalida.");

        Medicamento m = medicamentoRepository.findForUpdateByIdAndTipoFarmacia(medicamentoId, TipoFarmacia.INTERNA)
                .orElseThrow(() -> new IllegalArgumentException("Medicamento no encontrado."));
        validarFarmaciaInterna(m);

        int stock = (m.getStockActual() == null) ? 0 : m.getStockActual();
        m.setStockActual(stock + cantidad);
        return medicamentoRepository.save(m);
    }

    // =========================================================
    // COMPATIBILIDAD (ALIAS)
    // =========================================================
    @Transactional(readOnly = true)
    public Medicamento obtenerMedicamento(Long medicamentoId) {
        return obtener(medicamentoId);
    }

    @Transactional(readOnly = true)
    public Medicamento getMedicamento(Long medicamentoId) {
        return obtener(medicamentoId);
    }

    @Transactional(readOnly = true)
    public Medicamento findMedicamento(Long medicamentoId) {
        return obtener(medicamentoId);
    }

    @Transactional
    public Medicamento consumirMedicamento(Long medicamentoId, int cantidad) {
        return consumir(medicamentoId, cantidad);
    }

    @Transactional
    public Medicamento descontarStock(Long medicamentoId, int cantidad) {
        return consumir(medicamentoId, cantidad);
    }

    @Transactional
    public Medicamento devolverMedicamento(Long medicamentoId, int cantidad) {
        return devolver(medicamentoId, cantidad);
    }

    @Transactional
    public Medicamento reingresarStock(Long medicamentoId, int cantidad) {
        return devolver(medicamentoId, cantidad);
    }

    private void validarFarmaciaInterna(Medicamento m) {
        if (m == null) throw new IllegalArgumentException("Medicamento no encontrado.");
        if (m.getTipoFarmacia() != TipoFarmacia.INTERNA) {
            throw new IllegalArgumentException("El item no pertenece a Farmacia Interna.");
        }
    }
}
