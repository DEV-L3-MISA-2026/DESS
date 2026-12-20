package com.dess.academic.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * UE, unite d'enseignement : ensemble d'ECUE d'un semestre.
 *
 * <p>University only vocabulary. A lycee or college course simply has no
 * teaching unit. One UE holds several ECUE, one ECUE belongs to exactly
 * one UE, enforced by the single teaching_unit_id column on course and
 * by {@link Course#attachedTo}.</p>
 */
public record TeachingUnit(UUID id, String code, String title, Integer semester,
                           Integer credits, boolean active, Instant createdAt)
{
    public TeachingUnit
    {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdAt, "createdAt");
        code = Course.normalizeCode(code);
        if (title == null || title.isBlank())
        {
            throw new IllegalArgumentException("Le titre de l'UE est obligatoire");
        }
        title = title.trim();
        if (semester != null && (semester < 1 || semester > 12))
        {
            throw new IllegalArgumentException("Le semestre doit etre entre 1 et 12");
        }
        if (credits != null && credits <= 0)
        {
            throw new IllegalArgumentException("Les credits de l'UE doivent etre positifs");
        }
    }

    public static TeachingUnit create(String code, String title, Integer semester,
                                      Integer credits)
    {
        return new TeachingUnit(UUID.randomUUID(), code, title, semester, credits,
                true, Instant.now());
    }

    /** Short label, for example UE-DEV-L3-S5, Semestre 5. */
    public String shortLabel()
    {
        return semester == null ? code : code + ", Semestre " + semester;
    }

    public String label()
    {
        return code + " - " + title
                + (semester == null ? "" : ", Semestre " + semester)
                + (credits == null ? "" : ", " + credits + " credits");
    }
}
