package com.dess.academic.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Cours immuable du catalogue académique.
 *
 * <p>At university a course is an ECUE: it belongs to exactly one UE
 * (teaching unit) and carries a coefficient inside that UE. Outside
 * university, lycee and college courses keep both fields empty.</p>
 */
public record Course(UUID id, String code, String title, boolean active,
                     Instant createdAt, UUID teachingUnitId,
                     BigDecimal coefficient) {
    public Course {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdAt, "createdAt");
        code = normalizeCode(code);
        title = requireText(title, "Le titre du cours est obligatoire");
        if (coefficient != null && coefficient.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Le coefficient de l'ECUE doit etre positif");
        }
    }

    public Course(UUID id, String code, String title, boolean active,
                  Instant createdAt) {
        this(id, code, title, active, createdAt, null, null);
    }

    /** Crée un cours actif avec un identifiant et une date de création neufs. */
    public static Course create(String code, String title) {
        return new Course(UUID.randomUUID(), code, title, true, Instant.now());
    }

    /**
     * Attaches this ECUE to its one UE. A second, different UE is refused:
     * an ECUE never belongs to two UE at once.
     */
    public Course attachedTo(UUID unitId, BigDecimal newCoefficient) {
        Objects.requireNonNull(unitId, "teachingUnitId");
        if (teachingUnitId != null && !teachingUnitId.equals(unitId)) {
            throw new IllegalStateException(
                    "Un ECUE n'a qu'un seul UE, deja rattache a un autre UE");
        }
        return new Course(id, code, title, active, createdAt, unitId,
                newCoefficient == null ? coefficient : newCoefficient);
    }

    /** Renomme le cours sans modifier son identité ni son état. */
    public Course renamed(String newTitle) {
        return new Course(id, code, newTitle, active, createdAt,
                teachingUnitId, coefficient);
    }

    /** Désactive le cours sans le supprimer du catalogue. */
    public Course deactivated() {
        return new Course(id, code, title, false, createdAt,
                teachingUnitId, coefficient);
    }

    /** Normalise le code : texte obligatoire, sans espaces superflus, en majuscules. */
    public static String normalizeCode(String code) {
        return requireText(code, "Le code du cours est obligatoire").toUpperCase();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
