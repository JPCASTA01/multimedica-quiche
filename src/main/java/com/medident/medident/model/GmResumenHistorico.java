package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "gm_resumen_historico")
public class GmResumenHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(nullable = false, unique = true, length = 80)
    private String resumenUuid;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(nullable = false)
    private LocalDateTime fechaFinalizacion;

    @Column(nullable = false)
    private Long habitacionId;

    @Column(length = 120)
    private String habitacionNombre;

    @Column
    private Long pacienteId;

    @Column(length = 180)
    private String pacienteNombre;

    private Integer pacienteEdad;

    @Column(length = 40)
    private String pacienteDpi;

    @Column(length = 40)
    private String pacienteTelefono;

    @Column(length = 180)
    private String pacienteCorreo;

    @Column(length = 300)
    private String diagnostico;

    @Column(columnDefinition = "TEXT")
    private String planTratamiento;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalFarmacia = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalInsumos = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalLaboratorios = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalHonorarios = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalGeneral = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String farmaciaDetalleJson;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String insumosDetalleJson;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String laboratoriosDetalleJson;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String honorariosDetalleJson;

    public GmResumenHistorico() {
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() { return version == null ? 0L : version; }

    public String getResumenUuid() {
        return resumenUuid;
    }

    public void setResumenUuid(String resumenUuid) {
        this.resumenUuid = trimToNull(resumenUuid);
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaFinalizacion() {
        return fechaFinalizacion;
    }

    public void setFechaFinalizacion(LocalDateTime fechaFinalizacion) {
        this.fechaFinalizacion = fechaFinalizacion;
    }

    public Long getHabitacionId() {
        return habitacionId;
    }

    public void setHabitacionId(Long habitacionId) {
        this.habitacionId = habitacionId;
    }

    public String getHabitacionNombre() {
        return habitacionNombre;
    }

    public void setHabitacionNombre(String habitacionNombre) {
        this.habitacionNombre = trimToNull(habitacionNombre);
    }

    public Long getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(Long pacienteId) {
        this.pacienteId = pacienteId;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = trimToNull(pacienteNombre);
    }

    public Integer getPacienteEdad() {
        return pacienteEdad;
    }

    public void setPacienteEdad(Integer pacienteEdad) {
        this.pacienteEdad = pacienteEdad;
    }

    public String getPacienteDpi() {
        return pacienteDpi;
    }

    public void setPacienteDpi(String pacienteDpi) {
        this.pacienteDpi = trimToNull(pacienteDpi);
    }

    public String getPacienteTelefono() {
        return pacienteTelefono;
    }

    public void setPacienteTelefono(String pacienteTelefono) {
        this.pacienteTelefono = trimToNull(pacienteTelefono);
    }

    public String getPacienteCorreo() {
        return pacienteCorreo;
    }

    public void setPacienteCorreo(String pacienteCorreo) {
        this.pacienteCorreo = trimToNull(pacienteCorreo);
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public void setDiagnostico(String diagnostico) {
        this.diagnostico = trimToNull(diagnostico);
    }

    public String getPlanTratamiento() {
        return planTratamiento;
    }

    public void setPlanTratamiento(String planTratamiento) {
        this.planTratamiento = trimToNull(planTratamiento);
    }

    public BigDecimal getTotalFarmacia() {
        return nz(totalFarmacia);
    }

    public void setTotalFarmacia(BigDecimal totalFarmacia) {
        this.totalFarmacia = nz(totalFarmacia);
    }

    public BigDecimal getTotalInsumos() {
        return nz(totalInsumos);
    }

    public void setTotalInsumos(BigDecimal totalInsumos) {
        this.totalInsumos = nz(totalInsumos);
    }

    public BigDecimal getTotalLaboratorios() {
        return nz(totalLaboratorios);
    }

    public void setTotalLaboratorios(BigDecimal totalLaboratorios) {
        this.totalLaboratorios = nz(totalLaboratorios);
    }

    public BigDecimal getTotalHonorarios() {
        return nz(totalHonorarios);
    }

    public void setTotalHonorarios(BigDecimal totalHonorarios) {
        this.totalHonorarios = nz(totalHonorarios);
    }

    public BigDecimal getTotalGeneral() {
        return nz(totalGeneral);
    }

    public void setTotalGeneral(BigDecimal totalGeneral) {
        this.totalGeneral = nz(totalGeneral);
    }

    public String getFarmaciaDetalleJson() {
        return farmaciaDetalleJson;
    }

    public void setFarmaciaDetalleJson(String farmaciaDetalleJson) {
        this.farmaciaDetalleJson = safeJson(farmaciaDetalleJson);
    }

    public String getInsumosDetalleJson() {
        return insumosDetalleJson;
    }

    public void setInsumosDetalleJson(String insumosDetalleJson) {
        this.insumosDetalleJson = safeJson(insumosDetalleJson);
    }

    public String getLaboratoriosDetalleJson() {
        return laboratoriosDetalleJson;
    }

    public void setLaboratoriosDetalleJson(String laboratoriosDetalleJson) {
        this.laboratoriosDetalleJson = safeJson(laboratoriosDetalleJson);
    }

    public String getHonorariosDetalleJson() {
        return honorariosDetalleJson;
    }

    public void setHonorariosDetalleJson(String honorariosDetalleJson) {
        this.honorariosDetalleJson = safeJson(honorariosDetalleJson);
    }

    @PrePersist
    public void prePersist() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
        if (this.fechaFinalizacion == null) {
            this.fechaFinalizacion = this.fechaCreacion;
        }
        if (this.resumenUuid == null || this.resumenUuid.isBlank()) {
            throw new IllegalStateException("resumenUuid es obligatorio.");
        }

        this.totalFarmacia = nz(this.totalFarmacia);
        this.totalInsumos = nz(this.totalInsumos);
        this.totalLaboratorios = nz(this.totalLaboratorios);
        this.totalHonorarios = nz(this.totalHonorarios);
        this.totalGeneral = nz(this.totalGeneral);

        this.planTratamiento = trimToNull(this.planTratamiento);
        this.farmaciaDetalleJson = safeJson(this.farmaciaDetalleJson);
        this.insumosDetalleJson = safeJson(this.insumosDetalleJson);
        this.laboratoriosDetalleJson = safeJson(this.laboratoriosDetalleJson);
        this.honorariosDetalleJson = safeJson(this.honorariosDetalleJson);
    }

    @PreUpdate
    public void preUpdate() {
        this.totalFarmacia = nz(this.totalFarmacia);
        this.totalInsumos = nz(this.totalInsumos);
        this.totalLaboratorios = nz(this.totalLaboratorios);
        this.totalHonorarios = nz(this.totalHonorarios);
        this.totalGeneral = nz(this.totalGeneral);

        this.planTratamiento = trimToNull(this.planTratamiento);
        this.farmaciaDetalleJson = safeJson(this.farmaciaDetalleJson);
        this.insumosDetalleJson = safeJson(this.insumosDetalleJson);
        this.laboratoriosDetalleJson = safeJson(this.laboratoriosDetalleJson);
        this.honorariosDetalleJson = safeJson(this.honorariosDetalleJson);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim();
        return out.isEmpty() ? null : out;
    }

    private static String safeJson(String json) {
        String value = trimToNull(json);
        return value == null ? "[]" : value;
    }
}
