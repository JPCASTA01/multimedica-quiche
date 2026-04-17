package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cirugia_nota_entry")
public class CirugiaNotaEntry {

    public enum Campo {
        EVOLUCION, HALLAZGOS, PROCEDIMIENTO, CIERRE, COMPLICACIONES;

        public static Campo from(String v) {
            if (v == null) return null;
            try { return Campo.valueOf(v.trim().toUpperCase()); }
            catch (Exception e) { return null; }
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private CalProcedimiento procedimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Campo campo;

    @Column(nullable = false)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String contenido;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private String createdBy;

    public Long getId() { return id; }

    public CalProcedimiento getProcedimiento() { return procedimiento; }
    public void setProcedimiento(CalProcedimiento procedimiento) { this.procedimiento = procedimiento; }

    public Campo getCampo() { return campo; }
    public void setCampo(Campo campo) { this.campo = campo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getContenido() { return contenido; }
    public void setContenido(String contenido) { this.contenido = contenido; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
