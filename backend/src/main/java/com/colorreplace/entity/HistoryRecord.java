package com.colorreplace.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "history_records")
public class HistoryRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "src_color", nullable = false)
    private String srcColor;

    @Column(name = "dst_color", nullable = false)
    private String dstColor;

    @Column(name = "tolerance", nullable = false)
    private Double tolerance;

    @Column(name = "algorithm")
    private String algorithm;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public HistoryRecord() {
        this.createdAt = LocalDateTime.now();
    }

    public HistoryRecord(String srcColor, String dstColor, Double tolerance, String algorithm) {
        this.srcColor = srcColor;
        this.dstColor = dstColor;
        this.tolerance = tolerance;
        this.algorithm = algorithm;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSrcColor() {
        return srcColor;
    }

    public void setSrcColor(String srcColor) {
        this.srcColor = srcColor;
    }

    public String getDstColor() {
        return dstColor;
    }

    public void setDstColor(String dstColor) {
        this.dstColor = dstColor;
    }

    public Double getTolerance() {
        return tolerance;
    }

    public void setTolerance(Double tolerance) {
        this.tolerance = tolerance;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
