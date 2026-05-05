package com.medident.medident.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class GmHonorarioMedicoItem {

    public static final String ORIGEN_MANUAL = "MANUAL";
    public static final String ORIGEN_BASE_DOCTORES = "BASE_DOCTORES";

    private Long id;
    private Long doctorId;
    private String doctorNombre;
    private String cargo;
    private String origen = ORIGEN_MANUAL;
    private BigDecimal monto = BigDecimal.ZERO;
    private LocalDateTime fechaAgregado;

    public GmHonorarioMedicoItem() {}

    public GmHonorarioMedicoItem(Long id, Long doctorId, String doctorNombre, String cargo, String origen, BigDecimal monto) {
        this.id = id;
        this.doctorId = doctorId;
        this.doctorNombre = doctorNombre;
        this.cargo = cargo;
        this.origen = origen;
        this.monto = (monto == null ? BigDecimal.ZERO : monto);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }

    public String getDoctorNombre() { return doctorNombre; }
    public void setDoctorNombre(String doctorNombre) { this.doctorNombre = doctorNombre; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public BigDecimal getMonto() { return (monto == null ? BigDecimal.ZERO : monto); }
    public void setMonto(BigDecimal monto) { this.monto = (monto == null ? BigDecimal.ZERO : monto); }

    public LocalDateTime getFechaAgregado() { return fechaAgregado; }
    public void setFechaAgregado(LocalDateTime fechaAgregado) { this.fechaAgregado = fechaAgregado; }
}
