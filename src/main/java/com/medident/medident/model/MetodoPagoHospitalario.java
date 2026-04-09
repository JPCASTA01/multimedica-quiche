package com.medident.medident.model;

public enum MetodoPagoHospitalario {

    EFECTIVO,
    TARJETA,
    TRANSFERENCIA,
    MIXTO;

    @Override
    public String toString() {
        return switch (this) {
            case EFECTIVO -> "Efectivo";
            case TARJETA -> "Tarjeta";
            case TRANSFERENCIA -> "Transferencia";
            case MIXTO -> "Mixto";
        };
    }
}
