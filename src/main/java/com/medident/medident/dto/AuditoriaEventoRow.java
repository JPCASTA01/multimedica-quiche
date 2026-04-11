package com.medident.medident.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuditoriaEventoRow {

    private Long id;
    private LocalDateTime fechaHora;
    private String usuarioNombre;
    private String rol;
    private String modulo;
    private String submodulo;
    private String moduloSubmodulo;
    private String accion;
    private String entidad;
    private String entidadId;
    private String entidadEtiqueta;
    private String resultado;
    private String ip;
    private String resumen;
    private String ruta;
    private List<AuditoriaCambioItem> cambios = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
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

    public String getModuloSubmodulo() {
        return moduloSubmodulo;
    }

    public void setModuloSubmodulo(String moduloSubmodulo) {
        this.moduloSubmodulo = moduloSubmodulo;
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

    public String getRuta() {
        return ruta;
    }

    public void setRuta(String ruta) {
        this.ruta = ruta;
    }

    public List<AuditoriaCambioItem> getCambios() {
        return cambios;
    }

    public void setCambios(List<AuditoriaCambioItem> cambios) {
        this.cambios = cambios == null ? new ArrayList<>() : cambios;
    }
}
