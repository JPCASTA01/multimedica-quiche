package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "login_rate_limit", indexes = {
        @Index(name = "idx_login_rl_tipo", columnList = "tipo"),
        @Index(name = "idx_login_rl_clave", columnList = "clave"),
        @Index(name = "idx_login_rl_bloqueado_hasta", columnList = "bloqueado_hasta"),
        @Index(name = "idx_login_rl_tipo_clave", columnList = "tipo, clave", unique = true)
})
public class LoginRateLimit {

    public enum TipoRegistro {
        USUARIO,
        IP,
        API
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoRegistro tipo;

    @Column(name = "clave", nullable = false, length = 160)
    private String clave;

    @Column(name = "intentos_fallidos", nullable = false)
    private Integer intentosFallidos = 0;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "ultimo_intento_fallido")
    private LocalDateTime ultimoIntentoFallido;

    @Column(name = "ultimo_login_exitoso")
    private LocalDateTime ultimoLoginExitoso;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public LoginRateLimit() {
    }

    @PrePersist
    public void prePersist() {
        LocalDateTime ahora = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = ahora;
        }
        if (updatedAt == null) {
            updatedAt = ahora;
        }
        if (intentosFallidos == null) {
            intentosFallidos = 0;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
        if (intentosFallidos == null) {
            intentosFallidos = 0;
        }
    }

    public Long getId() {
        return id;
    }

    public TipoRegistro getTipo() {
        return tipo;
    }

    public void setTipo(TipoRegistro tipo) {
        this.tipo = tipo;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public Integer getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(Integer intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(LocalDateTime bloqueadoHasta) {
        this.bloqueadoHasta = bloqueadoHasta;
    }

    public LocalDateTime getUltimoIntentoFallido() {
        return ultimoIntentoFallido;
    }

    public void setUltimoIntentoFallido(LocalDateTime ultimoIntentoFallido) {
        this.ultimoIntentoFallido = ultimoIntentoFallido;
    }

    public LocalDateTime getUltimoLoginExitoso() {
        return ultimoLoginExitoso;
    }

    public void setUltimoLoginExitoso(LocalDateTime ultimoLoginExitoso) {
        this.ultimoLoginExitoso = ultimoLoginExitoso;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
