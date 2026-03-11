package com.medident.medident.repositories;

import com.medident.medident.model.CirugiaNotaEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CirugiaNotaEntryRepository extends JpaRepository<CirugiaNotaEntry, Long> {

    List<CirugiaNotaEntry> findByProcedimiento_IdAndCampoOrderByUpdatedAtDesc(
            Long procedimientoId,
            CirugiaNotaEntry.Campo campo
    );

    Optional<CirugiaNotaEntry> findByIdAndProcedimiento_Clinica_Id(Long id, Long clinicaId);

    void deleteByProcedimiento_Id(Long procedimientoId);
}