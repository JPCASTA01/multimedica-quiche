package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

@Entity
@Table(name = "personal", uniqueConstraints = {
        @UniqueConstraint(name = "uk_personal_correo", columnNames = "correo")
})
public class Personal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String nombre;

    private Integer edad;

    private LocalDate fechaNacimiento;

    @Column(nullable = false, length = 180)
    private String correo;

    @Column(nullable = false, length = 160)
    private String puesto;

    @Column(precision = 14, scale = 2)
    private BigDecimal salarioMensual = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal salarioPorTurno = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean activo = true;

    @PrePersist
    @PreUpdate
    private void normalize() {
        nombre = clean(nombre);
        correo = clean(correo);
        puesto = clean(puesto);

        if (salarioMensual == null) salarioMensual = BigDecimal.ZERO;
        if (salarioPorTurno == null) salarioPorTurno = BigDecimal.ZERO;
        if (activo == null) activo = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Integer getEdad() { return edad; }
    public void setEdad(Integer edad) { this.edad = edad; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getPuesto() { return puesto; }
    public void setPuesto(String puesto) { this.puesto = puesto; }

    public BigDecimal getSalarioMensual() { return salarioMensual == null ? BigDecimal.ZERO : salarioMensual; }
    public void setSalarioMensual(BigDecimal salarioMensual) { this.salarioMensual = salarioMensual; }

    public BigDecimal getSalarioPorTurno() { return salarioPorTurno == null ? BigDecimal.ZERO : salarioPorTurno; }
    public void setSalarioPorTurno(BigDecimal salarioPorTurno) { this.salarioPorTurno = salarioPorTurno; }

    public Boolean getActivo() { return activo; }
    public boolean isActivo() { return Boolean.TRUE.equals(activo); }
    public void setActivo(Boolean activo) { this.activo = activo; }

    @Transient
    public Integer getEdadCalculada() {
        if (edad != null) return edad;
        if (fechaNacimiento == null) return null;
        LocalDate hoy = LocalDate.now();
        if (fechaNacimiento.isAfter(hoy)) return null;
        return Period.between(fechaNacimiento, hoy).getYears();
    }

    @Transient
    public boolean isTieneSalarioMensual() {
        return getSalarioMensual().compareTo(BigDecimal.ZERO) > 0;
    }

    @Transient
    public boolean isTieneSalarioPorTurno() {
        return getSalarioPorTurno().compareTo(BigDecimal.ZERO) > 0;
    }

    private String clean(String value) {
        if (value == null) return null;
        String out = value.trim().replaceAll("\\s+", " ");
        return out.isBlank() ? null : out;
    }
}
