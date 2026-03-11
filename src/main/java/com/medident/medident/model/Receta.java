package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "recetas")
public class Receta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Paciente al que pertenece la receta
    @ManyToOne(optional = false)
    private Paciente paciente;

    // Doctor que emitió la receta (usuario logueado)
    @ManyToOne(optional = false)
    private Usuario doctor;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDate fechaCreacion;

    @Lob
    @Column(name = "contenido", nullable = false)
    private String contenido;

    @Column(name = "proxima_cita")
    private LocalDate proximaCita;

    @PrePersist
    public void prePersist() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDate.now();
        }
    }

    // ===== GETTERS & SETTERS =====

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public Usuario getDoctor() {
        return doctor;
    }

    public void setDoctor(Usuario doctor) {
        this.doctor = doctor;
    }

    public LocalDate getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDate fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public LocalDate getProximaCita() {
        return proximaCita;
    }

    public void setProximaCita(LocalDate proximaCita) {
        this.proximaCita = proximaCita;
    }
}
