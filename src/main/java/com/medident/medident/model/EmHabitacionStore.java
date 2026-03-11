package com.medident.medident.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "em_habitacion_store")
public class EmHabitacionStore {

    @Id
    private Long id;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String payloadJson;

    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
