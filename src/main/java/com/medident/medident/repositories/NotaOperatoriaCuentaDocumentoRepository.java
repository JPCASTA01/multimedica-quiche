package com.medident.medident.repositories;

import com.medident.medident.model.NotaOperatoriaCuentaDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaOperatoriaCuentaDocumentoRepository extends JpaRepository<NotaOperatoriaCuentaDocumento, Long> {

    List<NotaOperatoriaCuentaDocumento> findByCuenta_IdAndCuenta_Clinica_IdOrderByUploadedAtDesc(Long cuentaId, Long clinicaId);
    List<NotaOperatoriaCuentaDocumento> findByCuenta_IdAndCuenta_Clinica_IdAndSeccionOrderByUploadedAtDesc(
            Long cuentaId,
            Long clinicaId,
            NotaOperatoriaCuentaDocumento.Seccion seccion
    );
    List<NotaOperatoriaCuentaDocumento> findByCuenta_IdOrderByUploadedAtDesc(Long cuentaId);

    Optional<NotaOperatoriaCuentaDocumento> findByIdAndCuenta_Clinica_Id(Long docId, Long clinicaId);
}
