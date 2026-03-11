package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "imagenes_paciente")
public class ImagenPaciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    // Ruta relativa del archivo dentro de la carpeta uploads (por ejemplo "laboratorios/123_archivo.jpg")
    private String nombreArchivo;

    @Enumerated(EnumType.STRING)
    private TipoImagen tipo;

    @ManyToOne
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    private LocalDateTime fechaSubida;

    public ImagenPaciente() {
    }

    public ImagenPaciente(String titulo,
                          String nombreArchivo,
                          TipoImagen tipo,
                          Paciente paciente,
                          LocalDateTime fechaSubida) {
        this.titulo = titulo;
        this.nombreArchivo = nombreArchivo;
        this.tipo = tipo;
        this.paciente = paciente;
        this.fechaSubida = fechaSubida;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    public TipoImagen getTipo() {
        return tipo;
    }

    public void setTipo(TipoImagen tipo) {
        this.tipo = tipo;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public LocalDateTime getFechaSubida() {
        return fechaSubida;
    }

    public void setFechaSubida(LocalDateTime fechaSubida) {
        this.fechaSubida = fechaSubida;
    }
}
