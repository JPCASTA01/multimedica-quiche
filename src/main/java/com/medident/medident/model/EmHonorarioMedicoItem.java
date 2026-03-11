package com.medident.medident.model;

import java.math.BigDecimal;

public class EmHonorarioMedicoItem {

    private Long id;
    private String doctorNombre;
    private String cargo;
    private BigDecimal monto;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDoctorNombre() { return doctorNombre; }
    public void setDoctorNombre(String doctorNombre) { this.doctorNombre = doctorNombre; }

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }

    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
}
