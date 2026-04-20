package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "nota_operatoria_cuenta")
public class NotaOperatoriaCuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Clinica clinica;

    @Column(nullable = false)
    private Long habitacionId;

    @Column(nullable = false, length = 120)
    private String cuentaActivaUuid;

    private Long cirugiaPrincipalId;

    @Column(nullable = false)
    private Boolean finalizada = false;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime finalizadaAt;

    @Column(columnDefinition = "TEXT")
    private String dxPreOp;

    @Column(columnDefinition = "TEXT")
    private String dxPostOp;

    @Column(columnDefinition = "TEXT")
    private String posicionPaciente;

    @Column(columnDefinition = "TEXT")
    private String incisionCirugia;

    @Column(columnDefinition = "TEXT")
    private String equipoCirujano;

    @Column(columnDefinition = "TEXT")
    private String equipoAyudante;

    @Column(columnDefinition = "TEXT")
    private String equipoAnestesiologo;

    @Column(columnDefinition = "TEXT")
    private String equipoInstrumentista;

    @Column(columnDefinition = "TEXT")
    private String equipoCirculante;

    @Column(columnDefinition = "TEXT")
    private String notaEvolucion;

    @Column(columnDefinition = "TEXT")
    private String notaHallazgos;

    @Column(columnDefinition = "TEXT")
    private String notaProcedimiento;

    @Column(columnDefinition = "TEXT")
    private String notaComplicaciones;

    @Column(columnDefinition = "TEXT")
    private String notaCierre;

    public Long getId() { return id; }

    public Clinica getClinica() { return clinica; }
    public void setClinica(Clinica clinica) { this.clinica = clinica; }

    public Long getHabitacionId() { return habitacionId; }
    public void setHabitacionId(Long habitacionId) { this.habitacionId = habitacionId; }

    public String getCuentaActivaUuid() { return cuentaActivaUuid; }
    public void setCuentaActivaUuid(String cuentaActivaUuid) { this.cuentaActivaUuid = cuentaActivaUuid; }

    public Long getCirugiaPrincipalId() { return cirugiaPrincipalId; }
    public void setCirugiaPrincipalId(Long cirugiaPrincipalId) { this.cirugiaPrincipalId = cirugiaPrincipalId; }

    public Boolean getFinalizada() { return finalizada; }
    public boolean isFinalizada() { return Boolean.TRUE.equals(finalizada); }
    public void setFinalizada(Boolean finalizada) { this.finalizada = Boolean.TRUE.equals(finalizada); }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public LocalDateTime getFinalizadaAt() { return finalizadaAt; }
    public void setFinalizadaAt(LocalDateTime finalizadaAt) { this.finalizadaAt = finalizadaAt; }

    public String getDxPreOp() { return dxPreOp; }
    public void setDxPreOp(String dxPreOp) { this.dxPreOp = dxPreOp; }

    public String getDxPostOp() { return dxPostOp; }
    public void setDxPostOp(String dxPostOp) { this.dxPostOp = dxPostOp; }

    public String getPosicionPaciente() { return posicionPaciente; }
    public void setPosicionPaciente(String posicionPaciente) { this.posicionPaciente = posicionPaciente; }

    public String getIncisionCirugia() { return incisionCirugia; }
    public void setIncisionCirugia(String incisionCirugia) { this.incisionCirugia = incisionCirugia; }

    public String getEquipoCirujano() { return equipoCirujano; }
    public void setEquipoCirujano(String equipoCirujano) { this.equipoCirujano = equipoCirujano; }

    public String getEquipoAyudante() { return equipoAyudante; }
    public void setEquipoAyudante(String equipoAyudante) { this.equipoAyudante = equipoAyudante; }

    public String getEquipoAnestesiologo() { return equipoAnestesiologo; }
    public void setEquipoAnestesiologo(String equipoAnestesiologo) { this.equipoAnestesiologo = equipoAnestesiologo; }

    public String getEquipoInstrumentista() { return equipoInstrumentista; }
    public void setEquipoInstrumentista(String equipoInstrumentista) { this.equipoInstrumentista = equipoInstrumentista; }

    public String getEquipoCirculante() { return equipoCirculante; }
    public void setEquipoCirculante(String equipoCirculante) { this.equipoCirculante = equipoCirculante; }

    public String getNotaEvolucion() { return notaEvolucion; }
    public void setNotaEvolucion(String notaEvolucion) { this.notaEvolucion = notaEvolucion; }

    public String getNotaHallazgos() { return notaHallazgos; }
    public void setNotaHallazgos(String notaHallazgos) { this.notaHallazgos = notaHallazgos; }

    public String getNotaProcedimiento() { return notaProcedimiento; }
    public void setNotaProcedimiento(String notaProcedimiento) { this.notaProcedimiento = notaProcedimiento; }

    public String getNotaComplicaciones() { return notaComplicaciones; }
    public void setNotaComplicaciones(String notaComplicaciones) { this.notaComplicaciones = notaComplicaciones; }

    public String getNotaCierre() { return notaCierre; }
    public void setNotaCierre(String notaCierre) { this.notaCierre = notaCierre; }
}
