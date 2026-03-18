package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

@Entity
@Table(
        name = "pacientes",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_pacientes_dpi", columnNames = "dpi")
        }
)
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombres;

    private String apellidos;

    @Column(name = "dpi", unique = true)
    private String dpi;

    private String telefono;

    private String email;

    private LocalDate fechaNacimiento;

    private Integer edad;

    private String lugarNacimiento;

    private String direccion;

    private String estadoCivil;

    private String ocupacion;

    private String religion;

    private String nit;

    @Column(name = "foto_perfil_path", length = 500)
    private String fotoPerfilPath;

    @Column(name = "foto_perfil_nombre_original", length = 255)
    private String fotoPerfilNombreOriginal;

    @Column(name = "foto_perfil_actualizada_en")
    private LocalDateTime fotoPerfilActualizadaEn;

    @ManyToOne
    @JoinColumn(name = "clinica_id")
    private Clinica clinica;

    public Paciente() {
    }

    public Paciente(String nombres,
                    String apellidos,
                    String dpi,
                    String telefono,
                    String email,
                    LocalDate fechaNacimiento,
                    Clinica clinica) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.dpi = dpi;
        this.telefono = telefono;
        this.email = email;
        this.fechaNacimiento = fechaNacimiento;
        this.clinica = clinica;
    }

    @PrePersist
    @PreUpdate
    private void normalizarCampos() {
        if (dpi != null) {
            dpi = dpi.trim();
            dpi = dpi.replaceAll("\\s+", "");
            if (dpi.isBlank()) dpi = null;
        }

        if (fotoPerfilPath != null) {
            fotoPerfilPath = fotoPerfilPath.trim();
            if (fotoPerfilPath.isBlank()) fotoPerfilPath = null;
        }

        if (fotoPerfilNombreOriginal != null) {
            fotoPerfilNombreOriginal = fotoPerfilNombreOriginal.trim();
            if (fotoPerfilNombreOriginal.isBlank()) fotoPerfilNombreOriginal = null;
        }
    }

    public Long getId() { return id; }

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getDpi() { return dpi; }
    public void setDpi(String dpi) { this.dpi = dpi; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public Integer getEdad() { return edad; }
    public void setEdad(Integer edad) { this.edad = edad; }

    public String getLugarNacimiento() { return lugarNacimiento; }
    public void setLugarNacimiento(String lugarNacimiento) { this.lugarNacimiento = lugarNacimiento; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getEstadoCivil() { return estadoCivil; }
    public void setEstadoCivil(String estadoCivil) { this.estadoCivil = estadoCivil; }

    public String getOcupacion() { return ocupacion; }
    public void setOcupacion(String ocupacion) { this.ocupacion = ocupacion; }

    public String getReligion() { return religion; }
    public void setReligion(String religion) { this.religion = religion; }

    public String getNit() { return nit; }
    public void setNit(String nit) { this.nit = nit; }

    public String getFotoPerfilPath() { return fotoPerfilPath; }
    public void setFotoPerfilPath(String fotoPerfilPath) { this.fotoPerfilPath = fotoPerfilPath; }

    public String getFotoPerfilNombreOriginal() { return fotoPerfilNombreOriginal; }
    public void setFotoPerfilNombreOriginal(String fotoPerfilNombreOriginal) { this.fotoPerfilNombreOriginal = fotoPerfilNombreOriginal; }

    public LocalDateTime getFotoPerfilActualizadaEn() { return fotoPerfilActualizadaEn; }
    public void setFotoPerfilActualizadaEn(LocalDateTime fotoPerfilActualizadaEn) { this.fotoPerfilActualizadaEn = fotoPerfilActualizadaEn; }

    public Clinica getClinica() { return clinica; }
    public void setClinica(Clinica clinica) { this.clinica = clinica; }

    @Transient
    public Integer getEdadCalculada() {
        if (edad != null) return edad;
        if (fechaNacimiento == null) return null;

        LocalDate hoy = LocalDate.now();
        if (fechaNacimiento.isAfter(hoy)) return null;

        return Period.between(fechaNacimiento, hoy).getYears();
    }

    @Transient
    public boolean isTieneFotoPerfil() {
        return fotoPerfilPath != null && !fotoPerfilPath.isBlank();
    }

    @Transient
    public String getIniciales() {
        String n1 = (nombres != null && !nombres.isBlank()) ? nombres.trim().substring(0, 1) : "";
        String n2 = (apellidos != null && !apellidos.isBlank()) ? apellidos.trim().substring(0, 1) : "";
        String val = (n1 + n2).trim().toUpperCase();
        return val.isBlank() ? "P" : val;
    }
}