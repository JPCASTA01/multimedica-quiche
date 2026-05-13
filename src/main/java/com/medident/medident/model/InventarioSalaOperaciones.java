package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "inventario_sala_operaciones")
public class InventarioSalaOperaciones {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String presentacion;
    private Integer stockActual;
    private Integer stockMinimo;
    @Column(name = "parent_medicamento_id")
    private Long parentMedicamentoId;

    @Column(precision = 10, scale = 2)
    private BigDecimal costo;

    @Column(precision = 10, scale = 2)
    private BigDecimal precioVenta;

    @Column(precision = 5, scale = 2)
    private BigDecimal porcentajeGanancia;

    private String lote;
    private LocalDate fechaVencimiento;

    private boolean activo = true;

    @ManyToOne
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    public InventarioSalaOperaciones() {
    }

    public InventarioSalaOperaciones(String nombre,
                                     String presentacion,
                                     Integer stockActual,
                                     Integer stockMinimo,
                                     BigDecimal costo,
                                     Proveedor proveedor) {
        this.nombre = nombre;
        this.presentacion = presentacion;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.costo = costo;
        this.precioVenta = costo;
        this.porcentajeGanancia = BigDecimal.ZERO;
        this.proveedor = proveedor;
        this.activo = true;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer stockActual) {
        this.stockActual = stockActual;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public Long getParentMedicamentoId() {
        return parentMedicamentoId;
    }

    public void setParentMedicamentoId(Long parentMedicamentoId) {
        this.parentMedicamentoId = parentMedicamentoId;
    }

    public BigDecimal getCosto() {
        return costo;
    }

    public void setCosto(BigDecimal costo) {
        this.costo = costo;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
    }

    public BigDecimal getPorcentajeGanancia() {
        return porcentajeGanancia;
    }

    public void setPorcentajeGanancia(BigDecimal porcentajeGanancia) {
        this.porcentajeGanancia = porcentajeGanancia;
    }

    public String getLote() {
        return lote;
    }

    public void setLote(String lote) {
        this.lote = lote;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }
}
