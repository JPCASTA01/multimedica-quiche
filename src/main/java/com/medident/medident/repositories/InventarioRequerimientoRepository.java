package com.medident.medident.repositories;

import com.medident.medident.model.InventarioRequerimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioRequerimientoRepository extends JpaRepository<InventarioRequerimiento, Long> {

    @Query("""
            select count(s) > 0 from InventarioSolicitud s
            where s.clinicaId=:clinica and s.requerimientoId=:numero and s.tipo='DEVOLUCION'
              and s.estado in ('PENDIENTE', 'APROBADA')
            """)
    boolean tieneDevolucionesProtegidas(@Param("clinica") Long clinica, @Param("numero") Long numero);

    List<InventarioRequerimiento> findByClinica_IdOrderByFechaEnvioDescIdDesc(Long clinicaId);

    Optional<InventarioRequerimiento> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = "items")
    Optional<InventarioRequerimiento> findWithItemsByIdAndClinica_Id(Long id, Long clinicaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from InventarioRequerimiento r
            where r.id = :id and r.clinica.id = :clinicaId
            """)
    Optional<InventarioRequerimiento> findForUpdateByIdAndClinicaId(@Param("id") Long id,
                                                                    @Param("clinicaId") Long clinicaId);
}
