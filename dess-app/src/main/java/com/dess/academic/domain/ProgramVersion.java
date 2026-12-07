package com.dess.academic.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Version immuable d'un programme académique. */
public record ProgramVersion(Long id, long programId, String code, LocalDate effectiveFrom,
                             LocalDate effectiveTo, ProgramVersionStatus status,
                             int minCredits, Integer maxCredits) {

    /** Constructeur de compatibilité sans borne de crédits (min = 0, pas de max). */
    public ProgramVersion(Long id, long programId, String code, LocalDate effectiveFrom,
                          LocalDate effectiveTo, ProgramVersionStatus status) {
        this(id, programId, code, effectiveFrom, effectiveTo, status, 0, null);
    }

    public ProgramVersion {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(status, "status");
        if (code.isBlank()) throw new IllegalArgumentException("Le code de la version est obligatoire");
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La fin d'effet ne peut précéder son début");
        }
        if (minCredits < 0) throw new IllegalArgumentException("Le minimum de crédits ne peut être négatif");
        if (maxCredits != null && maxCredits < minCredits) {
            throw new IllegalArgumentException("Le maximum de crédits doit être supérieur ou égal au minimum");
        }
    }
}
