package com.medident.medident.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "venta_farmacia")
public class VentaFarmacia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "clinica_id", nullable = false)
    private Clinica clinica;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "caja_id", nullable = false)
    private CajaFarmacia caja;

    @Column(nullable = false)
    private LocalDateTime fechaHora;

    @Column(length = 160)
    private String cliente;

    @Column(name = "nit", length = 32)
    private String nit; // NIT o C/F

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MetodoPagoFarmacia metodoPago;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    // =========================
    // TARJETA / TRANSFERENCIA
    // =========================
    @Column(length = 80)
    private String numeroTransaccion;

    @Column(name = "idempotency_key", length = 80)
    private String idempotencyKey;

    /**
     * ✅ PostgreSQL: byte[] SIN @Lob => Hibernate lo mapea a BYTEA (no OID).
     */
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "voucher_imagen", columnDefinition = "bytea")
    private byte[] voucherImagen;

    @Column(name = "voucher_nombre_archivo", length = 255)
    private String voucherNombreArchivo;

    @Column(name = "voucher_tipo_contenido", length = 120)
    private String voucherTipoContenido;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaFarmaciaDetalle> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaFarmaciaPagoDetalle> pagosDetalle = new ArrayList<>();

    public Long getId() { return id; }
    public Long getVersion() { return version == null ? 0L : version; }

    public Clinica getClinica() { return clinica; }
    public void setClinica(Clinica clinica) { this.clinica = clinica; }

    public CajaFarmacia getCaja() { return caja; }
    public void setCaja(CajaFarmacia caja) { this.caja = caja; }

    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }

    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }

    public String getNit() { return nit; }
    public void setNit(String nit) { this.nit = nit; }

    public MetodoPagoFarmacia getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPagoFarmacia metodoPago) { this.metodoPago = metodoPago; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public String getNumeroTransaccion() { return numeroTransaccion; }
    public void setNumeroTransaccion(String numeroTransaccion) { this.numeroTransaccion = numeroTransaccion; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public byte[] getVoucherImagen() { return voucherImagen; }
    public void setVoucherImagen(byte[] voucherImagen) { this.voucherImagen = voucherImagen; }

    public String getVoucherNombreArchivo() { return voucherNombreArchivo; }
    public void setVoucherNombreArchivo(String voucherNombreArchivo) { this.voucherNombreArchivo = voucherNombreArchivo; }

    public String getVoucherTipoContenido() { return voucherTipoContenido; }
    public void setVoucherTipoContenido(String voucherTipoContenido) { this.voucherTipoContenido = voucherTipoContenido; }

    public List<VentaFarmaciaDetalle> getDetalles() { return detalles; }
    public void setDetalles(List<VentaFarmaciaDetalle> detalles) { this.detalles = detalles; }

    public List<VentaFarmaciaPagoDetalle> getPagosDetalle() { return pagosDetalle; }
    public void setPagosDetalle(List<VentaFarmaciaPagoDetalle> pagosDetalle) { this.pagosDetalle = pagosDetalle; }
}
