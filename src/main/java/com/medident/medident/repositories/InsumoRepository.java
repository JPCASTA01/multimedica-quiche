package com.medident.medident.repositories;

import com.medident.medident.model.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    List<Insumo> findByClinica_IdOrderByTituloAsc(Long clinicaId);
    List<Insumo> findByClinica_IdAndActivoTrueOrderByTituloAsc(Long clinicaId);
    List<Insumo> findByActivoTrueOrderByTituloAsc();

    Optional<Insumo> findByIdAndClinica_Id(Long id, Long clinicaId);

    List<Insumo> findTop10ByClinica_IdAndActivoTrueOrderByTituloAsc(Long clinicaId);

    List<Insumo> findTop10ByActivoTrueOrderByTituloAsc();

    List<Insumo> findTop10ByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(Long clinicaId, String q);

    List<Insumo> findTop10ByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(String q);

    List<Insumo> findByClinica_IdAndActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(Long clinicaId, String q);

    List<Insumo> findByActivoTrueAndTituloContainingIgnoreCaseOrderByTituloAsc(String q);
}
