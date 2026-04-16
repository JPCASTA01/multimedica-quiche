package com.medident.medident.repositories;

import com.medident.medident.model.NotaOperatoriaCuenta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaOperatoriaCuentaRepository extends JpaRepository<NotaOperatoriaCuenta, Long> {

    Optional<NotaOperatoriaCuenta> findTopByClinica_IdAndHabitacionIdAndCuentaActivaUuidAndFinalizadaFalseOrderByCreatedAtDesc(
            Long clinicaId,
            Long habitacionId,
            String cuentaActivaUuid
    );

    Optional<NotaOperatoriaCuenta> findByIdAndClinica_Id(Long id, Long clinicaId);

    List<NotaOperatoriaCuenta> findByClinica_IdAndHabitacionIdAndFinalizadaTrueAndCirugiaPrincipalIdIsNullOrderByFinalizadaAtDesc(
            Long clinicaId,
            Long habitacionId
    );
}
