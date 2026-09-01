package com.medident.medident.dto;

import java.math.BigDecimal;
import java.util.List;

public final class CorreccionCuentaCerradaDtos {
    private CorreccionCuentaCerradaDtos() {}

    public record Linea(String clave, String seccion, String nombre, String presentacion,
                        String origen, BigDecimal precioUnitario, int cantidad,
                        boolean soloEliminar, BigDecimal subtotal) {}

    public record Pago(String metodo, BigDecimal monto) {}

    public record Detalle(String tipo, String clave, long version, String titulo,
                          List<Linea> lineas, List<Pago> pagos, boolean pagoMixto,
                          BigDecimal total, String editadoPor) {}

    public record CambioLinea(String clave, Integer cantidad) {}

    public record Solicitud(Long version, List<CambioLinea> lineas, List<Pago> pagos,
                            String adminUsername, String adminPassword) {}

    public record Resultado(BigDecimal total, String editadoPor) {}
}
