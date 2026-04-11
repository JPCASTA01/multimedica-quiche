package com.medident.medident.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_evento", indexes = {
        @Index(name = "idx_auditoria_fecha_hora", columnList = "fecha_hora"),
        @Index(name = "idx_auditoria_usuario_id", columnList = "usuario_id"),
        @Index(name = "idx_auditoria_modulo", columnList = "modulo"),
        @Index(name = "idx_auditoria_submodulo", columnList = "submodulo"),
        @Index(name = "idx_auditoria_entidad", columnList = "entidad"),
        @Index(name = "idx_auditoria_accion", columnList = "accion"),
        @Index(name = "idx_auditoria_resultado", columnList = "resultado")
})
public class AuditoriaEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "usuario_nombre", length = 140)
    private String usuarioNombre;

    @Column(name = "rol", length = 80)
    private String rol;

    @Column(name = "modulo", nullable = false, length = 80)
    private String modulo;

    @Column(name = "submodulo", length = 120)
    private String submodulo;

    @Column(name = "ruta", length = 180)
    private String ruta;

    @Column(name = "accion", nullable = false, length = 60)
    private String accion;

    @Column(name = "entidad", nullable = false, length = 80)
    private String entidad;

    @Column(name = "entidad_id", length = 80)
    private String entidadId;

    @Column(name = "entidad_etiqueta", length = 180)
    private String entidadEtiqueta;

    @Column(name = "resultado", nullable = false, length = 20)
    private String resultado;

    @Column(name = "ip", length = 80)
    private String ip;

    @Column(name = "resumen", nullable = false, length = 500)
    private String resumen;

    @Lob
    @Column(name = "detalle_json", columnDefinition = "TEXT")
    private String detalleJson;

    public Long getId() {
        return id;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getModulo() {
        return modulo;
    }

    public void setModulo(String modulo) {
        this.modulo = modulo;
    }

    public String getSubmodulo() {
        return submodulo;
    }

    public void setSubmodulo(String submodulo) {
        this.submodulo = submodulo;
    }

    public String getRuta() {
        return ruta;
    }

    public void setRuta(String ruta) {
        this.ruta = ruta;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public String getEntidad() {
        return entidad;
    }

    public void setEntidad(String entidad) {
        this.entidad = entidad;
    }

    public String getEntidadId() {
        return entidadId;
    }

    public void setEntidadId(String entidadId) {
        this.entidadId = entidadId;
    }

    public String getEntidadEtiqueta() {
        return entidadEtiqueta;
    }

    public void setEntidadEtiqueta(String entidadEtiqueta) {
        this.entidadEtiqueta = entidadEtiqueta;
    }

    public String getResultado() {
        return resultado;
    }

    public void setResultado(String resultado) {
        this.resultado = resultado;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getResumen() {
        return resumen;
    }

    public void setResumen(String resumen) {
        this.resumen = resumen;
    }

    public String getDetalleJson() {
        return detalleJson;
    }

    public void setDetalleJson(String detalleJson) {
        this.detalleJson = detalleJson;
    }
}
