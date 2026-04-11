package com.medident.medident.dto;

public class UsuarioSesionActivaRow {

    private final String nombreCompleto;
    private final String username;
    private final String rol;
    private final int sesionesAbiertas;

    public UsuarioSesionActivaRow(String nombreCompleto, String username, String rol, int sesionesAbiertas) {
        this.nombreCompleto = nombreCompleto;
        this.username = username;
        this.rol = rol;
        this.sesionesAbiertas = sesionesAbiertas;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getUsername() {
        return username;
    }

    public String getRol() {
        return rol;
    }

    public int getSesionesAbiertas() {
        return sesionesAbiertas;
    }
}
