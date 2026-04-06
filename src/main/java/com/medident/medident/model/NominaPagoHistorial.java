package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "nomina_pago_historial")
public class NominaPagoHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long personalId;

    @Column(length = 180, nullable = false)
    private String personalNombre;

    @Column(length = 180, nullable = false)
    private String correo;

    @Column(length = 160, nullable = false)
    private String puesto;

    @Column(nullable = false)
    private LocalDate periodoDesde;

    @Column(nullable = false)
    private LocalDate periodoHasta;

    @Column(nullable = false)
    private LocalDateTime fechaConfirmacion;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal sueldoBase = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal bono = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal horasExtra = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal descuentos = BigDecimal.ZERO;

    private Integer turnosPagados = 0;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal montoPorTurno = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal totalNeto = BigDecimal.ZERO;

    @Column(length = 30, nullable = false)
    private String metodoCalculo;

    @Column(nullable = false)
    private Boolean boletaEnviada = false;

    @PrePersist
    @PreUpdate
    private void normalize() {
        personalNombre = clean(personalNombre);
        correo = clean(correo);
        puesto = clean(puesto);
        metodoCalculo = clean(metodoCalculo);

        if (fechaConfirmacion == null) fechaConfirmacion = LocalDateTime.now();
        if (sueldoBase == null) sueldoBase = BigDecimal.ZERO;
        if (bono == null) bono = BigDecimal.ZERO;
        if (horasExtra == null) horasExtra = BigDecimal.ZERO;
        if (descuentos == null) descuentos = BigDecimal.ZERO;
        if (montoPorTurno == null) montoPorTurno = BigDecimal.ZERO;
        if (totalNeto == null) totalNeto = BigDecimal.ZERO;
        if (turnosPagados == null) turnosPagados = 0;
        if (boletaEnviada == null) boletaEnviada = false;
    }

    public Long getId() { return id; }
    public Long getPersonalId() { return personalId; }
    public void setPersonalId(Long personalId) { this.personalId = personalId; }
    public String getPersonalNombre() { return personalNombre; }
    public void setPersonalNombre(String personalNombre) { this.personalNombre = personalNombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPuesto() { return puesto; }
    public void setPuesto(String puesto) { this.puesto = puesto; }
    public LocalDate getPeriodoDesde() { return periodoDesde; }
    public void setPeriodoDesde(LocalDate periodoDesde) { this.periodoDesde = periodoDesde; }
    public LocalDate getPeriodoHasta() { return periodoHasta; }
    public void setPeriodoHasta(LocalDate periodoHasta) { this.periodoHasta = periodoHasta; }
    public LocalDateTime getFechaConfirmacion() { return fechaConfirmacion; }
    public void setFechaConfirmacion(LocalDateTime fechaConfirmacion) { this.fechaConfirmacion = fechaConfirmacion; }
    public BigDecimal getSueldoBase() { return sueldoBase == null ? BigDecimal.ZERO : sueldoBase; }
    public void setSueldoBase(BigDecimal sueldoBase) { this.sueldoBase = sueldoBase; }
    public BigDecimal getBono() { return bono == null ? BigDecimal.ZERO : bono; }
    public void setBono(BigDecimal bono) { this.bono = bono; }
    public BigDecimal getHorasExtra() { return horasExtra == null ? BigDecimal.ZERO : horasExtra; }
    public void setHorasExtra(BigDecimal horasExtra) { this.horasExtra = horasExtra; }
    public BigDecimal getDescuentos() { return descuentos == null ? BigDecimal.ZERO : descuentos; }
    public void setDescuentos(BigDecimal descuentos) { this.descuentos = descuentos; }
    public Integer getTurnosPagados() { return turnosPagados == null ? 0 : turnosPagados; }
    public void setTurnosPagados(Integer turnosPagados) { this.turnosPagados = turnosPagados; }
    public BigDecimal getMontoPorTurno() { return montoPorTurno == null ? BigDecimal.ZERO : montoPorTurno; }
    public void setMontoPorTurno(BigDecimal montoPorTurno) { this.montoPorTurno = montoPorTurno; }
    public BigDecimal getTotalNeto() { return totalNeto == null ? BigDecimal.ZERO : totalNeto; }
    public void setTotalNeto(BigDecimal totalNeto) { this.totalNeto = totalNeto; }
    public String getMetodoCalculo() { return metodoCalculo; }
    public void setMetodoCalculo(String metodoCalculo) { this.metodoCalculo = metodoCalculo; }
    public Boolean getBoletaEnviada() { return boletaEnviada; }
    public boolean isBoletaEnviada() { return Boolean.TRUE.equals(boletaEnviada); }
    public void setBoletaEnviada(Boolean boletaEnviada) { this.boletaEnviada = boletaEnviada; }

    private String clean(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
