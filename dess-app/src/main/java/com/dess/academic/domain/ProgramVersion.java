package com.dess.academic.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Version immuable d'un programme académique.
 *
 * @param academicPeriodId période académique de la version, ou {@code null} pour une version
 *                         créée avant que les versions soient rattachées à une période
 */
public record ProgramVersion(Long id, long programId, String code, LocalDate effectiveFrom,
                             LocalDate effectiveTo, ProgramVersionStatus status,
                             int minCredits, Integer maxCredits, Long academicPeriodId) {

    /** Constructeur de compatibilité sans période. */
    public ProgramVersion(Long id, long programId, String code, LocalDate effectiveFrom,
                          LocalDate effectiveTo, ProgramVersionStatus status,
                          int minCredits, Integer maxCredits) {
        this(id, programId, code, effectiveFrom, effectiveTo, status, minCredits, maxCredits, null);
    }

    /** Constructeur de compatibilité sans borne de crédits (min = 0, pas de max). */
    public ProgramVersion(Long id, long programId, String code, LocalDate effectiveFrom,
                          LocalDate effectiveTo, ProgramVersionStatus status) {
        this(id, programId, code, effectiveFrom, effectiveTo, status, 0, null, null);
    }

    /** @brief Creates a version without an effect period. */
    public ProgramVersion(Long id, long programId, String code,
                          ProgramVersionStatus status) {
        this(id, programId, code, null, null, status, 0, null, null);
    }

    /** @brief Creates a version without an effect period but with credit bounds. */
    public ProgramVersion(Long id, long programId, String code,
                          ProgramVersionStatus status,
                          int minCredits, Integer maxCredits) {
        this(id, programId, code, null, null, status, minCredits, maxCredits, null);
    }

    public ProgramVersion {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(status, "status");
        if (code.isBlank()) throw new IllegalArgumentException("Le code de la version est obligatoire");
        if (effectiveFrom != null && effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La fin d'effet ne peut précéder son début");
        }
        if (minCredits < 0) throw new IllegalArgumentException("Le minimum de crédits ne peut être négatif");
        if (maxCredits != null && maxCredits < minCredits) {
            throw new IllegalArgumentException("Le maximum de crédits doit être supérieur ou égal au minimum");
        }
        if (academicPeriodId != null && academicPeriodId <= 0) {
            throw new IllegalArgumentException("L'identifiant de la période doit être positif");
        }
    }
}
