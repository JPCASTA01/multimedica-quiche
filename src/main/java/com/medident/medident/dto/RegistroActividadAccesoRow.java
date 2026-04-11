package com.medident.medident.dto;

import java.time.LocalDateTime;

public class RegistroActividadAccesoRow {

    private final LocalDateTime fechaHora;
    private final String usuarioNombre;
    private final String rol;
    private final String moduloSubmodulo;
    private final String tipoEvento;
    private final String detalle;
    private final String estado;
    private final String ip;

    public RegistroActividadAccesoRow(LocalDateTime fechaHora,
                                      String usuarioNombre,
                                      String rol,
                                      String moduloSubmodulo,
                                      String tipoEvento,
                                      String detalle,
                                      String estado,
                                      String ip) {
        this.fechaHora = fechaHora;
        this.usuarioNombre = usuarioNombre;
        this.rol = rol;
        this.moduloSubmodulo = moduloSubmodulo;
        this.tipoEvento = tipoEvento;
        this.detalle = detalle;
        this.estado = estado;
        this.ip = ip;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public String getRol() {
        return rol;
    }

    public String getModuloSubmodulo() {
        return moduloSubmodulo;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getEstado() {
        return estado;
    }

    public String getIp() {
        return ip;
    }
}
