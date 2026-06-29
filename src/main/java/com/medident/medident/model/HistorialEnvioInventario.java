package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "historial_envio_inventario")
public class HistorialEnvioInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @Column(name = "medicamento_padre_id", nullable = false)
    private Long medicamentoPadreId;

    @Column(name = "medicamento_nombre", nullable = false, length = 180)
    private String medicamentoNombre;

    @Column(name = "medicamento_presentacion", length = 120)
    private String medicamentoPresentacion;

    @Column(nullable = false)
    private Integer cantidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private HistorialEnvioInventarioDestino destino;

    @Column(name = "persona_recibe", nullable = false, length = 180)
    private String personaRecibe;

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    @Column(name = "username_envio", nullable = false, length = 80)
    private String usernameEnvio;

    @PrePersist
    @PreUpdate
    private void normalize() {
        medicamentoNombre = clean(medicamentoNombre);
        medicamentoPresentacion = clean(medicamentoPresentacion);
        personaRecibe = clean(personaRecibe);
        usernameEnvio = clean(usernameEnvio);
        if (fechaEnvio == null) {
            fechaEnvio = LocalDateTime.now();
        }
        if (cantidad == null) {
            cantidad = 0;
        }
    }

    public Long getId() {
        return id;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }

    public Long getMedicamentoPadreId() {
        return medicamentoPadreId;
    }

    public void setMedicamentoPadreId(Long medicamentoPadreId) {
        this.medicamentoPadreId = medicamentoPadreId;
    }

    public String getMedicamentoNombre() {
        return medicamentoNombre;
    }

    public void setMedicamentoNombre(String medicamentoNombre) {
        this.medicamentoNombre = medicamentoNombre;
    }

    public String getMedicamentoPresentacion() {
        return medicamentoPresentacion;
    }

    public void setMedicamentoPresentacion(String medicamentoPresentacion) {
        this.medicamentoPresentacion = medicamentoPresentacion;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public HistorialEnvioInventarioDestino getDestino() {
        return destino;
    }

    public void setDestino(HistorialEnvioInventarioDestino destino) {
        this.destino = destino;
    }

    public String getPersonaRecibe() {
        return personaRecibe;
    }

    public void setPersonaRecibe(String personaRecibe) {
        this.personaRecibe = personaRecibe;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public String getUsernameEnvio() {
        return usernameEnvio;
    }

    public void setUsernameEnvio(String usernameEnvio) {
        this.usernameEnvio = usernameEnvio;
    }

    private String clean(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
