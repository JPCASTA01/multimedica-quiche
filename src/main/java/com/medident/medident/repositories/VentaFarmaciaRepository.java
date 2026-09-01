package com.medident.medident.repositories;

import com.medident.medident.model.VentaFarmacia;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaFarmaciaRepository extends JpaRepository<VentaFarmacia, Long> {

    @EntityGraph(attributePaths = {"pagosDetalle"})
    List<VentaFarmacia> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Long clinicaId, LocalDateTime desde, LocalDateTime hasta
    );

    List<VentaFarmacia> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
            Long clinicaId, LocalDateTime desde, LocalDateTime hasta
    );

    @EntityGraph(attributePaths = {"pagosDetalle"})
    Optional<VentaFarmacia> findByClinica_IdAndIdempotencyKey(Long clinicaId, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select distinct v from VentaFarmacia v left join fetch v.detalles d where v.id = :id")
    Optional<VentaFarmacia> findForUpdateWithDetailsById(@Param("id") Long id);
}
