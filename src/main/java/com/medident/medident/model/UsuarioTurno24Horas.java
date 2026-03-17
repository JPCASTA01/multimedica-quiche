package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(
        name = "usuario_turno_24_horas",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_usuario_turno_24h_usuario_fecha", columnNames = {"usuario_id", "fecha"})
        }
)
public class UsuarioTurno24Horas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    public UsuarioTurno24Horas() {
    }

    public UsuarioTurno24Horas(Usuario usuario, LocalDate fecha) {
        this.usuario = usuario;
        this.fecha = fecha;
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

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }
}