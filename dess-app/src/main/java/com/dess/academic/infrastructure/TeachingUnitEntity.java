package com.dess.academic.infrastructure;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de la table teaching_unit, les UE. */
@Cacheable
@Entity
@Table(name = "teaching_unit")
public class TeachingUnitEntity {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 40)
    private String code;
    @Column(nullable = false, length = 200)
    private String title;
    private Integer semester;
    private Integer credits;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TeachingUnitEntity() {}

    public TeachingUnitEntity(UUID id, String code, String title, Integer semester,
                              Integer credits, boolean active, Instant createdAt) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.semester = semester;
        this.credits = credits;
        this.active = active;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public Integer getSemester() { return semester; }
    public Integer getCredits() { return credits; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
