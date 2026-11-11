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

    @Query("""
            select min(c.fechaHora) from CobroCuentaHospitalaria c
            where c.clinica.id = :clinicaId and c.modulo = :modulo
              and c.fechaHora >= :desde and c.fechaHora < :hasta
              and not exists (
                  select previo.id from CobroCuentaHospitalaria previo
                  where previo.clinica.id = :clinicaId and previo.modulo = :modulo
                    and previo.resumenUuid = c.resumenUuid and previo.fechaHora < :desde
              )
            group by c.resumenUuid
            """)
    List<LocalDateTime> fechasPrimerCierre(Long clinicaId,
                                          CobroCuentaHospitalaria.ModuloCuentaHospitalaria modulo,
                                          LocalDateTime desde, LocalDateTime hasta);

    @Query("""
            select c.pacienteId as pacienteId, coalesce(nullif(trim(p.dpi), ''), c.pacienteDpi) as dpi
            from CobroCuentaHospitalaria c
            left join Paciente p on p.id = c.pacienteId and p.clinica.id = :clinicaId
            where c.clinica.id = :clinicaId and c.modulo in :modulos
              and c.fechaHora >= :desde and c.fechaHora < :hasta
              and not exists (
                  select previo.id from CobroCuentaHospitalaria previo
                  where previo.clinica.id = :clinicaId and previo.modulo = c.modulo
                    and previo.resumenUuid = c.resumenUuid and (
                        previo.fechaHora < c.fechaHora
                        or (previo.fechaHora = c.fechaHora and previo.id < c.id)
                    )
              )
            """)
    List<PacienteAtendido> pacientesDePrimerosCierres(
            Long clinicaId, Collection<CobroCuentaHospitalaria.ModuloCuentaHospitalaria> modulos,
            LocalDateTime desde, LocalDateTime hasta);

    interface PacienteAtendido {
        Long getPacienteId();
        String getDpi();
    }
}
