package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "caja_farmacia",
        uniqueConstraints = @UniqueConstraint(columnNames = {"clinica_id", "fecha"}))
public class CajaFarmacia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal efectivoInicial = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalEfectivo = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalTarjeta = BigDecimal.ZERO;

    // ✅ NUEVO: total por transferencia
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalTransferencia = BigDecimal.ZERO;

    // ✅ NUEVO: montos contados al cierre
    @Column(precision = 12, scale = 2)
    private BigDecimal efectivoContado;

    @Column(precision = 12, scale = 2)
    private BigDecimal tarjetaContado;

    @Column(precision = 12, scale = 2)
    private BigDecimal transferenciaContado;

    // ✅ NUEVO: desfases (contado - esperado)
    @Column(precision = 12, scale = 2)
    private BigDecimal desfaseEfectivo;

    @Column(precision = 12, scale = 2)
    private BigDecimal desfaseTarjeta;

    @Column(precision = 12, scale = 2)
    private BigDecimal desfaseTransferencia;

    @Column(nullable = false)
    private boolean abierta = false;

    private LocalDateTime abiertaAt;
    private LocalDateTime cerradaAt;

    public Long getId() { return id; }

    public Clinica getClinica() { return clinica; }
    public void setClinica(Clinica clinica) { this.clinica = clinica; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public BigDecimal getEfectivoInicial() { return efectivoInicial; }
    public void setEfectivoInicial(BigDecimal efectivoInicial) {
        this.efectivoInicial = (efectivoInicial == null) ? BigDecimal.ZERO : efectivoInicial;
    }

    public BigDecimal getTotalEfectivo() { return totalEfectivo; }
    public void setTotalEfectivo(BigDecimal totalEfectivo) {
        this.totalEfectivo = (totalEfectivo == null) ? BigDecimal.ZERO : totalEfectivo;
    }

    public BigDecimal getTotalTarjeta() { return totalTarjeta; }
    public void setTotalTarjeta(BigDecimal totalTarjeta) {
        this.totalTarjeta = (totalTarjeta == null) ? BigDecimal.ZERO : totalTarjeta;
    }

    public BigDecimal getTotalTransferencia() { return totalTransferencia; }
    public void setTotalTransferencia(BigDecimal totalTransferencia) {
        this.totalTransferencia = (totalTransferencia == null) ? BigDecimal.ZERO : totalTransferencia;
    }

    public BigDecimal getEfectivoContado() { return efectivoContado; }
    public void setEfectivoContado(BigDecimal efectivoContado) { this.efectivoContado = efectivoContado; }

    public BigDecimal getTarjetaContado() { return tarjetaContado; }
    public void setTarjetaContado(BigDecimal tarjetaContado) { this.tarjetaContado = tarjetaContado; }

    public BigDecimal getTransferenciaContado() { return transferenciaContado; }
    public void setTransferenciaContado(BigDecimal transferenciaContado) { this.transferenciaContado = transferenciaContado; }

    public BigDecimal getDesfaseEfectivo() { return desfaseEfectivo; }
    public void setDesfaseEfectivo(BigDecimal desfaseEfectivo) { this.desfaseEfectivo = desfaseEfectivo; }

    public BigDecimal getDesfaseTarjeta() { return desfaseTarjeta; }
    public void setDesfaseTarjeta(BigDecimal desfaseTarjeta) { this.desfaseTarjeta = desfaseTarjeta; }

    public BigDecimal getDesfaseTransferencia() { return desfaseTransferencia; }
    public void setDesfaseTransferencia(BigDecimal desfaseTransferencia) { this.desfaseTransferencia = desfaseTransferencia; }

    public boolean isAbierta() { return abierta; }
    public void setAbierta(boolean abierta) { this.abierta = abierta; }

    public LocalDateTime getAbiertaAt() { return abiertaAt; }
    public void setAbiertaAt(LocalDateTime abiertaAt) { this.abiertaAt = abiertaAt; }

    public LocalDateTime getCerradaAt() { return cerradaAt; }
    public void setCerradaAt(LocalDateTime cerradaAt) { this.cerradaAt = cerradaAt; }

    @Transient
    public BigDecimal getEfectivoEsperado() {
        return (efectivoInicial == null ? BigDecimal.ZERO : efectivoInicial)
                .add(totalEfectivo == null ? BigDecimal.ZERO : totalEfectivo);
    }
}
