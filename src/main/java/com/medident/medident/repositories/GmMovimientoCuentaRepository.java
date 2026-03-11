package com.medident.medident.repositories;

import com.medident.medident.model.GmMovimientoCuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface GmMovimientoCuentaRepository extends JpaRepository<GmMovimientoCuenta, Long> {

    @Query("""
            SELECT m
            FROM GmMovimientoCuenta m
            WHERE m.fecha >= :desde
              AND m.fecha <= :hasta
              AND (:habitacionId IS NULL OR m.habitacionId = :habitacionId)
            ORDER BY m.fecha ASC
           """)
    List<GmMovimientoCuenta> listarPorRango(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("habitacionId") Long habitacionId
    );

    // ✅ Compatibilidad: resumenDia / resumenHabitacion
    // Devuelve filas [tipo, total] dentro del rango.
    @Query("""
            SELECT m.tipo, SUM(m.monto)
            FROM GmMovimientoCuenta m
            WHERE m.fecha >= :desde
              AND m.fecha <= :hasta
            GROUP BY m.tipo
           """)
    List<Object[]> resumenDia(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta
    );

    @Query("""
            SELECT m.tipo, SUM(m.monto)
            FROM GmMovimientoCuenta m
            WHERE m.fecha >= :desde
              AND m.fecha <= :hasta
              AND m.habitacionId = :habitacionId
            GROUP BY m.tipo
           """)
    List<Object[]> resumenHabitacion(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("habitacionId") Long habitacionId
    );
}
