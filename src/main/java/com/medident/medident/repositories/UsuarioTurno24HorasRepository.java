package com.medident.medident.repositories;

import com.medident.medident.model.UsuarioTurno24Horas;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface UsuarioTurno24HorasRepository extends JpaRepository<UsuarioTurno24Horas, Long> {

    boolean existsByUsuarioIdAndFecha(Long usuarioId, LocalDate fecha);

    List<UsuarioTurno24Horas> findByUsuarioIdOrderByFechaAsc(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}