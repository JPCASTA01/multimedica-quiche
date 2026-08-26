package com.medident.medident.services;

import com.medident.medident.model.CajaFarmacia;
import com.medident.medident.model.CuentaBancariaFarmacia;
import com.medident.medident.model.CmGastoFarmaciaItem;
import com.medident.medident.model.CmHabitacion;
import com.medident.medident.model.CmHonorarioMedicoItem;
import com.medident.medident.model.EmGastoFarmaciaItem;
import com.medident.medident.model.EmHabitacion;
import com.medident.medident.model.EmHonorarioMedicoItem;
import com.medident.medident.model.GmGastoFarmaciaItem;
import com.medident.medident.model.GmHabitacion;
import com.medident.medident.model.GmHonorarioMedicoItem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class AuditoriaHelper {

    private AuditoriaHelper() {
    }

    public static Map<String, String> gmBaseLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("numeroHabitacion", "Número de habitación");
        labels.put("aliasHabitacion", "Alias de habitación");
        labels.put("nombre", "Nombre de habitación");
        labels.put("mostrarBotonEliminarEnLista", "Permitir eliminar en lista");
        return labels;
    }

    public static Map<String, String> gmPacienteLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("pacienteNombre", "Paciente");
        labels.put("pacienteEdad", "Edad años");
        labels.put("pacienteEdadMeses", "Edad meses");
        labels.put("pacienteDpi", "DPI");
        labels.put("pacienteTelefono", "Teléfono");
        labels.put("pacienteCorreo", "Correo");
        labels.put("tituloProcedimiento", "Título / procedimiento");
        labels.put("planTratamiento", "Plan de tratamiento");
        labels.put("fechaHoraIngreso", "Fecha ingreso");
        labels.put("fechaHoraEgreso", "Fecha egreso");
        return labels;
    }

    public static Map<String, Object> snapshotGmBase(GmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) {
            return snapshot;
        }
        snapshot.put("numeroHabitacion", h.getNumeroHabitacion());
        snapshot.put("aliasHabitacion", h.getAliasHabitacion());
        snapshot.put("nombre", h.getNombre());
        snapshot.put("mostrarBotonEliminarEnLista", h.isMostrarBotonEliminarEnLista());
        return snapshot;
    }

    public static Map<String, Object> snapshotGmPaciente(GmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) {
            return snapshot;
        }
        snapshot.put("pacienteNombre", h.getPacienteNombre());
        snapshot.put("pacienteEdad", h.getPacienteEdad());
        snapshot.put("pacienteEdadMeses", h.getPacienteEdadMeses());
        snapshot.put("pacienteDpi", h.getPacienteDpi());
        snapshot.put("pacienteTelefono", h.getPacienteTelefono());
        snapshot.put("pacienteCorreo", h.getPacienteCorreo());
        snapshot.put("tituloProcedimiento", h.getTituloProcedimiento());
        snapshot.put("planTratamiento", h.getPlanTratamiento());
        snapshot.put("fechaHoraIngreso", formatDateTime(h.getFechaHoraIngreso()));
        snapshot.put("fechaHoraEgreso", formatDateTime(h.getFechaHoraEgreso()));
        return snapshot;
    }

    public static Map<String, String> emBaseLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("numeroHabitacion", "Número de emergencia");
        labels.put("aliasHabitacion", "Alias de emergencia");
        labels.put("nombre", "Nombre de espacio");
        labels.put("mostrarBotonEliminarEnLista", "Permitir eliminar en lista");
        return labels;
    }

    public static Map<String, String> emPacienteLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("pacienteNombre", "Paciente");
        labels.put("pacienteEdad", "Edad años");
        labels.put("pacienteEdadMeses", "Edad meses");
        labels.put("pacienteDpi", "DPI");
        labels.put("pacienteTelefono", "Teléfono");
        labels.put("pacienteCorreo", "Correo");
        labels.put("diagnostico", "Diagnóstico");
        labels.put("planTratamiento", "Plan de tratamiento");
        labels.put("fechaHoraIngreso", "Fecha ingreso");
        labels.put("fechaHoraEgreso", "Fecha egreso");
        return labels;
    }

    public static Map<String, Object> snapshotEmBase(EmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) {
            return snapshot;
        }
        snapshot.put("numeroHabitacion", h.getNumeroHabitacion());
        snapshot.put("aliasHabitacion", h.getAliasHabitacion());
        snapshot.put("nombre", h.getNombre());
        snapshot.put("mostrarBotonEliminarEnLista", h.isMostrarBotonEliminarEnLista());
        return snapshot;
    }

    public static Map<String, Object> snapshotEmPaciente(EmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) {
            return snapshot;
        }
        snapshot.put("pacienteNombre", h.getPacienteNombre());
        snapshot.put("pacienteEdad", h.getPacienteEdad());
        snapshot.put("pacienteEdadMeses", h.getPacienteEdadMeses());
        snapshot.put("pacienteDpi", h.getPacienteDpi());
        snapshot.put("pacienteTelefono", h.getPacienteTelefono());
        snapshot.put("pacienteCorreo", h.getPacienteCorreo());
        snapshot.put("diagnostico", h.getDiagnostico());
        snapshot.put("planTratamiento", h.getPlanTratamiento());
        snapshot.put("fechaHoraIngreso", formatDateTime(h.getFechaHoraIngreso()));
        snapshot.put("fechaHoraEgreso", formatDateTime(h.getFechaHoraEgreso()));
        return snapshot;
    }

    public static Map<String, Object> snapshotCmBase(CmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) return snapshot;
        snapshot.put("numeroHabitacion", h.getNumeroHabitacion());
        snapshot.put("aliasHabitacion", h.getAliasHabitacion());
        snapshot.put("nombre", h.getNombre());
        snapshot.put("mostrarBotonEliminarEnLista", h.isMostrarBotonEliminarEnLista());
        return snapshot;
    }

    public static Map<String, Object> snapshotCmPaciente(CmHabitacion h) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (h == null) return snapshot;
        snapshot.put("pacienteNombre", h.getPacienteNombre());
        snapshot.put("pacienteEdad", h.getPacienteEdad());
        snapshot.put("pacienteEdadMeses", h.getPacienteEdadMeses());
        snapshot.put("pacienteDpi", h.getPacienteDpi());
        snapshot.put("pacienteTelefono", h.getPacienteTelefono());
        snapshot.put("pacienteCorreo", h.getPacienteCorreo());
        snapshot.put("diagnostico", h.getDiagnostico());
        snapshot.put("planTratamiento", h.getPlanTratamiento());
        snapshot.put("fechaHoraIngreso", formatDateTime(h.getFechaHoraIngreso()));
        snapshot.put("fechaHoraEgreso", formatDateTime(h.getFechaHoraEgreso()));
        return snapshot;
    }

    public static Map<String, Object> snapshotCaja(CajaFarmacia caja) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (caja == null) {
            return snapshot;
        }
        snapshot.put("fecha", caja.getFecha());
        snapshot.put("efectivoInicial", caja.getEfectivoInicial());
        snapshot.put("totalEfectivo", caja.getTotalEfectivo());
        snapshot.put("totalTarjeta", caja.getTotalTarjeta());
        snapshot.put("totalTransferencia", caja.getTotalTransferencia());
        snapshot.put("efectivoContado", caja.getEfectivoContado());
        snapshot.put("tarjetaContado", caja.getTarjetaContado());
        snapshot.put("transferenciaContado", caja.getTransferenciaContado());
        snapshot.put("desfaseEfectivo", caja.getDesfaseEfectivo());
        snapshot.put("desfaseTarjeta", caja.getDesfaseTarjeta());
        snapshot.put("desfaseTransferencia", caja.getDesfaseTransferencia());
        snapshot.put("abierta", caja.isAbierta());
        return snapshot;
    }

    public static Map<String, String> cajaLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("efectivoInicial", "Efectivo inicial");
        labels.put("totalEfectivo", "Total efectivo");
        labels.put("totalTarjeta", "Total tarjeta");
        labels.put("totalTransferencia", "Total transferencia");
        labels.put("efectivoContado", "Efectivo contado");
        labels.put("tarjetaContado", "Tarjeta contada");
        labels.put("transferenciaContado", "Transferencia contada");
        labels.put("desfaseEfectivo", "Desfase efectivo");
        labels.put("desfaseTarjeta", "Desfase tarjeta");
        labels.put("desfaseTransferencia", "Desfase transferencia");
        labels.put("abierta", "Caja abierta");
        return labels;
    }

    public static Map<String, Object> snapshotCuentaBancaria(CuentaBancariaFarmacia cuenta) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (cuenta == null) {
            return snapshot;
        }
        snapshot.put("banco", cuenta.getBanco());
        snapshot.put("tipo", cuenta.getTipo());
        snapshot.put("nombre", cuenta.getNombre());
        snapshot.put("numeroCuenta", cuenta.getNumeroCuenta());
        snapshot.put("activo", cuenta.isActivo());
        return snapshot;
    }

    public static Map<String, String> cuentaBancariaLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("banco", "Banco");
        labels.put("tipo", "Tipo de cuenta");
        labels.put("nombre", "Nombre");
        labels.put("numeroCuenta", "Número de cuenta");
        labels.put("activo", "Estado activo");
        return labels;
    }

    public static String labelGmHabitacion(GmHabitacion h) {
        if (h == null) {
            return "Habitación";
        }
        return "Habitación " + safe(h.getNombre()) + " (#" + h.getId() + ")";
    }

    public static String labelEmHabitacion(EmHabitacion h) {
        if (h == null) {
            return "Emergencia";
        }
        return "Emergencia " + safe(h.getNombre()) + " (#" + h.getId() + ")";
    }

    public static String labelCmHabitacion(CmHabitacion h) {
        if (h == null) return "Cirugía Menor";
        return "Cirugía Menor " + safe(h.getNombre()) + " (#" + h.getId() + ")";
    }

    public static String labelCaja(CajaFarmacia caja) {
        if (caja == null) {
            return "Caja farmacia";
        }
        return "Caja farmacia " + (caja.getFecha() == null ? "-" : caja.getFecha().toString());
    }

    public static String labelCuenta(CuentaBancariaFarmacia cuenta) {
        if (cuenta == null) {
            return "Cuenta bancaria";
        }
        return safe(cuenta.getBanco()) + " | " + safe(cuenta.getNombre());
    }

    public static String describeGmCargo(GmHabitacion.CargoExtra cargo) {
        if (cargo == null) {
            return "-";
        }
        return cargo.getNombre() + " | " + safe(cargo.getDescripcion()) + " | x" + nzInt(cargo.getCantidad()) + " | Q. " + money(cargo.getPrecioUnitario());
    }

    public static String describeEmCargo(EmHabitacion.CargoExtra cargo) {
        if (cargo == null) {
            return "-";
        }
        return cargo.getNombre() + " | " + safe(cargo.getDescripcion()) + " | x" + nzInt(cargo.getCantidad()) + " | Q. " + money(cargo.getPrecioUnitario());
    }

    public static String describeCmCargo(CmHabitacion.CargoExtra cargo) {
        if (cargo == null) return "-";
        return cargo.getNombre() + " | " + safe(cargo.getDescripcion()) + " | x" + nzInt(cargo.getCantidad()) + " | Q. " + money(cargo.getPrecioUnitario());
    }

    public static String describeGmFarmacia(GmGastoFarmaciaItem item) {
        if (item == null) {
            return "-";
        }
        return safe(item.getNombre()) + " | " + safe(item.getPresentacion()) + " | x" + nzInt(item.getCantidad()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getPrecioUnitario());
    }

    public static String describeEmFarmacia(EmGastoFarmaciaItem item) {
        if (item == null) {
            return "-";
        }
        return safe(item.getNombre()) + " | " + safe(item.getPresentacion()) + " | x" + nzInt(item.getCantidad()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getPrecioUnitario());
    }

    public static String describeCmFarmacia(CmGastoFarmaciaItem item) {
        if (item == null) return "-";
        return safe(item.getNombre()) + " | " + safe(item.getPresentacion()) + " | x" + nzInt(item.getCantidad()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getPrecioUnitario());
    }

    public static String describeGmHonorario(GmHonorarioMedicoItem item) {
        if (item == null) {
            return "-";
        }
        return safe(item.getDoctorNombre()) + " | " + safe(item.getCargo()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getMonto());
    }

    public static String describeEmHonorario(EmHonorarioMedicoItem item) {
        if (item == null) {
            return "-";
        }
        return safe(item.getDoctorNombre()) + " | " + safe(item.getCargo()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getMonto());
    }

    public static String describeCmHonorario(CmHonorarioMedicoItem item) {
        if (item == null) return "-";
        return safe(item.getDoctorNombre()) + " | " + safe(item.getCargo()) + " | " + safe(item.getOrigen()) + " | Q. " + money(item.getMonto());
    }

    public static String money(BigDecimal value) {
        return String.format(Locale.US, "%.2f", value == null ? BigDecimal.ZERO : value);
    }

    public static String formatDateTime(LocalDateTime value) {
        return value == null ? null : value.toString();
    }

    private static int nzInt(Integer value) {
        return value == null ? 0 : value;
    }

    private static String safe(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
