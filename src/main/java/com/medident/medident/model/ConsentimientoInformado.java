package com.medident.medident.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "consentimientos_informados")
public class ConsentimientoInformado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false)
    private String contentType;

    @Column(name = "data", columnDefinition = "bytea")
    private byte[] data;

    @Column(length = 255)
    private String storageBucket;

    @Column(length = 1000)
    private String storageObjectPath;

    @Column(nullable = false)
    private boolean storageMigrado = false;

    @Column(nullable = false)
    private LocalDateTime creadoEn;

    @Column(nullable = false)
    private LocalDateTime actualizadoEn;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.creadoEn = now;
        this.actualizadoEn = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.actualizadoEn = LocalDateTime.now();
    }

    public ConsentimientoInformado() {}

    public ConsentimientoInformado(String nombre, String originalFilename, String contentType, byte[] data) {
        this.nombre = nombre;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.data = data;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    public String getStorageBucket() {
        return storageBucket;
    }

    public void setStorageBucket(String storageBucket) {
        this.storageBucket = storageBucket;
    }

    public String getStorageObjectPath() {
        return storageObjectPath;
    }

    public void setStorageObjectPath(String storageObjectPath) {
        this.storageObjectPath = storageObjectPath;
    }

    public boolean isStorageMigrado() {
        return storageMigrado;
    }

    public void setStorageMigrado(boolean storageMigrado) {
        this.storageMigrado = storageMigrado;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public LocalDateTime getActualizadoEn() {
        return actualizadoEn;
    }
}