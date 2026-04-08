package com.medident.medident.repositories;

import com.medident.medident.model.CobroCuentaHospitalaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CobroCuentaHospitalariaRepository extends JpaRepository<CobroCuentaHospitalaria, Long> {

    Optional<CobroCuentaHospitalaria> findTopByResumenUuidOrderByFechaHoraDesc(String resumenUuid);

    long deleteByResumenUuid(String resumenUuid);

    List<CobroCuentaHospitalaria> findByHabitacionIdOrderByFechaHoraDesc(Long habitacionId);

    List<CobroCuentaHospitalaria> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime desde, LocalDateTime hasta);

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
