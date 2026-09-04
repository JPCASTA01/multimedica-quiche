package com.medident.medident.repositories;

import com.medident.medident.model.CalProcedimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CalProcedimientoRepository extends JpaRepository<CalProcedimiento, Long>, JpaSpecificationExecutor<CalProcedimiento> {

    List<CalProcedimiento> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
            Long clinicaId,
            LocalDateTime start,
            LocalDateTime end
    );

    Optional<CalProcedimiento> findByIdAndClinica_Id(Long id, Long clinicaId);

    Optional<CalProcedimiento> findTopByHabitacionIdOrderByFechaHoraDesc(Long habitacionId);
    List<CalProcedimiento> findByHabitacionIdAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(
            Long habitacionId,
            LocalDateTime fechaHora
    );

    long countByClinica_IdAndFechaHoraBetween(Long clinicaId, LocalDateTime start, LocalDateTime end);
    Optional<CalProcedimiento> findTopByNotaOperatoriaCuentaIdAndClinica_IdOrderByFechaHoraDesc(Long notaOperatoriaCuentaId, Long clinicaId);

    List<CalProcedimiento> findByClinica_IdOrderByFechaHoraDesc(Long clinicaId);

    List<CalProcedimiento> findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(Long clinicaId, Long pacienteId);
}
