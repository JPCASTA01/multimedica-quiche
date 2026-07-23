package com.medident.medident.model;

import java.util.Arrays;

public enum TipoInventarioFisicoHijo {
    USO_PACIENTE_INTERNO("uso-paciente-interno", "Uso de Paciente Interno"),
    CARRITO_ROJO("carrito-rojo", "Carrito Rojo");

    private final String slug;
    private final String label;

    TipoInventarioFisicoHijo(String slug, String label) {
        this.slug = slug;
        this.label = label;
    }

    public String getSlug() {
        return slug;
    }

    public String getLabel() {
        return label;
    }

    public static TipoInventarioFisicoHijo fromSlug(String slug) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.slug.equalsIgnoreCase(slug))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Inventario hijo no válido."));
    }
}
