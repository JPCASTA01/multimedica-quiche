package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cobro_cuenta_hospitalaria")
public class CobroCuentaHospitalaria {

    public enum ModuloCuentaHospitalaria {
        GASTOS_MEDICOS,
        EMERGENCIA,
        CIRUGIA_MENOR
    }

    public enum AccionCuentaHospitalaria {
        FINALIZAR,
        CREDITO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ModuloCuentaHospitalaria modulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccionCuentaHospitalaria accion;

    @Column(name = "resumen_uuid", nullable = false, length = 80)
    private String resumenUuid;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "habitacion_id", nullable = false)
    private Long habitacionId;

    @Column(name = "habitacion_nombre", length = 160)
    private String habitacionNombre;

    @Column(name = "paciente_id")
    private Long pacienteId;

    @Column(name = "paciente_nombre", length = 180)
    private String pacienteNombre;

    @Column(name = "paciente_edad")
    private Integer pacienteEdad;

    @Column(name = "paciente_dpi", length = 40)
    private String pacienteDpi;

    @Column(name = "diagnostico", length = 300)
    private String diagnostico;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPagoHospitalario metodoPago;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_bancaria_id")
    private CuentaBancariaFarmacia cuentaBancaria;

    @Column(name = "cuenta_banco", length = 80)
    private String cuentaBanco;

    @Column(name = "cuenta_tipo", length = 40)
    private String cuentaTipo;

    @Column(name = "cuenta_nombre", length = 120)
    private String cuentaNombre;

    @Column(name = "cuenta_numero", length = 60)
    private String cuentaNumero;

    @Column(name = "numero_transaccion", length = 80)
    private String numeroTransaccion;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "voucher_imagen", columnDefinition = "bytea")
    private byte[] voucherImagen;

    @Column(name = "voucher_nombre_archivo", length = 255)
    private String voucherNombreArchivo;

    @Column(name = "voucher_tipo_contenido", length = 120)
    private String voucherTipoContenido;

    @OneToMany(mappedBy = "cobro", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<CobroCuentaHospitalariaPagoDetalle> pagosDetalle = new java.util.ArrayList<>();

    public Long getId() {
        return id;
    }

    public Clinica getClinica() {
        return clinica;
    }

    public void setClinica(Clinica clinica) {
        this.clinica = clinica;
    }

    public ModuloCuentaHospitalaria getModulo() {
        return modulo;
    }

    public void setModulo(ModuloCuentaHospitalaria modulo) {
        this.modulo = modulo;
    }

    public AccionCuentaHospitalaria getAccion() {
        return accion;
    }

    public void setAccion(AccionCuentaHospitalaria accion) {
        this.accion = accion;
    }

    public String getResumenUuid() {
        return resumenUuid;
    }

    public void setResumenUuid(String resumenUuid) {
        this.resumenUuid = trimToNull(resumenUuid);
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public Long getHabitacionId() {
        return habitacionId;
    }

    public void setHabitacionId(Long habitacionId) {
        this.habitacionId = habitacionId;
    }

    public String getHabitacionNombre() {
        return habitacionNombre;
    }

    public void setHabitacionNombre(String habitacionNombre) {
        this.habitacionNombre = trimToNull(habitacionNombre);
    }

    public Long getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(Long pacienteId) {
        this.pacienteId = pacienteId;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = trimToNull(pacienteNombre);
    }

    public Integer getPacienteEdad() {
        return pacienteEdad;
    }

    public void setPacienteEdad(Integer pacienteEdad) {
        this.pacienteEdad = pacienteEdad;
    }

    public String getPacienteDpi() {
        return pacienteDpi;
    }

    public void setPacienteDpi(String pacienteDpi) {
        this.pacienteDpi = trimToNull(pacienteDpi);
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public void setDiagnostico(String diagnostico) {
        this.diagnostico = trimToNull(diagnostico);
    }

    public MetodoPagoHospitalario getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPagoHospitalario metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getTotal() {
        return nz(total);
    }

    public void setTotal(BigDecimal total) {
        this.total = nz(total);
    }

    public CuentaBancariaFarmacia getCuentaBancaria() {
        return cuentaBancaria;
    }

    public void setCuentaBancaria(CuentaBancariaFarmacia cuentaBancaria) {
        this.cuentaBancaria = cuentaBancaria;
    }

    public String getCuentaBanco() {
        return cuentaBanco;
    }

    public void setCuentaBanco(String cuentaBanco) {
        this.cuentaBanco = trimToNull(cuentaBanco);
    }

    public String getCuentaTipo() {
        return cuentaTipo;
    }

    public void setCuentaTipo(String cuentaTipo) {
        this.cuentaTipo = trimToNull(cuentaTipo);
    }

    public String getCuentaNombre() {
        return cuentaNombre;
    }

    public void setCuentaNombre(String cuentaNombre) {
        this.cuentaNombre = trimToNull(cuentaNombre);
    }

    public String getCuentaNumero() {
        return cuentaNumero;
    }

    public void setCuentaNumero(String cuentaNumero) {
        this.cuentaNumero = trimToNull(cuentaNumero);
    }

    public String getNumeroTransaccion() {
        return numeroTransaccion;
    }

    public void setNumeroTransaccion(String numeroTransaccion) {
        this.numeroTransaccion = trimToNull(numeroTransaccion);
    }

    public byte[] getVoucherImagen() {
        return voucherImagen;
    }

    public void setVoucherImagen(byte[] voucherImagen) {
        this.voucherImagen = voucherImagen;
    }

    public String getVoucherNombreArchivo() {
        return voucherNombreArchivo;
    }

    public void setVoucherNombreArchivo(String voucherNombreArchivo) {
        this.voucherNombreArchivo = trimToNull(voucherNombreArchivo);
    }

    public String getVoucherTipoContenido() {
        return voucherTipoContenido;
    }

    public void setVoucherTipoContenido(String voucherTipoContenido) {
        this.voucherTipoContenido = trimToNull(voucherTipoContenido);
    }

    public java.util.List<CobroCuentaHospitalariaPagoDetalle> getPagosDetalle() {
        return pagosDetalle;
    }

    public void setPagosDetalle(java.util.List<CobroCuentaHospitalariaPagoDetalle> pagosDetalle) {
        this.pagosDetalle = pagosDetalle;
    }

    @PrePersist
    public void prePersist() {
        if (this.fechaHora == null) {
            this.fechaHora = LocalDateTime.now();
        }

        this.resumenUuid = trimToNull(this.resumenUuid);
        this.habitacionNombre = trimToNull(this.habitacionNombre);
        this.pacienteNombre = trimToNull(this.pacienteNombre);
        this.pacienteDpi = trimToNull(this.pacienteDpi);
        this.diagnostico = trimToNull(this.diagnostico);
        this.numeroTransaccion = trimToNull(this.numeroTransaccion);
        this.cuentaBanco = trimToNull(this.cuentaBanco);
        this.cuentaTipo = trimToNull(this.cuentaTipo);
        this.cuentaNombre = trimToNull(this.cuentaNombre);
        this.cuentaNumero = trimToNull(this.cuentaNumero);
        this.voucherNombreArchivo = trimToNull(this.voucherNombreArchivo);
        this.voucherTipoContenido = trimToNull(this.voucherTipoContenido);
        this.total = nz(this.total);

        if (this.clinica == null) {
            throw new IllegalStateException("clinica es obligatoria.");
        }
        if (this.modulo == null) {
            throw new IllegalStateException("modulo es obligatorio.");
        }
        if (this.accion == null) {
            throw new IllegalStateException("accion es obligatoria.");
        }
        if (this.resumenUuid == null) {
            throw new IllegalStateException("resumenUuid es obligatorio.");
        }
        if (this.habitacionId == null) {
            throw new IllegalStateException("habitacionId es obligatorio.");
        }
        if (this.metodoPago == null) {
            throw new IllegalStateException("metodoPago es obligatorio.");
        }
    }

    @PreUpdate
    public void preUpdateData() {
        this.resumenUuid = trimToNull(this.resumenUuid);
        this.habitacionNombre = trimToNull(this.habitacionNombre);
        this.pacienteNombre = trimToNull(this.pacienteNombre);
        this.pacienteDpi = trimToNull(this.pacienteDpi);
        this.diagnostico = trimToNull(this.diagnostico);
        this.numeroTransaccion = trimToNull(this.numeroTransaccion);
        this.cuentaBanco = trimToNull(this.cuentaBanco);
        this.cuentaTipo = trimToNull(this.cuentaTipo);
        this.cuentaNombre = trimToNull(this.cuentaNombre);
        this.cuentaNumero = trimToNull(this.cuentaNumero);
        this.voucherNombreArchivo = trimToNull(this.voucherNombreArchivo);
        this.voucherTipoContenido = trimToNull(this.voucherTipoContenido);
        this.total = nz(this.total);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim();
        return out.isEmpty() ? null : out;
    }
}
