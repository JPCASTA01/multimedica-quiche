package com.medident.medident.repositories;

import com.medident.medident.model.NominaPagoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface NominaPagoHistorialRepository extends JpaRepository<NominaPagoHistorial, Long> {

    List<NominaPagoHistorial> findTop200ByOrderByFechaConfirmacionDesc();

    List<NominaPagoHistorial> findByPeriodoDesdeGreaterThanEqualAndPeriodoHastaLessThanEqualOrderByFechaConfirmacionDesc(
            LocalDate periodoDesde,
            LocalDate periodoHasta
    );

    List<NominaPagoHistorial> findByFechaConfirmacionBetweenOrderByFechaConfirmacionDesc(
            LocalDateTime desde,
            LocalDateTime hasta
    );
}
