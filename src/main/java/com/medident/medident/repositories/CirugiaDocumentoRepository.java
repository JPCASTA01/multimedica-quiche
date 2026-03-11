package com.medident.medident.repositories;

import com.medident.medident.model.CirugiaDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CirugiaDocumentoRepository extends JpaRepository<CirugiaDocumento, Long> {

    List<CirugiaDocumento> findByProcedimiento_IdAndProcedimiento_Clinica_IdOrderByUploadedAtDesc(Long procedimientoId, Long clinicaId);

    Optional<CirugiaDocumento> findByIdAndProcedimiento_Clinica_Id(Long docId, Long clinicaId);
}