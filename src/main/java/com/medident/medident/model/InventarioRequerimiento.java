package com.medident.medident.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inventario_requerimiento")
public class InventarioRequerimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private HistorialEnvioInventarioDestino destino;

    @Column(name = "persona_recibe", nullable = false, length = 180)
    private String personaRecibe;

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    @Column(name = "username_envio", nullable = false, length = 80)
    private String usernameEnvio;

    @Column(name = "cantidad_total", nullable = false)
    private Integer cantidadTotal;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 36)
    private String idempotencyKey;

    @OneToMany(mappedBy = "requerimiento", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<InventarioRequerimientoItem> items = new ArrayList<>();

    @PrePersist
    private void prePersist() {
        personaRecibe = clean(personaRecibe);
        usernameEnvio = clean(usernameEnvio);
        idempotencyKey = clean(idempotencyKey);
        if (fechaEnvio == null) {
            fechaEnvio = LocalDateTime.now();
        }
        if (cantidadTotal == null) {
            cantidadTotal = 0;
        }
    }

    public void agregarItem(InventarioRequerimientoItem item) {
        if (item == null) return;
        item.setRequerimiento(this);
        items.add(item);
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

    public Integer getCantidadTotal() {
        return cantidadTotal;
    }

    public void setCantidadTotal(Integer cantidadTotal) {
        this.cantidadTotal = cantidadTotal;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public List<InventarioRequerimientoItem> getItems() {
        return items;
    }

    private String clean(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
