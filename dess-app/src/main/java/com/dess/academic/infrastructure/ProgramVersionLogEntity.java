package com.dess.academic.infrastructure;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Historique des transitions d'une version de programme. */
@Entity
@Table(name = "program_version_log")
public class ProgramVersionLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "program_version_id", nullable = false)
    private long programVersionId;

    @Column(nullable = false, length = 20)
    private String action;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    protected ProgramVersionLogEntity() {}

    public ProgramVersionLogEntity(long programVersionId, String action) {
        this.programVersionId = programVersionId;
        this.action = action;
        this.occurredAt = OffsetDateTime.now();
    }
}
