package com.medident.medident.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "gm_movimiento_cuenta")
public class GmMovimientoCuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimientoCuenta tipo;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(length = 500)
    private String descripcion;

    // ✅ Snapshot de habitación (sin relación JPA)
    @Column(nullable = false)
    private Long habitacionId;

    @Column(length = 120)
    private String habitacionNombre;

    // ✅ Snapshot de paciente/diagnóstico (porque al finalizar se limpia)
    @Column(length = 160)
    private String pacienteNombre;

    private Integer pacienteEdad;

    @Column(length = 220)
    private String diagnostico;

    public GmMovimientoCuenta() {
    }

    public GmMovimientoCuenta(LocalDateTime fecha,
                              TipoMovimientoCuenta tipo,
                              BigDecimal monto,
                              String descripcion,
                              Long habitacionId,
                              String habitacionNombre,
                              String pacienteNombre,
                              Integer pacienteEdad,
                              String diagnostico) {
        this.fecha = fecha;
        this.tipo = tipo;
        this.monto = monto;
        this.descripcion = descripcion;
        this.habitacionId = habitacionId;
        this.habitacionNombre = habitacionNombre;
        this.pacienteNombre = pacienteNombre;
        this.pacienteEdad = pacienteEdad;
        this.diagnostico = diagnostico;
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public TipoMovimientoCuenta getTipo() { return tipo; }
    public BigDecimal getMonto() { return monto; }
    public String getDescripcion() { return descripcion; }

    public Long getHabitacionId() { return habitacionId; }
    public String getHabitacionNombre() { return habitacionNombre; }

    public String getPacienteNombre() { return pacienteNombre; }
    public Integer getPacienteEdad() { return pacienteEdad; }
    public String getDiagnostico() { return diagnostico; }

    public void setId(Long id) { this.id = id; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public void setTipo(TipoMovimientoCuenta tipo) { this.tipo = tipo; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public void setHabitacionId(Long habitacionId) { this.habitacionId = habitacionId; }
    public void setHabitacionNombre(String habitacionNombre) { this.habitacionNombre = habitacionNombre; }

    public void setPacienteNombre(String pacienteNombre) { this.pacienteNombre = pacienteNombre; }
    public void setPacienteEdad(Integer pacienteEdad) { this.pacienteEdad = pacienteEdad; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
}
