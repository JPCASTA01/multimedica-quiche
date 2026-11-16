package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "medicamentos")
public class Medicamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long version;

    private String nombre;
    private String presentacion;
    private Integer stockActual;
    private Integer stockMinimo;

    @Column(precision = 10, scale = 2)
    private BigDecimal costo;

    @Column(precision = 10, scale = 2)
    private BigDecimal precioVenta;

    @Column(precision = 5, scale = 2)
    private BigDecimal porcentajeGanancia;

    private String lote;
    private LocalDate fechaVencimiento;

    private boolean activo = true;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean eliminado;

    public boolean isEliminado() { return eliminado; }

    public void setEliminado(boolean eliminado) { this.eliminado = eliminado; }

    public void validarDisponible() {
        if (eliminado || !activo) {
            throw new IllegalArgumentException("El medicamento fue retirado y no está disponible para agregar.");
        }
    }

    // NUEVO: tipo de farmacia
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_farmacia")
    private TipoFarmacia tipoFarmacia = TipoFarmacia.PUBLICO;

    @ManyToOne
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    @ManyToOne
    @JoinColumn(name = "clinica_id")
    private Clinica clinica;

    public Medicamento() {
    }

    /**
     * Constructor que ya usábamos en el DataLoader.
     * El parámetro precioReferencia ahora lo uso como costo
     * y por defecto dejo misma cantidad en precioVenta.
     */
    public Medicamento(String nombre,
                       String presentacion,
                       Integer stockActual,
                       Integer stockMinimo,
                       BigDecimal precioReferencia,
                       Proveedor proveedor,
                       Clinica clinica) {
        this.nombre = nombre;
        this.presentacion = presentacion;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.costo = precioReferencia;
        this.precioVenta = precioReferencia;
        this.porcentajeGanancia = BigDecimal.ZERO;
        this.proveedor = proveedor;
        this.clinica = clinica;
        this.activo = true;

        // por compatibilidad: si no se define, cae en PUBLICO
        this.tipoFarmacia = TipoFarmacia.PUBLICO;
    }

    // ===== GETTERS & SETTERS =====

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

    public TipoFarmacia getTipoFarmacia() {
        return tipoFarmacia;
    }

    public void setTipoFarmacia(TipoFarmacia tipoFarmacia) {
        this.tipoFarmacia = tipoFarmacia;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }
}
