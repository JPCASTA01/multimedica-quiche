package com.medident.medident.repositories;

import com.medident.medident.model.CuentaBancariaFarmacia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CuentaBancariaFarmaciaRepository extends JpaRepository<CuentaBancariaFarmacia, Long> {

    List<CuentaBancariaFarmacia> findByClinica_IdAndActivoTrueOrderByIdAsc(Long clinicaId);

    Optional<CuentaBancariaFarmacia> findByIdAndClinica_Id(Long id, Long clinicaId);
}
