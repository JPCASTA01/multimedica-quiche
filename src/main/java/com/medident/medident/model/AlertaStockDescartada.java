package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "alertas_stock_descartadas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_alerta_stock_medicamento", columnNames = {"medicamento_id"})
        }
)
public class AlertaStockDescartada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false)
    private Integer stockActualSnapshot;

    @Column(nullable = false)
    private Integer stockMinimoSnapshot;

    @Column(nullable = false)
    private LocalDateTime fechaDescartada = LocalDateTime.now();

    public AlertaStockDescartada() {
    }

    public Long getId() {
        return id;
    }

    public Medicamento getMedicamento() {
        return medicamento;
    }

    public void setMedicamento(Medicamento medicamento) {
        this.medicamento = medicamento;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Integer getStockActualSnapshot() {
        return stockActualSnapshot;
    }

    public void setStockActualSnapshot(Integer stockActualSnapshot) {
        this.stockActualSnapshot = stockActualSnapshot;
    }

    public Integer getStockMinimoSnapshot() {
        return stockMinimoSnapshot;
    }

    public void setStockMinimoSnapshot(Integer stockMinimoSnapshot) {
        this.stockMinimoSnapshot = stockMinimoSnapshot;
    }

    public LocalDateTime getFechaDescartada() {
        return fechaDescartada;
    }

    public void setFechaDescartada(LocalDateTime fechaDescartada) {
        this.fechaDescartada = fechaDescartada;
    }
}