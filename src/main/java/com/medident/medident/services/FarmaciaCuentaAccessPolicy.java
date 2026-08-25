package com.medident.medident.services;

import com.medident.medident.model.Usuario;

import java.util.Locale;

public final class FarmaciaCuentaAccessPolicy {

    public static final String ORIGEN_FARMACIA_GENERAL = "INTERNA";
    public static final String ORIGEN_SEGURO_POR_DEFECTO = "ENFERMERIA";

    private FarmaciaCuentaAccessPolicy() {
    }

    public static boolean puedeUsarFarmaciaGeneral(Usuario usuario) {
        if (usuario == null || usuario.getRol() == null) {
            return false;
        }
        String rol = usuario.getRol().trim().toUpperCase(Locale.ROOT);
        if (rol.startsWith("ROLE_")) {
            rol = rol.substring("ROLE_".length());
        }
        return "ADMIN".equals(rol) || "SECRETARIA".equals(rol);
    }

    public static String normalizarOrigenCuenta(String origen) {
        if (origen == null || origen.isBlank()) {
            return ORIGEN_SEGURO_POR_DEFECTO;
        }

        String normalizado = origen.trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');

        return switch (normalizado) {
            case "INTERNA", "FARMACIA_INTERNA" -> ORIGEN_FARMACIA_GENERAL;
            case "ENFERMERIA", "INVENTARIO_ENFERMERIA" -> "ENFERMERIA";
            case "EXTERNA", "FARMACIA_EXTERNA", "PUBLICO" -> "EXTERNA";
            case "SALA_OPERACIONES", "SALA_DE_OPERACIONES", "QUIROFANO" -> "SALA_OPERACIONES";
            case "USO_PACIENTE_INTERNO" -> "USO_PACIENTE_INTERNO";
            case "CARRITO_ROJO" -> "CARRITO_ROJO";
            default -> throw new IllegalArgumentException("Inventario origen no válido.");
        };
    }

    public static String validarYNormalizarOrigenCuenta(Usuario usuario, String origen) {
        String normalizado = normalizarOrigenCuenta(origen);
        if (ORIGEN_FARMACIA_GENERAL.equals(normalizado) && !puedeUsarFarmaciaGeneral(usuario)) {
            throw new IllegalArgumentException(
                    "Solo usuarios con rol ADMIN o SECRETARIA pueden agregar items desde Farmacia General.");
        }
        return normalizado;
    }
}
