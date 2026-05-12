package com.medident.medident.repositories;

import com.medident.medident.model.CobroCuentaHospitalaria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CobroCuentaHospitalariaRepository extends JpaRepository<CobroCuentaHospitalaria, Long> {

    Optional<CobroCuentaHospitalaria> findTopByResumenUuidOrderByFechaHoraDesc(String resumenUuid);

    long deleteByResumenUuid(String resumenUuid);

    List<CobroCuentaHospitalaria> findByHabitacionIdOrderByFechaHoraDesc(Long habitacionId);

    @Query("""
        SELECT DISTINCT c
        FROM CobroCuentaHospitalaria c
        LEFT JOIN FETCH c.pagosDetalle pd
        WHERE c.habitacionId = :habitacionId
        ORDER BY c.fechaHora DESC
    """)
    List<CobroCuentaHospitalaria> findWithPagosDetalleByHabitacionIdOrderByFechaHoraDesc(Long habitacionId);

    List<CobroCuentaHospitalaria> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime desde, LocalDateTime hasta);

    @Query("""
        SELECT DISTINCT c
        FROM CobroCuentaHospitalaria c
        LEFT JOIN FETCH c.pagosDetalle pd
        WHERE c.fechaHora BETWEEN :desde AND :hasta
        ORDER BY c.fechaHora DESC
    """)
    List<CobroCuentaHospitalaria> findWithPagosDetalleByFechaHoraBetweenOrderByFechaHoraDesc(
            LocalDateTime desde,
            LocalDateTime hasta
    );

    List<CobroCuentaHospitalaria> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Long clinicaId,
            LocalDateTime desde,
            LocalDateTime hasta
    );

    List<CobroCuentaHospitalaria> findByClinica_IdAndPacienteIdOrderByFechaHoraDesc(
            Long clinicaId,
            Long pacienteId
    );

    List<CobroCuentaHospitalaria> findByClinica_IdOrderByFechaHoraDesc(Long clinicaId);

    List<CobroCuentaHospitalaria> findByResumenUuidInOrderByFechaHoraDesc(Collection<String> resumenUuids);
}
