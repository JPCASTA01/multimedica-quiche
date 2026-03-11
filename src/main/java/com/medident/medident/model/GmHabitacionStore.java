package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "gm_habitacion_store")
public class GmHabitacionStore {

    @Id
    private Long id;

    @Lob
    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public GmHabitacionStore() {}

    public GmHabitacionStore(Long id, String payloadJson) {
        this.id = id;
        this.payloadJson = payloadJson;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
