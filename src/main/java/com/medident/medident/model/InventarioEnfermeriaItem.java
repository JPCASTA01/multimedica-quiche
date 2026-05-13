package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "inventario_enfermeria_items",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_inv_enfermeria_medicamento", columnNames = "medicamento_id")
        }
)
public class InventarioEnfermeriaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @Column(nullable = false)
    private Integer stockEnfermeria = 0;

    @Column(name = "parent_medicamento_id")
    private Long parentMedicamentoId;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    public InventarioEnfermeriaItem() {
    }

    public InventarioEnfermeriaItem(Medicamento medicamento, Integer stockEnfermeria) {
        this.medicamento = medicamento;
        this.stockEnfermeria = stockEnfermeria != null ? stockEnfermeria : 0;
        this.fechaRegistro = LocalDateTime.now();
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

    public Integer getStockEnfermeria() {
        return stockEnfermeria;
    }

    public void setStockEnfermeria(Integer stockEnfermeria) {
        this.stockEnfermeria = stockEnfermeria != null ? stockEnfermeria : 0;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public Long getParentMedicamentoId() {
        return parentMedicamentoId;
    }

    public void setParentMedicamentoId(Long parentMedicamentoId) {
        this.parentMedicamentoId = parentMedicamentoId;
    }
}
