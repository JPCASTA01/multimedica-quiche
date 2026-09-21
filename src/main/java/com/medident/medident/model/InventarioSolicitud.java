package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "inventario_solicitud")
public class InventarioSolicitud {
    @Version
    private long version;
    public enum Tipo { NUEVO_REQUERIMIENTO, DEVOLUCION }
    public enum Estado { PENDIENTE, APROBADA, RECHAZADA }
    @OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("medicamentoId ASC")
    private List<InventarioSolicitudItem> items = new ArrayList<>();
    public List<InventarioSolicitudItem> getItems() { return items; }
    public void agregar(InventarioSolicitudItem item) { item.setSolicitud(this); items.add(item); }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long clinicaId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32)
    private HistorialEnvioInventarioDestino destino;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private Tipo tipo;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private Estado estado;
    @Column(nullable = false, length = 80)
    private String solicitante;
    @Column(nullable = false, length = 180)
    private String personaRecibe;
    @Column(length = 80)
    private String aprobador;
    @Column(length = 500)
    private String motivo;
    @Column(nullable = false, unique = true, length = 36)
    private String idempotencyKey;
    @Column(nullable = false)
    private LocalDateTime fecha;
    
    private LocalDateTime fechaResolucion;
    
    private Long requerimientoId;
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean ocultaEnHijo;
    public boolean isOcultaEnHijo() { return ocultaEnHijo; }
    public void setOcultaEnHijo(boolean value) { this.ocultaEnHijo = value; }
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getClinicaId() { return clinicaId; }
    public void setClinicaId(Long value) { this.clinicaId = value; }
    public HistorialEnvioInventarioDestino getDestino() { return destino; }
    public void setDestino(HistorialEnvioInventarioDestino value) { this.destino = value; }
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo value) { this.tipo = value; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado value) { this.estado = value; }
    public String getSolicitante() { return solicitante; }
    public void setSolicitante(String value) { this.solicitante = value; }
    public String getPersonaRecibe() { return personaRecibe; }
    public void setPersonaRecibe(String value) { this.personaRecibe = value; }
    public String getAprobador() { return aprobador; }
    public void setAprobador(String value) { this.aprobador = value; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String value) { this.motivo = value; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String value) { this.idempotencyKey = value; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime value) { this.fecha = value; }
    public LocalDateTime getFechaResolucion() { return fechaResolucion; }
    public void setFechaResolucion(LocalDateTime value) { this.fechaResolucion = value; }
    public Long getRequerimientoId() { return requerimientoId; }
    public void setRequerimientoId(Long value) { this.requerimientoId = value; }
}
