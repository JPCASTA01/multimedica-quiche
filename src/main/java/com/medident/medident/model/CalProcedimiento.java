package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cal_procedimiento")
public class CalProcedimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Clinica clinica;

    @ManyToOne
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @Column(nullable = true)
    private Long habitacionId;

    @Column(nullable = true)
    private Long notaOperatoriaCuentaId;

    @Column(nullable = false)
    private String quirofano;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cirujano_doctor_id")
    private Doctor cirujanoDoctor;

    private String cirujano;
    private String primerAyudante;
    private String segundoAyudante;
    private String anestesiologo;
    private String enfermeria;

    private String tituloCirugiaSnapshot;

    @Column(nullable = false)
    private Integer duracionMinutos = 90;

    @Column(nullable = false)
    private Boolean jornadaMedica = false;

    // =========================================================
    // SNAPSHOT HISTÓRICO DEL PACIENTE
    // =========================================================
    private String pacienteNombreSnapshot;
    private Integer pacienteEdadSnapshot;
    private String pacienteDpiSnapshot;

    // =========================================================
    // DIAGNÓSTICOS
    // =========================================================
    @Column(columnDefinition = "TEXT")
    private String dxPreOp;

    @Column(columnDefinition = "TEXT")
    private String dxPostOp;

    // =========================================================
    // CAMPOS PEQUEÑOS DE NOTA OPERATORIA
    // =========================================================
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

    // =========================================================
    // NOTAS OPERATORIAS (TEXT en PostgreSQL, NO @Lob)
    // =========================================================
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

    // ===================== GETTERS / SETTERS =====================

    public Long getId() {
        return id;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public Long getHabitacionId() {
        return habitacionId;
    }

    public void setHabitacionId(Long habitacionId) {
        this.habitacionId = habitacionId;
    }

    public Long getNotaOperatoriaCuentaId() {
        return notaOperatoriaCuentaId;
    }

    public void setNotaOperatoriaCuentaId(Long notaOperatoriaCuentaId) {
        this.notaOperatoriaCuentaId = notaOperatoriaCuentaId;
    }

    public String getQuirofano() {
        return quirofano;
    }

    public void setQuirofano(String quirofano) {
        this.quirofano = quirofano;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public String getCirujano() {
        return cirujano;
    }

    public void setCirujano(String cirujano) {
        this.cirujano = cirujano;
    }

    public Doctor getCirujanoDoctor() {
        return cirujanoDoctor;
    }

    public void setCirujanoDoctor(Doctor cirujanoDoctor) {
        this.cirujanoDoctor = cirujanoDoctor;
    }

    public String getPrimerAyudante() {
        return primerAyudante;
    }

    public void setPrimerAyudante(String primerAyudante) {
        this.primerAyudante = primerAyudante;
    }

    public String getSegundoAyudante() {
        return segundoAyudante;
    }

    public void setSegundoAyudante(String segundoAyudante) {
        this.segundoAyudante = segundoAyudante;
    }

    public String getAnestesiologo() {
        return anestesiologo;
    }

    public void setAnestesiologo(String anestesiologo) {
        this.anestesiologo = anestesiologo;
    }

    public String getEnfermeria() {
        return enfermeria;
    }

    public void setEnfermeria(String enfermeria) {
        this.enfermeria = enfermeria;
    }

    public String getTituloCirugiaSnapshot() {
        return tituloCirugiaSnapshot;
    }

    public void setTituloCirugiaSnapshot(String tituloCirugiaSnapshot) {
        this.tituloCirugiaSnapshot = tituloCirugiaSnapshot;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(Integer duracionMinutos) {
        this.duracionMinutos = (duracionMinutos != null && duracionMinutos > 0)
                ? duracionMinutos
                : 90;
    }

    public Boolean getJornadaMedica() {
        return jornadaMedica;
    }

    public boolean isJornadaMedica() {
        return Boolean.TRUE.equals(jornadaMedica);
    }

    public void setJornadaMedica(Boolean jornadaMedica) {
        this.jornadaMedica = Boolean.TRUE.equals(jornadaMedica);
    }

    public String getPacienteNombreSnapshot() {
        return pacienteNombreSnapshot;
    }

    public void setPacienteNombreSnapshot(String pacienteNombreSnapshot) {
        this.pacienteNombreSnapshot = pacienteNombreSnapshot;
    }

    public Integer getPacienteEdadSnapshot() {
        return pacienteEdadSnapshot;
    }

    public void setPacienteEdadSnapshot(Integer pacienteEdadSnapshot) {
        this.pacienteEdadSnapshot = pacienteEdadSnapshot;
    }

    public String getPacienteDpiSnapshot() {
        return pacienteDpiSnapshot;
    }

    public void setPacienteDpiSnapshot(String pacienteDpiSnapshot) {
        this.pacienteDpiSnapshot = pacienteDpiSnapshot;
    }

    public String getDxPreOp() {
        return dxPreOp;
    }

    public void setDxPreOp(String dxPreOp) {
        this.dxPreOp = dxPreOp;
    }

    public String getDxPostOp() {
        return dxPostOp;
    }

    public void setDxPostOp(String dxPostOp) {
        this.dxPostOp = dxPostOp;
    }

    public String getPosicionPaciente() {
        return posicionPaciente;
    }

    public void setPosicionPaciente(String posicionPaciente) {
        this.posicionPaciente = posicionPaciente;
    }

    public String getIncisionCirugia() {
        return incisionCirugia;
    }

    public void setIncisionCirugia(String incisionCirugia) {
        this.incisionCirugia = incisionCirugia;
    }

    public String getEquipoCirujano() {
        return equipoCirujano;
    }

    public void setEquipoCirujano(String equipoCirujano) {
        this.equipoCirujano = equipoCirujano;
    }

    public String getEquipoAyudante() {
        return equipoAyudante;
    }

    public void setEquipoAyudante(String equipoAyudante) {
        this.equipoAyudante = equipoAyudante;
    }

    public String getEquipoAnestesiologo() {
        return equipoAnestesiologo;
    }

    public void setEquipoAnestesiologo(String equipoAnestesiologo) {
        this.equipoAnestesiologo = equipoAnestesiologo;
    }

    public String getEquipoInstrumentista() {
        return equipoInstrumentista;
    }

    public void setEquipoInstrumentista(String equipoInstrumentista) {
        this.equipoInstrumentista = equipoInstrumentista;
    }

    public String getEquipoCirculante() {
        return equipoCirculante;
    }

    public void setEquipoCirculante(String equipoCirculante) {
        this.equipoCirculante = equipoCirculante;
    }

    public String getNotaEvolucion() {
        return notaEvolucion;
    }

    public void setNotaEvolucion(String notaEvolucion) {
        this.notaEvolucion = notaEvolucion;
    }

    public String getNotaHallazgos() {
        return notaHallazgos;
    }

    public void setNotaHallazgos(String notaHallazgos) {
        this.notaHallazgos = notaHallazgos;
    }

    public String getNotaProcedimiento() {
        return notaProcedimiento;
    }

    public void setNotaProcedimiento(String notaProcedimiento) {
        this.notaProcedimiento = notaProcedimiento;
    }

    public String getNotaComplicaciones() {
        return notaComplicaciones;
    }

    public void setNotaComplicaciones(String notaComplicaciones) {
        this.notaComplicaciones = notaComplicaciones;
    }

    public String getNotaCierre() {
        return notaCierre;
    }

    public void setNotaCierre(String notaCierre) {
        this.notaCierre = notaCierre;
    }
}
