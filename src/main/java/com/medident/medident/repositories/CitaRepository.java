package com.medident.medident.repositories;

import com.medident.medident.model.Cita;
import com.medident.medident.model.EstadoCita;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long>, JpaSpecificationExecutor<Cita> {

    List<Cita> findByClinica_IdOrderByFechaHoraDesc(Long clinicaId);

    List<Cita> findByClinica_IdAndEstadoOrderByFechaHoraDesc(Long clinicaId, EstadoCita estado);

    List<Cita> findByClinica_IdAndEstadoInOrderByFechaHoraDesc(Long clinicaId, List<EstadoCita> estados);

    Optional<Cita> findByIdAndClinica_Id(Long id, Long clinicaId);

    List<Cita> findByClinica_IdAndPaciente_IdOrderByFechaHoraDesc(Long clinicaId, Long pacienteId);

    List<Cita> findByClinica_IdAndPaciente_IdAndEstadoOrderByFechaHoraDesc(
            Long clinicaId,
            Long pacienteId,
            EstadoCita estado
    );

    @EntityGraph(attributePaths = {"paciente", "doctorAgenda", "doctor"})
    List<Cita> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(Long clinicaId, LocalDateTime start, LocalDateTime end);

    long countByClinica_IdAndFechaHoraBetween(Long clinicaId, LocalDateTime start, LocalDateTime end);
}
