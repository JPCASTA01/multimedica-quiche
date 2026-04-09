package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "cobro_hospitalario_pago_detalle")
public class CobroCuentaHospitalariaPagoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "cobro_id", nullable = false)
    private CobroCuentaHospitalaria cobro;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPagoHospitalario metodoPago;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto = BigDecimal.ZERO;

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

    public Long getId() {
        return id;
    }

    public CobroCuentaHospitalaria getCobro() {
        return cobro;
    }

    public void setCobro(CobroCuentaHospitalaria cobro) {
        this.cobro = cobro;
    }

    public MetodoPagoHospitalario getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(MetodoPagoHospitalario metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getMonto() {
        return monto == null ? BigDecimal.ZERO : monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto == null ? BigDecimal.ZERO : monto;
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

    @PrePersist
    @PreUpdate
    public void normalize() {
        this.monto = this.monto == null ? BigDecimal.ZERO : this.monto;
        this.cuentaBanco = trimToNull(this.cuentaBanco);
        this.cuentaTipo = trimToNull(this.cuentaTipo);
        this.cuentaNombre = trimToNull(this.cuentaNombre);
        this.cuentaNumero = trimToNull(this.cuentaNumero);
        this.numeroTransaccion = trimToNull(this.numeroTransaccion);
        this.voucherNombreArchivo = trimToNull(this.voucherNombreArchivo);
        this.voucherTipoContenido = trimToNull(this.voucherTipoContenido);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String out = value.trim();
        return out.isEmpty() ? null : out;
    }
}
