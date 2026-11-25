package com.medident.medident.services;

import com.medident.medident.model.CobroCuentaHospitalaria.ModuloCuentaHospitalaria;
import com.medident.medident.model.GmHabitacion.Estado;
import com.medident.medident.repositories.CajaFarmaciaRepository;
import com.medident.medident.repositories.CobroCuentaHospitalariaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Service
public class DashboardInicioService {
    private final GmHabitacionService habitaciones;
    private final CobroCuentaHospitalariaRepository cobros;
    private final CajaFarmaciaRepository cajas;

    public DashboardInicioService(GmHabitacionService habitaciones,
                                  CobroCuentaHospitalariaRepository cobros,
                                  CajaFarmaciaRepository cajas) {
        this.habitaciones = habitaciones;
        this.cobros = cobros;
        this.cajas = cajas;
    }

    @Transactional(readOnly = true)
    public Resumen cargar(Long clinicaId, LocalDate hoy, Set<?> permisos) {
        Long pacientesVistos = contarPacientesVistos(clinicaId, hoy, permisos);
        Ocupacion ocupacion = permisos.contains("GASTOS_MEDICOS") ? cargarOcupacion() : null;
        Farmacia farmacia = permisos.contains("FARMACIA") ? cargarFarmacia(clinicaId, hoy) : null;

        Long emergenciasHoy = permisos.contains("EMERGENCIA_247")
                ? (long) cobros.fechasPrimerCierre(clinicaId, ModuloCuentaHospitalaria.EMERGENCIA,
                        hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay()).size()
                : null;
        return new Resumen(pacientesVistos, ocupacion, emergenciasHoy, farmacia);
    }

    private Long contarPacientesVistos(Long clinicaId, LocalDate hoy, Set<?> permisos) {
        if (!permisos.contains("PACIENTES")) return null;

        var modulos = EnumSet.noneOf(ModuloCuentaHospitalaria.class);
        if (permisos.contains("CIRUGIA_MENOR")) modulos.add(ModuloCuentaHospitalaria.CIRUGIA_MENOR);
        if (permisos.contains("GASTOS_MEDICOS")) modulos.add(ModuloCuentaHospitalaria.GASTOS_MEDICOS);
        if (permisos.contains("EMERGENCIA_247")) modulos.add(ModuloCuentaHospitalaria.EMERGENCIA);
        if (modulos.isEmpty()) return null;

        Set<Long> pacientesRegistrados = new HashSet<>();
        Set<String> dpiRegistrados = new HashSet<>();
        Set<String> dpiSinRegistro = new HashSet<>();
        long cuentasSinIdentificacion = 0;
        for (var paciente : cobros.pacientesDePrimerosCierres(
                clinicaId, modulos, hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay())) {
            String dpi = paciente.getDpi() == null ? "" : paciente.getDpi().replaceAll("\\s+", "");
            if (paciente.getPacienteId() != null) {
                pacientesRegistrados.add(paciente.getPacienteId());
                if (!dpi.isEmpty()) dpiRegistrados.add(dpi);
            } else if (!dpi.isEmpty()) {
                dpiSinRegistro.add(dpi);
            } else {
                cuentasSinIdentificacion++;
            }
        }
        dpiSinRegistro.removeAll(dpiRegistrados);
        return cuentasSinIdentificacion + pacientesRegistrados.size() + dpiSinRegistro.size();
    }

    private Ocupacion cargarOcupacion() {
        // El catálogo operativo es el mismo que muestra Habitaciones.
        var catalogo = habitaciones.listar();
        long ocupadas = 0;
        long disponibles = 0;
        for (var habitacion : catalogo) {
            Estado estado = habitacion.getEstado();
            if (estado == Estado.OCUPADA) ocupadas++;
            if (estado == Estado.DISPONIBLE) disponibles++;
        }
        return new Ocupacion(catalogo.size(), ocupadas, disponibles);
    }

    private Farmacia cargarFarmacia(Long clinicaId, LocalDate hoy) {
        return cajas.findByClinica_IdAndFecha(clinicaId, hoy)
                .map(caja -> caja.isAbierta()
                        ? new Farmacia("Abierta", true, caja.getAbiertaAt())
                        : new Farmacia("Cerrada", false, caja.getCerradaAt()))
                .orElseGet(() -> new Farmacia("Sin apertura", false, null));
    }

    public record Resumen(Long pacientesVistos, Ocupacion ocupacion, Long emergenciasHoy, Farmacia farmacia) {
    }

    public record Ocupacion(int total, long ocupadas, long disponibles) {
    }

    public record Farmacia(String estado, boolean abierta, LocalDateTime hora) {
    }
}
