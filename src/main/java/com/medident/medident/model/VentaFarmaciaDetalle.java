package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "venta_farmacia_detalle")
public class VentaFarmaciaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id", nullable = false)
    private VentaFarmacia venta;

    // ✅ IMPORTANTE:
    // Para detalles de "Insumo/Hospitalización" este campo va NULL (usamos snapshots).
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "medicamento_id", nullable = true)
    private Medicamento medicamento;

    @Column(nullable = false, length = 180)
    private String nombreSnapshot;

    @Column(length = 120)
    private String presentacionSnapshot;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario = BigDecimal.ZERO;

    @Column(nullable = false)
    private Integer cantidad = 1;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    public Long getId() { return id; }

    public VentaFarmacia getVenta() { return venta; }
    public void setVenta(VentaFarmacia venta) { this.venta = venta; }

    public Medicamento getMedicamento() { return medicamento; }
    public void setMedicamento(Medicamento medicamento) { this.medicamento = medicamento; }

    public String getNombreSnapshot() { return nombreSnapshot; }
    public void setNombreSnapshot(String nombreSnapshot) { this.nombreSnapshot = nombreSnapshot; }

    public String getPresentacionSnapshot() { return presentacionSnapshot; }
    public void setPresentacionSnapshot(String presentacionSnapshot) { this.presentacionSnapshot = presentacionSnapshot; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
