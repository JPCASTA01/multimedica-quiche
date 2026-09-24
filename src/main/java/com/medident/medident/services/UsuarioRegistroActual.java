package com.medident.medident.services;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** Captures authorship on the server; never trusts a submitted username. */
final class UsuarioRegistroActual {
    private UsuarioRegistroActual() {}

    static String nombre() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                ? null : authentication.getName();
    }
}
