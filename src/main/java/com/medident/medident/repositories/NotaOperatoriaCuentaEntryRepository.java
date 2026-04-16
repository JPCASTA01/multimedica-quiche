package com.medident.medident.repositories;

import com.medident.medident.model.NotaOperatoriaCuentaEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaOperatoriaCuentaEntryRepository extends JpaRepository<NotaOperatoriaCuentaEntry, Long> {

    List<NotaOperatoriaCuentaEntry> findByCuenta_IdAndCampoOrderByUpdatedAtDesc(
            Long cuentaId,
            NotaOperatoriaCuentaEntry.Campo campo
    );

    Optional<NotaOperatoriaCuentaEntry> findByIdAndCuenta_Clinica_Id(Long id, Long clinicaId);

    void deleteByCuenta_Id(Long cuentaId);
}
