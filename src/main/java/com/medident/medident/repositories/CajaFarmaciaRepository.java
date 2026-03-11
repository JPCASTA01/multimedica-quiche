package com.medident.medident.repositories;

import com.medident.medident.model.CajaFarmacia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface CajaFarmaciaRepository extends JpaRepository<CajaFarmacia, Long> {
    Optional<CajaFarmacia> findByClinica_IdAndFecha(Long clinicaId, LocalDate fecha);
}
