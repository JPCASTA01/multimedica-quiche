package com.medident.medident.model;

import java.math.BigDecimal;

public class EmGastoFarmaciaItem {

    private Long id;
    private Long medicamentoId;
    private String nombre;
    private String presentacion;
    private BigDecimal precioUnitario;
    private Integer cantidad;

    // NUEVO: origen del item
    // ENFERMERIA = vino del inventario de enfermeria
    // INTERNA    = agregado ya dentro de gastos medicos / flujo interno
    private String origen;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMedicamentoId() { return medicamentoId; }
    public void setMedicamentoId(Long medicamentoId) { this.medicamentoId = medicamentoId; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getPresentacion() { return presentacion; }
    public void setPresentacion(String presentacion) { this.presentacion = presentacion; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public boolean isOrigenEnfermeria() {
        return "ENFERMERIA".equalsIgnoreCase(origen);
    }
}