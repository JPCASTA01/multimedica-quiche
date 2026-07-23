package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "inventario_fisico_hijo_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inv_fisico_hijo_clinica_padre_tipo",
                columnNames = {"clinica_id", "parent_medicamento_id", "tipo"}
        )
)
public class InventarioFisicoHijoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_medicamento_id", nullable = false)
    private Medicamento parentMedicamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoInventarioFisicoHijo tipo;

    @Column(nullable = false)
    private Integer stockActual = 0;

    @Column(nullable = false)
    private Integer stockMinimo = 0;

    @Column(nullable = false)
    private boolean alertasActivas;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    public Long getId() {
        return id;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }

    public Medicamento getParentMedicamento() {
        return parentMedicamento;
    }

    public void setParentMedicamento(Medicamento parentMedicamento) {
        this.parentMedicamento = parentMedicamento;
    }

    public TipoInventarioFisicoHijo getTipo() {
        return tipo;
    }

    public void setTipo(TipoInventarioFisicoHijo tipo) {
        this.tipo = tipo;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer stockActual) {
        this.stockActual = stockActual != null ? Math.max(stockActual, 0) : 0;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo != null ? Math.max(stockMinimo, 0) : 0;
    }

    public boolean isAlertasActivas() {
        return alertasActivas;
    }

    public void setAlertasActivas(boolean alertasActivas) {
        this.alertasActivas = alertasActivas;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
