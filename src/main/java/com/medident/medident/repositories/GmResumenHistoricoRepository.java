package com.medident.medident.repositories;

import com.medident.medident.model.GmResumenHistorico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface GmResumenHistoricoRepository extends JpaRepository<GmResumenHistorico, Long> {

    Optional<GmResumenHistorico> findByResumenUuid(String resumenUuid);

    long deleteByResumenUuid(String resumenUuid);

    Optional<GmResumenHistorico> findTopByHabitacionIdOrderByFechaFinalizacionDesc(Long habitacionId);

    List<GmResumenHistorico> findByHabitacionIdOrderByFechaFinalizacionDesc(Long habitacionId);

    List<GmResumenHistorico> findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(
            LocalDateTime desde,
            LocalDateTime hasta
    );

    Page<GmResumenHistorico> findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(
            LocalDateTime desde,
            LocalDateTime hasta,
            Pageable pageable
    );
}
