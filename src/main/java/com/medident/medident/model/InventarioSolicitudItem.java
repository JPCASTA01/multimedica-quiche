package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "inventario_solicitud_item")
public class InventarioSolicitudItem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "solicitud_id", nullable = false)
    private InventarioSolicitud solicitud;
    @Column(nullable = false)
    private Long medicamentoId;
    @Column(nullable = false, length = 180)
    private String nombre;
    @Column(length = 120)
    private String presentacion;
    @Column(nullable = false)
    private Integer cantidadSolicitada;
    
    private Integer cantidadAprobada;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public InventarioSolicitud getSolicitud() { return solicitud; }
    public void setSolicitud(InventarioSolicitud value) { this.solicitud = value; }
    public Long getMedicamentoId() { return medicamentoId; }
    public void setMedicamentoId(Long value) { this.medicamentoId = value; }
    public String getNombre() { return nombre; }
    public void setNombre(String value) { this.nombre = value; }
    public String getPresentacion() { return presentacion; }
    public void setPresentacion(String value) { this.presentacion = value; }
    public Integer getCantidadSolicitada() { return cantidadSolicitada; }
    public void setCantidadSolicitada(Integer value) { this.cantidadSolicitada = value; }
    public Integer getCantidadAprobada() { return cantidadAprobada; }
    public void setCantidadAprobada(Integer value) { this.cantidadAprobada = value; }
}

