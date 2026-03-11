package com.medident.medident.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class EmHabitacion {

    public enum Estado {
        DISPONIBLE,
        OCUPADA,
        FINALIZADA,
        CREDITO_POR_CERRAR
    }

    private Long id;
    private String nombre;
    private Estado estado;

    /**
     * Compatibilidad: aquí puede venir el nombre completo (nombres + apellidos).
     * Lo seguimos conservando porque otras partes del sistema lo usan.
     */
    private String pacienteNombre;

    /**
     * ✅ NUEVO: guardar separado
     */
    private String pacienteNombres;
    private String pacienteApellidos;

    private Integer pacienteEdad;
    private String pacienteDpi;
    private String pacienteTelefono;
    private String pacienteCorreo;

    private String diagnostico;
    private String planTratamiento;

    private List<EmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
    private List<EmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();

    private BigDecimal totalGastosFarmacia = BigDecimal.ZERO;
    private BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;
    private BigDecimal totalCuenta = BigDecimal.ZERO;

    public void recalcularTotales() {
        BigDecimal farm = BigDecimal.ZERO;
        if (gastosFarmacia != null) {
            for (EmGastoFarmaciaItem it : gastosFarmacia) {
                if (it == null) continue;
                BigDecimal pu = (it.getPrecioUnitario() == null) ? BigDecimal.ZERO : it.getPrecioUnitario();
                int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
                if (qty <= 0) continue;
                farm = farm.add(pu.multiply(BigDecimal.valueOf(qty)));
            }
        }

        BigDecimal hon = BigDecimal.ZERO;
        if (honorariosMedicos != null) {
            for (EmHonorarioMedicoItem it : honorariosMedicos) {
                if (it == null) continue;
                BigDecimal m = (it.getMonto() == null) ? BigDecimal.ZERO : it.getMonto();
                if (m.compareTo(BigDecimal.ZERO) <= 0) continue;
                hon = hon.add(m);
            }
        }

        this.totalGastosFarmacia = farm;
        this.totalHonorariosMedicos = hon;
        this.totalCuenta = farm.add(hon);
    }

    public void limpiarCuentaCompleta() {
        this.estado = Estado.DISPONIBLE;

        this.pacienteNombre = null;
        this.pacienteNombres = null;
        this.pacienteApellidos = null;

        this.pacienteEdad = null;
        this.pacienteDpi = null;
        this.pacienteTelefono = null;
        this.pacienteCorreo = null;

        this.diagnostico = null;
        this.planTratamiento = null;

        if (this.gastosFarmacia != null) this.gastosFarmacia.clear();
        if (this.honorariosMedicos != null) this.honorariosMedicos.clear();

        this.totalGastosFarmacia = BigDecimal.ZERO;
        this.totalHonorariosMedicos = BigDecimal.ZERO;
        this.totalCuenta = BigDecimal.ZERO;
    }

    // =========================
    // Helpers de nombre
    // =========================
    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        return t.isBlank() ? null : t;
    }

    private static NameParts splitNombreApellido(String full) {
        String t = trimOrNull(full);
        if (t == null) return new NameParts(null, null);

        String[] parts = t.split(" ");
        if (parts.length <= 1) return new NameParts(t, null);

        String apellido = parts[parts.length - 1];
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            if (i > 0) nombres.append(" ");
            nombres.append(parts[i]);
        }

        return new NameParts(trimOrNull(nombres.toString()), trimOrNull(apellido));
    }

    private static String joinNombre(String nombres, String apellidos) {
        String n = trimOrNull(nombres);
        String a = trimOrNull(apellidos);
        if (n == null && a == null) return null;
        if (n == null) return a;
        if (a == null) return n;
        return (n + " " + a).trim();
    }

    private static class NameParts {
        final String nombres;
        final String apellidos;
        NameParts(String n, String a) { this.nombres = n; this.apellidos = a; }
    }

    private void syncFullNameFromParts() {
        String full = joinNombre(this.pacienteNombres, this.pacienteApellidos);
        this.pacienteNombre = full;
    }

    private void syncPartsFromFullNameIfEmpty() {
        // Solo inferimos si no hay parts guardadas todavía
        if (trimOrNull(this.pacienteNombres) != null || trimOrNull(this.pacienteApellidos) != null) return;

        NameParts p = splitNombreApellido(this.pacienteNombre);
        this.pacienteNombres = p.nombres;
        this.pacienteApellidos = p.apellidos;
    }

    // =========================
    // Getters/Setters
    // =========================
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    /**
     * Nombre completo (compatibilidad).
     * Si te guardan solo esto, al leer inferimos nombres/apellidos.
     */
    public String getPacienteNombre() { return pacienteNombre; }
    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = trimOrNull(pacienteNombre);
        syncPartsFromFullNameIfEmpty();
    }

    /** ✅ NUEVO */
    public String getPacienteNombres() {
        if (trimOrNull(this.pacienteNombres) == null) syncPartsFromFullNameIfEmpty();
        return pacienteNombres;
    }
    public void setPacienteNombres(String pacienteNombres) {
        this.pacienteNombres = trimOrNull(pacienteNombres);
        syncFullNameFromParts();
    }

    /** ✅ NUEVO */
    public String getPacienteApellidos() {
        if (trimOrNull(this.pacienteApellidos) == null) syncPartsFromFullNameIfEmpty();
        return pacienteApellidos;
    }
    public void setPacienteApellidos(String pacienteApellidos) {
        this.pacienteApellidos = trimOrNull(pacienteApellidos);
        syncFullNameFromParts();
    }

    public Integer getPacienteEdad() { return pacienteEdad; }
    public void setPacienteEdad(Integer pacienteEdad) { this.pacienteEdad = pacienteEdad; }

    public String getPacienteDpi() { return pacienteDpi; }
    public void setPacienteDpi(String pacienteDpi) { this.pacienteDpi = trimOrNull(pacienteDpi); }

    public String getPacienteTelefono() { return pacienteTelefono; }
    public void setPacienteTelefono(String pacienteTelefono) { this.pacienteTelefono = trimOrNull(pacienteTelefono); }

    public String getPacienteCorreo() { return pacienteCorreo; }
    public void setPacienteCorreo(String pacienteCorreo) { this.pacienteCorreo = trimOrNull(pacienteCorreo); }

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = trimOrNull(diagnostico); }

    public String getPlanTratamiento() { return planTratamiento; }
    public void setPlanTratamiento(String planTratamiento) { this.planTratamiento = trimOrNull(planTratamiento); }

    public List<EmGastoFarmaciaItem> getGastosFarmacia() { return gastosFarmacia; }
    public void setGastosFarmacia(List<EmGastoFarmaciaItem> gastosFarmacia) {
        this.gastosFarmacia = (gastosFarmacia == null) ? new ArrayList<>() : gastosFarmacia;
    }

    public List<EmHonorarioMedicoItem> getHonorariosMedicos() { return honorariosMedicos; }
    public void setHonorariosMedicos(List<EmHonorarioMedicoItem> honorariosMedicos) {
        this.honorariosMedicos = (honorariosMedicos == null) ? new ArrayList<>() : honorariosMedicos;
    }

    public BigDecimal getTotalGastosFarmacia() { return totalGastosFarmacia; }
    public void setTotalGastosFarmacia(BigDecimal totalGastosFarmacia) {
        this.totalGastosFarmacia = (totalGastosFarmacia == null) ? BigDecimal.ZERO : totalGastosFarmacia;
    }

    public BigDecimal getTotalHonorariosMedicos() { return totalHonorariosMedicos; }
    public void setTotalHonorariosMedicos(BigDecimal totalHonorariosMedicos) {
        this.totalHonorariosMedicos = (totalHonorariosMedicos == null) ? BigDecimal.ZERO : totalHonorariosMedicos;
    }

    public BigDecimal getTotalCuenta() { return totalCuenta; }
    public void setTotalCuenta(BigDecimal totalCuenta) {
        this.totalCuenta = (totalCuenta == null) ? BigDecimal.ZERO : totalCuenta;
    }
}