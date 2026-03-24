package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "usuario_turno_24_horas",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_usuario_turno_24h_usuario_inicio_fin",
                        columnNames = {"usuario_id", "inicio", "fin"}
                )
        }
)
public class UsuarioTurno24Horas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "inicio", nullable = false)
    private LocalDateTime inicio;

    @Column(name = "fin", nullable = false)
    private LocalDateTime fin;

    public UsuarioTurno24Horas() {
    }

    public UsuarioTurno24Horas(Usuario usuario, LocalDateTime inicio, LocalDateTime fin) {
        this.usuario = usuario;
        this.inicio = inicio;
        this.fin = fin;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public void setFin(LocalDateTime fin) {
        this.fin = fin;
    }

    @Transient
    public boolean estaActivo(LocalDateTime fechaHora) {
        if (fechaHora == null || inicio == null || fin == null) {
            return false;
        }
        return !fechaHora.isBefore(inicio) && !fechaHora.isAfter(fin);
    }
}