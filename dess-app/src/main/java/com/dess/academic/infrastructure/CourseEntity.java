package com.dess.academic.infrastructure;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de la table course. */
@Cacheable
@Entity
@Table(name = "course")
public class CourseEntity {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 30)
    private String code;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "teaching_unit_id")
    private UUID teachingUnitId;
    @Column(precision = 4, scale = 2)
    private BigDecimal coefficient;

    protected CourseEntity() {}

    public CourseEntity(UUID id, String code, String title, boolean active, Instant createdAt) {
        this(id, code, title, active, createdAt, null, null);
    }

    public CourseEntity(UUID id, String code, String title, boolean active,
                        Instant createdAt, UUID teachingUnitId,
                        BigDecimal coefficient) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.active = active;
        this.createdAt = createdAt;
        this.teachingUnitId = teachingUnitId;
        this.coefficient = coefficient;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getTeachingUnitId() { return teachingUnitId; }
    public BigDecimal getCoefficient() { return coefficient; }
}
