package com.medident.medident.model;

import jakarta.persistence.*;

@Entity
@Table(name = "doctores")
public class Doctor {

    public enum ColorAgenda {
        AZUL_OSCURO,
        VERDE_OSCURO,
        MORADO_OSCURO,
        VINO,
        NARANJA_QUEMADO,
        TEAL_OSCURO,
        GRIS_GRAFITO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    private String telefono;

    private String correo;

    private String especialidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_agenda", nullable = false)
    private ColorAgenda colorAgenda = ColorAgenda.AZUL_OSCURO;

    @Column(nullable = false)
    private Boolean activo = true;

    public Doctor() {
    }

    public Doctor(String nombre,
                  String telefono,
                  String correo,
                  String especialidad,
                  ColorAgenda colorAgenda,
                  Boolean activo) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.correo = correo;
        this.especialidad = especialidad;
        this.colorAgenda = colorAgenda != null ? colorAgenda : ColorAgenda.AZUL_OSCURO;
        this.activo = activo != null ? activo : Boolean.TRUE;
    }

    @PrePersist
    @PreUpdate
    private void normalizar() {
        if (this.nombre != null) {
            this.nombre = this.nombre.trim();
        }
        if (this.telefono != null) {
            this.telefono = this.telefono.trim();
        }
        if (this.correo != null) {
            this.correo = this.correo.trim();
        }
        if (this.especialidad != null) {
            this.especialidad = this.especialidad.trim();
        }
        if (this.colorAgenda == null) {
            this.colorAgenda = ColorAgenda.AZUL_OSCURO;
        }
        if (this.activo == null) {
            this.activo = Boolean.TRUE;
        }
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(String especialidad) {
        this.especialidad = especialidad;
    }

    public ColorAgenda getColorAgenda() {
        return colorAgenda;
    }

    public void setColorAgenda(ColorAgenda colorAgenda) {
        this.colorAgenda = colorAgenda;
    }

    public Boolean getActivo() {
        return activo;
    }

    public boolean isActivo() {
        return Boolean.TRUE.equals(activo);
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}