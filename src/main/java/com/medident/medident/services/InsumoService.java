package com.medident.medident.services;

import com.medident.medident.model.Insumo;
import com.medident.medident.repositories.InsumoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class InsumoService {

    private final InsumoRepository insumoRepository;

    public InsumoService(InsumoRepository insumoRepository) {
        this.insumoRepository = insumoRepository;
    }

    @Transactional(readOnly = true)
    public List<Insumo> buscar(Long clinicaId, String q, int limit) {
        if (q == null) return Collections.emptyList();

        String query = q.trim();
        if (query.length() < 2) return Collections.emptyList();

        List<Insumo> list;
        if (clinicaId != null) {
            list = insumoRepository
                    .findTop10ByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(clinicaId, query);
        } else {
            list = insumoRepository
                    .findTop10ByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(query);
        }

        if (list == null || list.isEmpty()) return Collections.emptyList();
        if (limit <= 0 || list.size() <= limit) return list;
        return list.subList(0, limit);
    }

    @Transactional(readOnly = true)
    public Insumo obtener(Long insumoId) {
        return insumoRepository.findById(insumoId)
                .orElseThrow(() -> new IllegalArgumentException("Insumo no encontrado."));
    }
}
