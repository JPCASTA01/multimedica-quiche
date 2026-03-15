package com.medident.medident.model;

import jakarta.persistence.*;

@Entity
@Table(name = "historias_clinicas")
public class HistoriaClinica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "paciente_id", nullable = false, unique = true)
    private Paciente paciente;

    // Pestaña 2 - Historia clínica

    @Column(columnDefinition = "text")
    private String motivoConsulta;

    @Column(columnDefinition = "text")
    private String enfermedadActual;

    // Antecedentes
    @Column(columnDefinition = "text")
    private String antecedentesMedicos;

    @Column(columnDefinition = "text")
    private String antecedentesQuirurgicos;

    @Column(columnDefinition = "text")
    private String antecedentesAlergicos;

    @Column(columnDefinition = "text")
    private String antecedentesTraumaticos;

    @Column(columnDefinition = "text")
    private String antecedentesGinecobstetricos;

    @Column(columnDefinition = "text")
    private String antecedentesViciosHabitos;

    // Revisión por sistemas
    @Column(columnDefinition = "text")
    private String revisionSistemas;

    // Examen físico: campos pequeños en línea
    private String examenPA;
    private String examenFc;
    private String examenFr;
    private String examenT;
    private String examenSo2;

    // Texto libre del examen físico
    @Column(columnDefinition = "text")
    private String examenFisicoDescripcion;

    // Impresión clínica
    @Column(columnDefinition = "text")
    private String impresionClinica;

    // Plan de acción (se edita en la pestaña 4)
    @Column(columnDefinition = "text")
    private String planAccion;

    public HistoriaClinica() {
    }

    public HistoriaClinica(Paciente paciente) {
        this.paciente = paciente;
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    public void setMotivoConsulta(String motivoConsulta) {
        this.motivoConsulta = motivoConsulta;
    }

    public String getEnfermedadActual() {
        return enfermedadActual;
    }

    public void setEnfermedadActual(String enfermedadActual) {
        this.enfermedadActual = enfermedadActual;
    }

    public String getAntecedentesMedicos() {
        return antecedentesMedicos;
    }

    public void setAntecedentesMedicos(String antecedentesMedicos) {
        this.antecedentesMedicos = antecedentesMedicos;
    }

    public String getAntecedentesQuirurgicos() {
        return antecedentesQuirurgicos;
    }

    public void setAntecedentesQuirurgicos(String antecedentesQuirurgicos) {
        this.antecedentesQuirurgicos = antecedentesQuirurgicos;
    }

    public String getAntecedentesAlergicos() {
        return antecedentesAlergicos;
    }

    public void setAntecedentesAlergicos(String antecedentesAlergicos) {
        this.antecedentesAlergicos = antecedentesAlergicos;
    }

    public String getAntecedentesTraumaticos() {
        return antecedentesTraumaticos;
    }

    public void setAntecedentesTraumaticos(String antecedentesTraumaticos) {
        this.antecedentesTraumaticos = antecedentesTraumaticos;
    }

    public String getAntecedentesGinecobstetricos() {
        return antecedentesGinecobstetricos;
    }

    public void setAntecedentesGinecobstetricos(String antecedentesGinecobstetricos) {
        this.antecedentesGinecobstetricos = antecedentesGinecobstetricos;
    }

    public String getAntecedentesViciosHabitos() {
        return antecedentesViciosHabitos;
    }

    public void setAntecedentesViciosHabitos(String antecedentesViciosHabitos) {
        this.antecedentesViciosHabitos = antecedentesViciosHabitos;
    }

    public String getRevisionSistemas() {
        return revisionSistemas;
    }

    public void setRevisionSistemas(String revisionSistemas) {
        this.revisionSistemas = revisionSistemas;
    }

    public String getExamenPA() {
        return examenPA;
    }

    public void setExamenPA(String examenPA) {
        this.examenPA = examenPA;
    }

    public String getExamenFc() {
        return examenFc;
    }

    public void setExamenFc(String examenFc) {
        this.examenFc = examenFc;
    }

    public String getExamenFr() {
        return examenFr;
    }

    public void setExamenFr(String examenFr) {
        this.examenFr = examenFr;
    }

    public String getExamenT() {
        return examenT;
    }

    public void setExamenT(String examenT) {
        this.examenT = examenT;
    }

    public String getExamenSo2() {
        return examenSo2;
    }

    public void setExamenSo2(String examenSo2) {
        this.examenSo2 = examenSo2;
    }

    public String getExamenFisicoDescripcion() {
        return examenFisicoDescripcion;
    }

    public void setExamenFisicoDescripcion(String examenFisicoDescripcion) {
        this.examenFisicoDescripcion = examenFisicoDescripcion;
    }

    public String getImpresionClinica() {
        return impresionClinica;
    }

    public void setImpresionClinica(String impresionClinica) {
        this.impresionClinica = impresionClinica;
    }

    public String getPlanAccion() {
        return planAccion;
    }

    public void setPlanAccion(String planAccion) {
        this.planAccion = planAccion;
    }
}