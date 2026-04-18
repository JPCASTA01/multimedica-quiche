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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "conta_gasto_interno_item")
public class ContabilidadGastoInternoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 180, nullable = false)
    private String proveedor;

    @Column(length = 20, nullable = false)
    private String metodo;

    @Column(length = 20, nullable = false)
    private String tipoComprobante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private ContabilidadGastoInternoCategoria categoria;

    @Column(length = 260)
    private String descripcion;

    @Column(precision = 14, scale = 2, nullable = false)
    private BigDecimal monto = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    @PreUpdate
    private void normalize() {
        proveedor = clean(proveedor);
        descripcion = clean(descripcion);
        metodo = clean(metodo);
        tipoComprobante = clean(tipoComprobante);
        if (fechaRegistro == null) {
            fechaRegistro = LocalDateTime.now();
        }
        if (monto == null) {
            monto = BigDecimal.ZERO;
        }
    }

    public Long getId() {
        return id;
    }

    public String getProveedor() {
        return proveedor;
    }

    public void setProveedor(String proveedor) {
        this.proveedor = proveedor;
    }

    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(String metodo) {
        this.metodo = metodo;
    }

    public String getTipoComprobante() {
        return tipoComprobante;
    }

    public void setTipoComprobante(String tipoComprobante) {
        this.tipoComprobante = tipoComprobante;
    }

    public ContabilidadGastoInternoCategoria getCategoria() {
        return categoria;
    }

    public void setCategoria(ContabilidadGastoInternoCategoria categoria) {
        this.categoria = categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getMonto() {
        return monto == null ? BigDecimal.ZERO : monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
