package com.medident.medident.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "conta_gasto_interno_categoria")
public class ContabilidadGastoInternoCategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 80, nullable = false, unique = true)
    private String nombre;

    @PrePersist
    @PreUpdate
    private void normalize() {
        nombre = clean(nombre);
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
