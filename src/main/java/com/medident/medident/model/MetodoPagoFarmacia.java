package com.medident.medident.model;

public enum MetodoPagoFarmacia {

    EFECTIVO,
    TARJETA,
    TRANSFERENCIA;

    @Override
    public String toString() {
        return switch (this) {
            case EFECTIVO -> "Efectivo";
            case TARJETA -> "Tarjeta";
            case TRANSFERENCIA -> "Transferencia";
        };
    }
}
