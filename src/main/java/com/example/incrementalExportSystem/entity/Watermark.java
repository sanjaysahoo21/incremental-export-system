package com.example.incrementalExportSystem.entity;

import java.time.ZonedDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "watermarks")
public class Watermark {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "consumer_id", unique = true, nullable = false)
    private String consumerId;

    @Column(name = "last_exported_at", nullable = false)
    private ZonedDateTime lastExportedAt;

    @Column(name = "updated_at", nullable = false)
    private ZonedDateTime updatedAt;

    public Watermark() {
    }

    public Watermark(Long id, String consumerId, ZonedDateTime lastExportedAt, ZonedDateTime updatedAt) {
        this.id = id;
        this.consumerId = consumerId;
        this.lastExportedAt = lastExportedAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getConsumerId() {
        return consumerId;
    }

    public void setConsumerId(String consumerId) {
        this.consumerId = consumerId;
    }

    public ZonedDateTime getLastExportedAt() {
        return lastExportedAt;
    }

    public void setLastExportedAt(ZonedDateTime lastExportedAt) {
        this.lastExportedAt = lastExportedAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(ZonedDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    

}
