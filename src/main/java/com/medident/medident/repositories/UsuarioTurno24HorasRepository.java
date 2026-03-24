package com.medident.medident.repositories;

import com.medident.medident.model.UsuarioTurno24Horas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UsuarioTurno24HorasRepository extends JpaRepository<UsuarioTurno24Horas, Long> {

    boolean existsByUsuarioId(Long usuarioId);

    boolean existsByUsuarioIdAndInicioLessThanEqualAndFinGreaterThanEqual(
            Long usuarioId,
            LocalDateTime fechaHoraInicio,
            LocalDateTime fechaHoraFin
    );

    List<UsuarioTurno24Horas> findByUsuarioIdOrderByInicioAsc(Long usuarioId);

    Optional<UsuarioTurno24Horas> findFirstByUsuarioIdAndInicioLessThanEqualAndFinGreaterThanEqual(
            Long usuarioId,
            LocalDateTime fechaHoraInicio,
            LocalDateTime fechaHoraFin
    );

    Optional<UsuarioTurno24Horas> findFirstByUsuarioIdAndInicioAfterOrderByInicioAsc(
            Long usuarioId,
            LocalDateTime fechaHora
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    void deleteByUsuarioId(Long usuarioId);
}