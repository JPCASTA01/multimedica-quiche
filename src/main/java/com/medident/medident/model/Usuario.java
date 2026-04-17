package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(
        name = "usuarios",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_usuario_username", columnNames = "username")
        }
)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(nullable = false, length = 80)
    private String username;

    @Column(nullable = false)
    private String password; // hash (BCrypt)

    @Column(nullable = false, length = 30)
    private String rol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id")
    private Clinica clinica;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(length = 30)
    private String telefono;

    @Column(length = 25)
    private String dpi;

    @Column(name = "correo_institucional", length = 120)
    private String correoInstitucional;

    @Column(name = "foto_perfil_url", length = 255)
    private String fotoPerfilUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "usuario_modulos",
            joinColumns = @JoinColumn(name = "usuario_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "modulo", nullable = false, length = 40)
    private Set<ModuloSistema> modulosHabilitados = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "modulo_inicial", length = 40)
    private ModuloSistema moduloInicial;

    @Column(name = "acceso_desde")
    private LocalTime accesoDesde;

    @Column(name = "acceso_hasta")
    private LocalTime accesoHasta;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "usuario_dias_permitidos",
            joinColumns = @JoinColumn(name = "usuario_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "dia_semana", nullable = false, length = 20)
    private Set<DayOfWeek> diasPermitidos = new LinkedHashSet<>();

    @Column(name = "usar_solo_turnos", nullable = false)
    private boolean usarSoloTurnos = false;

    @Column(nullable = false)
    private boolean activo = true;

    @Transient
    private String passwordPlain;

    public Usuario() {
    }

    public Long getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        String r = (rol == null) ? "" : rol.trim();
        if (r.toUpperCase().startsWith("ROLE_")) {
            r = r.substring("ROLE_".length());
        }
        r = r.trim().toUpperCase();
        if (r.isBlank()) {
            r = "USER";
        }
        this.rol = r;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDpi() {
        return dpi;
    }

    public void setDpi(String dpi) {
        this.dpi = dpi;
    }

    public String getCorreoInstitucional() {
        return correoInstitucional;
    }

    public void setCorreoInstitucional(String correoInstitucional) {
        this.correoInstitucional = correoInstitucional;
    }

    public String getFotoPerfilUrl() {
        return fotoPerfilUrl;
    }

    public void setFotoPerfilUrl(String fotoPerfilUrl) {
        this.fotoPerfilUrl = fotoPerfilUrl;
    }

    public Set<ModuloSistema> getModulosHabilitados() {
        return modulosHabilitados;
    }

    public void setModulosHabilitados(Set<ModuloSistema> modulosHabilitados) {
        this.modulosHabilitados = (modulosHabilitados == null) ? new LinkedHashSet<>() : modulosHabilitados;
    }

    public ModuloSistema getModuloInicial() {
        return moduloInicial;
    }

    public void setModuloInicial(ModuloSistema moduloInicial) {
        this.moduloInicial = moduloInicial;
    }

    public LocalTime getAccesoDesde() {
        return accesoDesde;
    }

    public void setAccesoDesde(LocalTime accesoDesde) {
        this.accesoDesde = accesoDesde;
    }

    public LocalTime getAccesoHasta() {
        return accesoHasta;
    }

    public void setAccesoHasta(LocalTime accesoHasta) {
        this.accesoHasta = accesoHasta;
    }

    public Set<DayOfWeek> getDiasPermitidos() {
        return diasPermitidos;
    }

    public void setDiasPermitidos(Set<DayOfWeek> diasPermitidos) {
        this.diasPermitidos = (diasPermitidos == null) ? new LinkedHashSet<>() : diasPermitidos;
    }

    public boolean isUsarSoloTurnos() {
        return usarSoloTurnos;
    }

    public void setUsarSoloTurnos(boolean usarSoloTurnos) {
        this.usarSoloTurnos = usarSoloTurnos;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getPasswordPlain() {
        return passwordPlain;
    }

    public void setPasswordPlain(String passwordPlain) {
        this.passwordPlain = passwordPlain;
    }

    public boolean tieneModulo(ModuloSistema modulo) {
        return modulo != null && modulosHabilitados != null && modulosHabilitados.contains(modulo);
    }

    public boolean tieneDiasPermitidos() {
        return diasPermitidos != null && !diasPermitidos.isEmpty();
    }

    public boolean tieneRestriccionHorario() {
        return accesoDesde != null && accesoHasta != null;
    }

    public boolean tieneHorarioBaseCompleto() {
        return accesoDesde != null && accesoHasta != null && tieneDiasPermitidos();
    }

    public boolean esAdmin() {
        String r = (rol == null) ? "" : rol.trim();
        if (r.toUpperCase().startsWith("ROLE_")) {
            r = r.substring("ROLE_".length());
        }
        return r.trim().equalsIgnoreCase("ADMIN");
    }

}
