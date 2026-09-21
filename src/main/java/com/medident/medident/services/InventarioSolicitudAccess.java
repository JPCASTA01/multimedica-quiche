package com.medident.medident.services;

import com.medident.medident.model.*;
import org.springframework.security.access.AccessDeniedException;

public final class InventarioSolicitudAccess {
    private InventarioSolicitudAccess() {}
    public static HistorialEnvioInventarioDestino destino(String scope) {
        return switch (scope) {
            case "enfermeria" -> HistorialEnvioInventarioDestino.ENFERMERIA;
            case "sala-operaciones" -> HistorialEnvioInventarioDestino.SALA_OPERACIONES;
            case "uso-paciente-interno" -> HistorialEnvioInventarioDestino.USO_PACIENTE_INTERNO;
            case "carrito-rojo" -> HistorialEnvioInventarioDestino.CARRITO_ROJO;
            case "general" -> null;
            default -> throw new AccessDeniedException("Inventario no permitido.");
        };
    }
    public static String nombre(String scope) {
        return switch (scope) {
            case "general" -> "Farmacia General";
            case "enfermeria" -> "Enfermería";
            case "sala-operaciones" -> "Sala de Operaciones";
            case "uso-paciente-interno" -> "Uso de Paciente Interno";
            case "carrito-rojo" -> "Carrito Rojo";
            default -> throw new AccessDeniedException("Inventario no permitido.");
        };
    }
    public static Long validar(Usuario u, HistorialEnvioInventarioDestino destino) {
        if (u == null || u.getClinica() == null || u.getClinica().getId() == null)
            throw new AccessDeniedException("Usuario sin clínica.");
        ModuloSistema modulo = destino == null ? ModuloSistema.INV_FARMACIA_INTERNA : switch (destino) {
            case ENFERMERIA -> ModuloSistema.INV_ENFERMERIA;
            case SALA_OPERACIONES -> ModuloSistema.INV_SALA_OPERACIONES;
            case USO_PACIENTE_INTERNO -> ModuloSistema.INV_USO_PACIENTE_INTERNO;
            case CARRITO_ROJO -> ModuloSistema.INV_CARRITO_ROJO;
        };
        if (!u.esAdmin() && !u.tieneModulo(modulo)) throw new AccessDeniedException("Sin acceso a este inventario.");
        return u.getClinica().getId();
    }
}

