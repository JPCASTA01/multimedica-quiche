package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cita")
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Clinica clinica;

    @ManyToOne(optional = false)
    private Paciente paciente;

    @ManyToOne(optional = false)
    private Usuario doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_agenda_id")
    private Doctor doctorAgenda;

    @Column(name = "doctor_asignado", length = 160)
    private String doctorAsignado;

    @Column(name = "doctor_suplente", length = 160)
    private String doctorSuplente;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false, length = 500)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCita estado;

    @Enumerated(EnumType.STRING)
    private TipoConsulta tipoConsulta;

    @Column(nullable = false)
    private Integer duracionMinutos = 60;

    @Column(nullable = false)
    private Boolean jornadaMedica = false;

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

    public Usuario getDoctor() {
        return doctor;
    }

    public void setDoctor(Usuario doctor) {
        this.doctor = doctor;
    }

    public Doctor getDoctorAgenda() {
        return doctorAgenda;
    }

    public void setDoctorAgenda(Doctor doctorAgenda) {
        this.doctorAgenda = doctorAgenda;
    }

    public String getDoctorAsignado() {
        return doctorAsignado;
    }

    public void setDoctorAsignado(String doctorAsignado) {
        this.doctorAsignado = normalizeNullable(doctorAsignado);
    }

    public String getDoctorSuplente() {
        return doctorSuplente;
    }

    public void setDoctorSuplente(String doctorSuplente) {
        this.doctorSuplente = normalizeNullable(doctorSuplente);
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(EstadoCita estado) {
        this.estado = estado;
    }

    public TipoConsulta getTipoConsulta() {
        return tipoConsulta;
    }

    public void setTipoConsulta(TipoConsulta tipoConsulta) {
        this.tipoConsulta = tipoConsulta;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(Integer duracionMinutos) {
        this.duracionMinutos = (duracionMinutos != null && duracionMinutos > 0)
                ? duracionMinutos
                : 60;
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

    private String normalizeNullable(String value) {
        if (value == null) return null;
        String clean = value.trim();
        return clean.isBlank() ? null : clean;
    }
}
