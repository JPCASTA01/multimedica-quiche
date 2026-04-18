package com.medident.medident.repositories;

import com.medident.medident.model.ContabilidadGastoInternoItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ContabilidadGastoInternoItemRepository extends JpaRepository<ContabilidadGastoInternoItem, Long> {

    List<ContabilidadGastoInternoItem> findByFechaRegistroBetweenOrderByFechaRegistroDesc(
            LocalDateTime desde,
            LocalDateTime hasta
    );
}
