package com.medident.medident.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "inventario_requerimiento_item",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_inventario_requerimiento_item_medicamento",
                columnNames = {"requerimiento_id", "medicamento_padre_id"}
        )
)
public class InventarioRequerimientoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requerimiento_id", nullable = false)
    private InventarioRequerimiento requerimiento;

    @Column(name = "medicamento_padre_id", nullable = false)
    private Long medicamentoPadreId;

    @Column(name = "medicamento_nombre", nullable = false, length = 180)
    private String medicamentoNombre;

    @Column(name = "medicamento_presentacion", length = 120)
    private String medicamentoPresentacion;

    @Column(nullable = false)
    private Integer cantidad;

    @PrePersist
    private void prePersist() {
        medicamentoNombre = clean(medicamentoNombre);
        medicamentoPresentacion = clean(medicamentoPresentacion);
        if (cantidad == null) {
            cantidad = 0;
        }
    }

    public Long getId() {
        return id;
    }

    public InventarioRequerimiento getRequerimiento() {
        return requerimiento;
    }

    public void setRequerimiento(InventarioRequerimiento requerimiento) {
        this.requerimiento = requerimiento;
    }

    public Long getMedicamentoPadreId() {
        return medicamentoPadreId;
    }

    public void setMedicamentoPadreId(Long medicamentoPadreId) {
        this.medicamentoPadreId = medicamentoPadreId;
    }

    public String getMedicamentoNombre() {
        return medicamentoNombre;
    }

    public void setMedicamentoNombre(String medicamentoNombre) {
        this.medicamentoNombre = medicamentoNombre;
    }

    public String getMedicamentoPresentacion() {
        return medicamentoPresentacion;
    }

    public void setMedicamentoPresentacion(String medicamentoPresentacion) {
        this.medicamentoPresentacion = medicamentoPresentacion;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    private String clean(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
