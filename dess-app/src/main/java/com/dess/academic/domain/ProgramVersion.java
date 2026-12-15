package com.dess.academic.domain;

import java.util.Objects;

/** Version immuable d'un programme académique. */
public record ProgramVersion(Long id, long programId, String code,
                             ProgramVersionStatus status,
                             int minCredits, Integer maxCredits) {

    /** Constructeur de compatibilité sans borne de crédits (min = 0, pas de max). */
    public ProgramVersion(Long id, long programId, String code,
                          ProgramVersionStatus status) {
        this(id, programId, code, status, 0, null);
    }

    public ProgramVersion(Long id, long programId, String code,
                          java.time.LocalDate effectiveFrom,
                          java.time.LocalDate effectiveTo,
                          ProgramVersionStatus status) {
        this(id, programId, code, status, 0, null);
        if (effectiveTo != null && effectiveFrom != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La fin d'effet ne peut précéder son début");
        }
    }

    public ProgramVersion(Long id, long programId, String code,
                          java.time.LocalDate effectiveFrom,
                          java.time.LocalDate effectiveTo,
                          ProgramVersionStatus status, int minCredits, Integer maxCredits) {
        this(id, programId, code, status, minCredits, maxCredits);
        if (effectiveTo != null && effectiveFrom != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La fin d'effet ne peut précéder son début");
        }
    }

    public ProgramVersion {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(status, "status");
        if (code.isBlank()) throw new IllegalArgumentException("Le code de la version est obligatoire");
        if (minCredits < 0) throw new IllegalArgumentException("Le minimum de crédits ne peut être négatif");
        if (maxCredits != null && maxCredits < minCredits) {
            throw new IllegalArgumentException("Le maximum de crédits doit être supérieur ou égal au minimum");
        }
    }

    @Deprecated
    public java.time.LocalDate effectiveFrom() { return null; }

    @Deprecated
    public java.time.LocalDate effectiveTo() { return null; }
}
