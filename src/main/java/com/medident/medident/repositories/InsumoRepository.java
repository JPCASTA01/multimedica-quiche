package com.medident.medident.repositories;

import com.medident.medident.model.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    List<Insumo> findByClinica_IdOrderByTituloAsc(Long clinicaId);

    Optional<Insumo> findByIdAndClinica_Id(Long id, Long clinicaId);

    // ✅ Para el autocomplete (con clinica)
    List<Insumo> findTop10ByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(Long clinicaId, String q);

    // ✅ Fallback si no mandan clinicaId
    List<Insumo> findTop10ByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(String q);
}
