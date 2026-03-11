package com.medident.medident.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cuentas_bancarias_farmacia")
public class CuentaBancariaFarmacia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @Column(nullable = false, length = 80)
    private String banco;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "numero_cuenta", nullable = false, length = 60)
    private String numeroCuenta;

    /**
     * Puede venir NULL desde BD si ya existían registros viejos.
     * Por eso lo dejamos como Boolean y blindamos los getters.
     */
    @Column(nullable = false)
    private Boolean activo = Boolean.TRUE;

    /* ================= GETTERS / SETTERS ================= */

    public Long getId() { return id; }

    public Clinica getClinica() { return clinica; }
    public void setClinica(Clinica clinica) { this.clinica = clinica; }

    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getNumeroCuenta() { return numeroCuenta; }
    public void setNumeroCuenta(String numeroCuenta) { this.numeroCuenta = numeroCuenta; }

    /** Getter estilo wrapper (útil para JSON o validaciones) */
    public Boolean getActivo() { return activo; }

    /** Getter estilo boolean (compatible con tu controller actual) */
    public boolean isActivo() { return Boolean.TRUE.equals(activo); }

    public void setActivo(Boolean activo) { this.activo = activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
