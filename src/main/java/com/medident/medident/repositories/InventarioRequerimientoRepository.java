package com.medident.medident.repositories;

import com.medident.medident.model.InventarioRequerimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventarioRequerimientoRepository extends JpaRepository<InventarioRequerimiento, Long> {

    List<InventarioRequerimiento> findByClinica_IdOrderByFechaEnvioDescIdDesc(Long clinicaId);

    Optional<InventarioRequerimiento> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = "items")
    Optional<InventarioRequerimiento> findWithItemsByIdAndClinica_Id(Long id, Long clinicaId);
}
