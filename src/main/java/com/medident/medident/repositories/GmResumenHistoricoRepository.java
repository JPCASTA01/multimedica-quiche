package com.medident.medident.repositories;

import com.medident.medident.model.GmResumenHistorico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GmResumenHistoricoRepository extends JpaRepository<GmResumenHistorico, Long> {

    Optional<GmResumenHistorico> findByResumenUuid(String resumenUuid);

    Optional<GmResumenHistorico> findTopByHabitacionIdOrderByFechaFinalizacionDesc(Long habitacionId);

    List<GmResumenHistorico> findByHabitacionIdOrderByFechaFinalizacionDesc(Long habitacionId);
}