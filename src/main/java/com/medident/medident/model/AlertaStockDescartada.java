package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "alertas_stock_descartadas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_alerta_stock_key", columnNames = {"alerta_key"})
        },
        indexes = {
                @Index(name = "idx_alerta_stock_key", columnList = "alerta_key"),
                @Index(name = "idx_alerta_stock_origen_ref", columnList = "inventario_origen, referencia_id")
        }
)
public class AlertaStockDescartada {

    public enum InventarioOrigen {
        FARMACIA_INTERNA,
        FARMACIA_PUBLICO,
        ENFERMERIA,
        SALA_OPERACIONES,
        USO_PACIENTE_INTERNO,
        CARRITO_ROJO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Clave única y estable de la alerta.
     * Ejemplos:
     * FARMACIA_INTERNA:15
     * FARMACIA_PUBLICO:42
     * ENFERMERIA:15
     * SALA_OPERACIONES:9
     */
    @Column(name = "alerta_key", nullable = false, length = 120, unique = true)
    private String alertaKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "inventario_origen", nullable = false, length = 40)
    private InventarioOrigen inventarioOrigen;

    /**
     * ID de la entidad origen:
     * - Medicamento.id para farmacia interna / público / enfermería
     * - InventarioSalaOperaciones.id para sala de operaciones
     */
    @Column(name = "referencia_id", nullable = false)
    private Long referenciaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "nombre_item_snapshot", length = 255)
    private String nombreItemSnapshot;

    @Column(name = "presentacion_snapshot", length = 255)
    private String presentacionSnapshot;

    @Column(name = "stock_actual_snapshot", nullable = false)
    private Integer stockActualSnapshot;

    @Column(name = "stock_minimo_snapshot", nullable = false)
    private Integer stockMinimoSnapshot;

    @Column(name = "fecha_descartada", nullable = false)
    private LocalDateTime fechaDescartada = LocalDateTime.now();

    public AlertaStockDescartada() {
    }

    public static String buildAlertaKey(InventarioOrigen origen, Long referenciaId) {
        if (origen == null) {
            throw new IllegalArgumentException("El origen de inventario no puede ser null.");
        }
        if (referenciaId == null) {
            throw new IllegalArgumentException("La referenciaId no puede ser null.");
        }
        return origen.name() + ":" + referenciaId;
    }

    public Long getId() {
        return id;
    }

    public String getAlertaKey() {
        return alertaKey;
    }

    public void setAlertaKey(String alertaKey) {
        this.alertaKey = alertaKey;
    }

    public InventarioOrigen getInventarioOrigen() {
        return inventarioOrigen;
    }

    public void setInventarioOrigen(InventarioOrigen inventarioOrigen) {
        this.inventarioOrigen = inventarioOrigen;
    }

    public Long getReferenciaId() {
        return referenciaId;
    }

    public void setReferenciaId(Long referenciaId) {
        this.referenciaId = referenciaId;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getNombreItemSnapshot() {
        return nombreItemSnapshot;
    }

    public void setNombreItemSnapshot(String nombreItemSnapshot) {
        this.nombreItemSnapshot = nombreItemSnapshot;
    }

    public String getPresentacionSnapshot() {
        return presentacionSnapshot;
    }

    public void setPresentacionSnapshot(String presentacionSnapshot) {
        this.presentacionSnapshot = presentacionSnapshot;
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
