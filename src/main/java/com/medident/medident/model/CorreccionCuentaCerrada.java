package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "correccion_cuenta_cerrada", indexes = {
        @Index(name = "ix_correccion_cuenta_origen", columnList = "tipo_cuenta,cuenta_clave,fecha_hora")
})
public class CorreccionCuentaCerrada {

    public enum TipoCuenta { HOSPITALARIA, FARMACIA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_cuenta", nullable = false, length = 24)
    private TipoCuenta tipoCuenta;

    @Column(name = "cuenta_clave", nullable = false, length = 80)
    private String cuentaClave;

    @Column(name = "estado_antes_json", nullable = false, columnDefinition = "TEXT")
    private String estadoAntesJson;

    @Column(name = "estado_despues_json", nullable = false, columnDefinition = "TEXT")
    private String estadoDespuesJson;

    @Column(name = "diferencia_json", nullable = false, columnDefinition = "TEXT")
    private String diferenciaJson;

    @Column(name = "total_antes", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAntes = BigDecimal.ZERO;

    @Column(name = "total_despues", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalDespues = BigDecimal.ZERO;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_usuario_id", nullable = false)
    private Usuario adminUsuario;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_usuario_id", nullable = false)
    private Usuario operadorUsuario;

    @Column(name = "admin_nombre", nullable = false, length = 120)
    private String adminNombre;

    @Column(name = "operador_nombre", nullable = false, length = 120)
    private String operadorNombre;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    public Long getId() { return id; }
    public TipoCuenta getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(TipoCuenta tipoCuenta) { this.tipoCuenta = tipoCuenta; }
    public String getCuentaClave() { return cuentaClave; }
    public void setCuentaClave(String cuentaClave) { this.cuentaClave = cuentaClave; }
    public String getEstadoAntesJson() { return estadoAntesJson; }
    public void setEstadoAntesJson(String estadoAntesJson) { this.estadoAntesJson = estadoAntesJson; }
    public String getEstadoDespuesJson() { return estadoDespuesJson; }
    public void setEstadoDespuesJson(String estadoDespuesJson) { this.estadoDespuesJson = estadoDespuesJson; }
    public String getDiferenciaJson() { return diferenciaJson; }
    public void setDiferenciaJson(String diferenciaJson) { this.diferenciaJson = diferenciaJson; }
    public BigDecimal getTotalAntes() { return totalAntes; }
    public void setTotalAntes(BigDecimal totalAntes) { this.totalAntes = totalAntes; }
    public BigDecimal getTotalDespues() { return totalDespues; }
    public void setTotalDespues(BigDecimal totalDespues) { this.totalDespues = totalDespues; }
    public Usuario getAdminUsuario() { return adminUsuario; }
    public void setAdminUsuario(Usuario adminUsuario) { this.adminUsuario = adminUsuario; }
    public Usuario getOperadorUsuario() { return operadorUsuario; }
    public void setOperadorUsuario(Usuario operadorUsuario) { this.operadorUsuario = operadorUsuario; }
    public String getAdminNombre() { return adminNombre; }
    public void setAdminNombre(String adminNombre) { this.adminNombre = adminNombre; }
    public String getOperadorNombre() { return operadorNombre; }
    public void setOperadorNombre(String operadorNombre) { this.operadorNombre = operadorNombre; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }

    @PrePersist
    void prePersist() {
        if (fechaHora == null) fechaHora = LocalDateTime.now();
        if (estadoAntesJson == null) estadoAntesJson = "{}";
        if (estadoDespuesJson == null) estadoDespuesJson = "{}";
        if (diferenciaJson == null) diferenciaJson = "{}";
        if (totalAntes == null) totalAntes = BigDecimal.ZERO;
        if (totalDespues == null) totalDespues = BigDecimal.ZERO;
    }
}
