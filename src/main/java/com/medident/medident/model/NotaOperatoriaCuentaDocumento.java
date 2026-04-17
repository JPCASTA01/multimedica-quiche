package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "nota_operatoria_cuenta_documento")
public class NotaOperatoriaCuentaDocumento {

    public enum Tipo {
        ESTUDIO, CONSENTIMIENTO, PDF, OTRO;

        public static Tipo from(String v) {
            if (v == null) return OTRO;
            try {
                return Tipo.valueOf(v.trim().toUpperCase());
            } catch (Exception e) {
                return OTRO;
            }
        }
    }

    public enum Seccion {
        OPERATORIA, EVOLUCION;

        public static Seccion from(String v) {
            if (v == null) return OPERATORIA;
            try {
                return Seccion.valueOf(v.trim().toUpperCase());
            } catch (Exception e) {
                return OPERATORIA;
            }
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private NotaOperatoriaCuenta cuenta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo = Tipo.OTRO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Seccion seccion = Seccion.OPERATORIA;

    @Column(nullable = false)
    private String nombreOriginal;

    private String titulo;

    @Column(nullable = false)
    private String storedFilename;

    @Column(nullable = false)
    private String rutaRelativa;

    private String mimeType;

    private Long sizeBytes;

    private LocalDateTime uploadedAt;

    private String uploadedBy;

    public Long getId() { return id; }

    public NotaOperatoriaCuenta getCuenta() { return cuenta; }
    public void setCuenta(NotaOperatoriaCuenta cuenta) { this.cuenta = cuenta; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = (tipo != null ? tipo : Tipo.OTRO); }

    public Seccion getSeccion() { return seccion; }
    public void setSeccion(Seccion seccion) { this.seccion = (seccion != null ? seccion : Seccion.OPERATORIA); }

    public String getNombreOriginal() { return nombreOriginal; }
    public void setNombreOriginal(String nombreOriginal) { this.nombreOriginal = nombreOriginal; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getStoredFilename() { return storedFilename; }
    public void setStoredFilename(String storedFilename) { this.storedFilename = storedFilename; }

    public String getRutaRelativa() { return rutaRelativa; }
    public void setRutaRelativa(String rutaRelativa) { this.rutaRelativa = rutaRelativa; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
}
