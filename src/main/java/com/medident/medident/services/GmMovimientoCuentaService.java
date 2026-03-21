package com.medident.medident.services;

import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmMovimientoCuenta;
import com.medident.medident.model.TipoMovimientoCuenta;
import com.medident.medident.repositories.GmMovimientoCuentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
public class GmMovimientoCuentaService {

    private final GmMovimientoCuentaRepository repo;

    public GmMovimientoCuentaService(GmMovimientoCuentaRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void registrar(TipoMovimientoCuenta tipo, BigDecimal monto, String descripcion, GmHabitacion habitacion) {
        Objects.requireNonNull(tipo, "tipo es requerido");
        Objects.requireNonNull(habitacion, "habitacion es requerida");

        if (habitacion.getId() == null) {
            throw new IllegalArgumentException("La habitación debe tener ID para registrar historial.");
        }

        BigDecimal m = (monto == null) ? BigDecimal.ZERO : monto;
        if (m.compareTo(BigDecimal.ZERO) <= 0) return;

        GmMovimientoCuenta mov = new GmMovimientoCuenta(
                LocalDateTime.now(),
                tipo,
                m,
                safeDesc(descripcion),
                habitacion.getId(),
                safe(habitacion.getNombre()),
                safe(habitacion.getPacienteNombre()),
                habitacion.getPacienteEdad(),
                safe(habitacion.getTituloProcedimiento())
        );

        repo.save(mov);
    }

    public ResumenTotales resumenDia(LocalDateTime desde, LocalDateTime hasta) {
        return resumenHabitacion(desde, hasta, null);
    }

    public ResumenTotales resumenHabitacion(LocalDateTime desde, LocalDateTime hasta, Long habitacionId) {
        List<GmMovimientoCuenta> movs = repo.listarPorRango(desde, hasta, habitacionId);

        BigDecimal farmacia = BigDecimal.ZERO;
        BigDecimal hospInsumos = BigDecimal.ZERO;
        BigDecimal laboratorios = BigDecimal.ZERO;
        BigDecimal honorarios = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (GmMovimientoCuenta m : safeList(movs)) {
            if (m == null || m.getMonto() == null || m.getTipo() == null) continue;

            BigDecimal monto = m.getMonto();
            total = total.add(monto);

            if (m.getTipo() == TipoMovimientoCuenta.FARMACIA) {
                farmacia = farmacia.add(monto);
                continue;
            }

            if (m.getTipo() == TipoMovimientoCuenta.HONORARIO) {
                honorarios = honorarios.add(monto);
                continue;
            }

            if (m.getTipo() == TipoMovimientoCuenta.LABORATORIO) {
                laboratorios = laboratorios.add(monto);
                continue;
            }

            if (m.getTipo() == TipoMovimientoCuenta.INSUMO
                    || m.getTipo() == TipoMovimientoCuenta.HOSPITALIZACION) {
                hospInsumos = hospInsumos.add(monto);
            }
        }

        return new ResumenTotales(
                farmacia,
                hospInsumos,
                laboratorios,
                honorarios,
                total
        );
    }

    private static String safe(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isBlank() ? null : t;
    }

    private static String safeDesc(String s) {
        String t = safe(s);
        if (t == null) return null;
        return t.length() > 500 ? t.substring(0, 500) : t;
    }

    private static <T> List<T> safeList(List<T> x) {
        return (x == null) ? Collections.emptyList() : x;
    }

    public record ResumenTotales(
            BigDecimal totalFarmacia,
            BigDecimal totalHospInsumos,
            BigDecimal totalLaboratorios,
            BigDecimal totalHonorarios,
            BigDecimal totalGeneral
    ) {}
}