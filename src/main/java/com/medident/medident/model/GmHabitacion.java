package com.medident.medident.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class GmHabitacion {

    public enum Estado {
        DISPONIBLE,
        OCUPADA,
        FINALIZADA
    }

    private Long id;
    private String nombre;

    private Estado estado = Estado.DISPONIBLE;

    // =========================
    // PACIENTE
    // =========================
    private String pacienteNombre;
    private Integer pacienteEdad;
    private String pacienteDpi;
    private String pacienteCorreo;
    private String pacienteTelefono;

    // Diagnóstico (en UI)
    private String tituloProcedimiento;

    // ✅ NUEVO: Plan de Tratamiento
    private String planTratamiento;

    public String getPlanTratamiento() {
        return planTratamiento;
    }

    public void setPlanTratamiento(String planTratamiento) {
        this.planTratamiento = planTratamiento;
    }

    // ✅ NUEVO: Fecha y hora del procedimiento (para calendario)
    private LocalDateTime fechaHoraProcedimiento;

    // =========================
    // FARMACIA INTERNA
    // =========================
    private List<GmGastoFarmaciaItem> gastosFarmacia = new ArrayList<>();
    private BigDecimal totalGastosFarmacia = BigDecimal.ZERO;

    // =========================
    // HONORARIOS MEDICOS
    // =========================
    private List<GmHonorarioMedicoItem> honorariosMedicos = new ArrayList<>();
    private BigDecimal totalHonorariosMedicos = BigDecimal.ZERO;

    // =========================
    // HABITACION (costo / días)
    // =========================
    private BigDecimal costoHabitacion = BigDecimal.ZERO; // costo por día
    private Integer diasHabitacion = 0;

    private BigDecimal totalHabitacion = BigDecimal.ZERO;
    private BigDecimal totalIntervencion = BigDecimal.ZERO;

    public GmHabitacion() {}

    public GmHabitacion(Long id, String nombre) {
        this.id = id;
        this.nombre = nombre;
        recalcularTotales();
    }

    // =========================
    // LOGICA
    // =========================
    public void recalcularTotales() {

        // Total farmacia
        BigDecimal totalFarm = BigDecimal.ZERO;
        if (gastosFarmacia != null) {
            for (GmGastoFarmaciaItem it : gastosFarmacia) {
                if (it == null) continue;
                BigDecimal pu = (it.getPrecioUnitario() == null) ? BigDecimal.ZERO : it.getPrecioUnitario();
                int qty = (it.getCantidad() == null) ? 0 : it.getCantidad();
                totalFarm = totalFarm.add(pu.multiply(BigDecimal.valueOf(qty)));
            }
        }
        totalGastosFarmacia = totalFarm;

        // Total honorarios
        BigDecimal totalHon = BigDecimal.ZERO;
        if (honorariosMedicos != null) {
            for (GmHonorarioMedicoItem it : honorariosMedicos) {
                if (it == null) continue;
                BigDecimal m = (it.getMonto() == null) ? BigDecimal.ZERO : it.getMonto();
                totalHon = totalHon.add(m);
            }
        }
        totalHonorariosMedicos = totalHon;

        // Total habitación
        BigDecimal c = (costoHabitacion == null) ? BigDecimal.ZERO : costoHabitacion;
        int d = (diasHabitacion == null || diasHabitacion < 0) ? 0 : diasHabitacion;
        totalHabitacion = c.multiply(BigDecimal.valueOf(d));

        // Total general
        totalIntervencion = totalGastosFarmacia
                .add(totalHonorariosMedicos)
                .add(totalHabitacion);
    }

    // =========================
    // GETTERS / SETTERS
    // =========================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    public String getPacienteNombre() { return pacienteNombre; }
    public void setPacienteNombre(String pacienteNombre) { this.pacienteNombre = pacienteNombre; }

    public Integer getPacienteEdad() { return pacienteEdad; }
    public void setPacienteEdad(Integer pacienteEdad) { this.pacienteEdad = pacienteEdad; }

    public String getPacienteDpi() { return pacienteDpi; }
    public void setPacienteDpi(String pacienteDpi) { this.pacienteDpi = pacienteDpi; }

    public String getPacienteCorreo() { return pacienteCorreo; }
    public void setPacienteCorreo(String pacienteCorreo) { this.pacienteCorreo = pacienteCorreo; }

    public String getPacienteTelefono() { return pacienteTelefono; }
    public void setPacienteTelefono(String pacienteTelefono) { this.pacienteTelefono = pacienteTelefono; }

    public String getTituloProcedimiento() { return tituloProcedimiento; }
    public void setTituloProcedimiento(String tituloProcedimiento) { this.tituloProcedimiento = tituloProcedimiento; }

    public LocalDateTime getFechaHoraProcedimiento() { return fechaHoraProcedimiento; }
    public void setFechaHoraProcedimiento(LocalDateTime fechaHoraProcedimiento) {
        this.fechaHoraProcedimiento = fechaHoraProcedimiento;
    }

    public List<GmGastoFarmaciaItem> getGastosFarmacia() { return gastosFarmacia; }
    public void setGastosFarmacia(List<GmGastoFarmaciaItem> gastosFarmacia) { this.gastosFarmacia = gastosFarmacia; }

    public BigDecimal getTotalGastosFarmacia() { return totalGastosFarmacia; }
    public void setTotalGastosFarmacia(BigDecimal totalGastosFarmacia) { this.totalGastosFarmacia = totalGastosFarmacia; }

    public List<GmHonorarioMedicoItem> getHonorariosMedicos() { return honorariosMedicos; }
    public void setHonorariosMedicos(List<GmHonorarioMedicoItem> honorariosMedicos) {
        this.honorariosMedicos = honorariosMedicos;
    }

    public BigDecimal getTotalHonorariosMedicos() { return totalHonorariosMedicos; }
    public void setTotalHonorariosMedicos(BigDecimal totalHonorariosMedicos) {
        this.totalHonorariosMedicos = totalHonorariosMedicos;
    }

    public BigDecimal getCostoHabitacion() { return costoHabitacion; }
    public void setCostoHabitacion(BigDecimal costoHabitacion) { this.costoHabitacion = costoHabitacion; }

    public Integer getDiasHabitacion() { return diasHabitacion; }
    public void setDiasHabitacion(Integer diasHabitacion) { this.diasHabitacion = diasHabitacion; }

    public BigDecimal getTotalHabitacion() { return totalHabitacion; }
    public void setTotalHabitacion(BigDecimal totalHabitacion) { this.totalHabitacion = totalHabitacion; }

    public BigDecimal getTotalIntervencion() { return totalIntervencion; }
    public void setTotalIntervencion(BigDecimal totalIntervencion) {
        this.totalIntervencion = totalIntervencion;
    }

    public void limpiarParaNuevoPaciente() {
        this.pacienteNombre = null;
        this.pacienteEdad = null;
        this.pacienteDpi = null;
        this.pacienteTelefono = null;
        this.pacienteCorreo = null;
        this.tituloProcedimiento = null;
        this.planTratamiento = null;
        this.fechaHoraProcedimiento = null;

        // Si tienes relaciones, NO las toques aquí
        // farmacia, honorarios, etc. se limpian en su propio flujo
    }

    /**
     * Limpia toda la cuenta para reutilizar la habitación inmediatamente.
     *
     * Importante: NO devuelve stock; el stock ya fue consumido en el momento de agregar.
     * Este método solo deja la habitación "en blanco".
     */
    public void limpiarCuentaCompleta() {
        limpiarParaNuevoPaciente();

        if (this.gastosFarmacia != null) this.gastosFarmacia.clear();
        if (this.honorariosMedicos != null) this.honorariosMedicos.clear();

        this.costoHabitacion = BigDecimal.ZERO;
        this.diasHabitacion = 0;

        this.totalGastosFarmacia = BigDecimal.ZERO;
        this.totalHonorariosMedicos = BigDecimal.ZERO;
        this.totalHabitacion = BigDecimal.ZERO;
        this.totalIntervencion = BigDecimal.ZERO;

        this.estado = Estado.DISPONIBLE;
    }

    // =========================================================
    // COMPATIBILIDAD CON VISTAS ANTIGUAS (lista.html)
    // =========================================================
    public BigDecimal getTotalCuenta() {
        return totalIntervencion == null ? BigDecimal.ZERO : totalIntervencion;
    }

    public void setTotalCuenta(BigDecimal v) {
        this.totalIntervencion = (v == null) ? BigDecimal.ZERO : v;
    }
}
