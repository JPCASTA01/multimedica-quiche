package com.medident.medident.repositories;

import com.medident.medident.model.RegistroActividad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface RegistroActividadRepository extends JpaRepository<RegistroActividad, Long>, JpaSpecificationExecutor<RegistroActividad> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from RegistroActividad r where r.fechaHora < :fechaHora")
    long deleteByFechaHoraBefore(@Param("fechaHora") LocalDateTime fechaHora);

    long countByAccionAndFechaHoraGreaterThanEqualAndUsuarioNombreIgnoreCase(
            String accion,
            LocalDateTime fechaHora,
            String usuarioNombre
    );

    long countByAccionAndFechaHoraGreaterThanEqualAndIp(
            String accion,
            LocalDateTime fechaHora,
            String ip
    );

    long countByAccionAndFechaHoraGreaterThanEqual(String accion, LocalDateTime fechaHora);
}
