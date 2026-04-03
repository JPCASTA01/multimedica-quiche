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

    @Column(name = "colegiado")
    private String colegiado;

    @Column(name = "subespecialidad")
    private String subespecialidad;

    @Column(name = "clinica")
    private String clinica;

    @Column(name = "observaciones", length = 1000)
    private String observaciones;

    @Column(name = "pin_hash")
    private String pinHash;

    @Column(name = "pin_configurado", nullable = false)
    private Boolean pinConfigurado = false;

    @Column(name = "firma_path")
    private String firmaPath;

    @Column(name = "sello_path")
    private String selloPath;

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
                  String colegiado,
                  String subespecialidad,
                  String clinica,
                  String observaciones,
                  String pinHash,
                  Boolean pinConfigurado,
                  String firmaPath,
                  String selloPath,
                  ColorAgenda colorAgenda,
                  Boolean activo) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.correo = correo;
        this.especialidad = especialidad;
        this.colegiado = colegiado;
        this.subespecialidad = subespecialidad;
        this.clinica = clinica;
        this.observaciones = observaciones;
        this.pinHash = pinHash;
        this.pinConfigurado = pinConfigurado != null ? pinConfigurado : Boolean.FALSE;
        this.firmaPath = firmaPath;
        this.selloPath = selloPath;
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
        if (this.colegiado != null) {
            this.colegiado = this.colegiado.trim();
        }
        if (this.subespecialidad != null) {
            this.subespecialidad = this.subespecialidad.trim();
        }
        if (this.clinica != null) {
            this.clinica = this.clinica.trim();
        }
        if (this.observaciones != null) {
            this.observaciones = this.observaciones.trim();
        }
        if (this.firmaPath != null) {
            this.firmaPath = this.firmaPath.trim();
        }
        if (this.selloPath != null) {
            this.selloPath = this.selloPath.trim();
        }
        if (this.colorAgenda == null) {
            this.colorAgenda = ColorAgenda.AZUL_OSCURO;
        }
        if (this.activo == null) {
            this.activo = Boolean.TRUE;
        }
        if (this.pinConfigurado == null) {
            this.pinConfigurado = Boolean.FALSE;
        }
        if (this.pinHash == null || this.pinHash.isBlank()) {
            this.pinHash = null;
            this.pinConfigurado = Boolean.FALSE;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getColegiado() {
        return colegiado;
    }

    public void setColegiado(String colegiado) {
        this.colegiado = colegiado;
    }

    public String getSubespecialidad() {
        return subespecialidad;
    }

    public void setSubespecialidad(String subespecialidad) {
        this.subespecialidad = subespecialidad;
    }

    public String getClinica() {
        return clinica;
    }

    public void setClinica(String clinica) {
        this.clinica = clinica;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getPinHash() {
        return pinHash;
    }

    public void setPinHash(String pinHash) {
        this.pinHash = pinHash;
    }

    public Boolean getPinConfigurado() {
        return pinConfigurado;
    }

    public boolean isPinConfigurado() {
        return Boolean.TRUE.equals(pinConfigurado);
    }

    public void setPinConfigurado(Boolean pinConfigurado) {
        this.pinConfigurado = pinConfigurado;
    }

    public String getFirmaPath() {
        return firmaPath;
    }

    public void setFirmaPath(String firmaPath) {
        this.firmaPath = firmaPath;
    }

    public String getSelloPath() {
        return selloPath;
    }

    public void setSelloPath(String selloPath) {
        this.selloPath = selloPath;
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