package com.medident.medident.repositories;

import com.medident.medident.model.RegistroActividad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;

public interface RegistroActividadRepository extends JpaRepository<RegistroActividad, Long>,
        JpaSpecificationExecutor<RegistroActividad> {

    long deleteByFechaHoraBefore(LocalDateTime fechaHora);
}