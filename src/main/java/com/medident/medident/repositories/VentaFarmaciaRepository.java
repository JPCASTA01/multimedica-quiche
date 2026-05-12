package com.medident.medident.repositories;

import com.medident.medident.model.VentaFarmacia;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface VentaFarmaciaRepository extends JpaRepository<VentaFarmacia, Long> {

    @EntityGraph(attributePaths = {"pagosDetalle"})
    List<VentaFarmacia> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Long clinicaId, LocalDateTime desde, LocalDateTime hasta
    );

    List<VentaFarmacia> findByClinica_IdAndFechaHoraBetweenOrderByFechaHoraAsc(
            Long clinicaId, LocalDateTime desde, LocalDateTime hasta
    );
}
