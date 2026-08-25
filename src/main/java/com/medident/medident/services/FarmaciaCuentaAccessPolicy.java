package com.medident.medident.services;

import com.medident.medident.model.Usuario;

import java.util.Locale;

public final class FarmaciaCuentaAccessPolicy {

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
}
