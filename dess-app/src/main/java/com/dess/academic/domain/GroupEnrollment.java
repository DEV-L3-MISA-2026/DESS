package com.dess.academic.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Inscription d'un étudiant dans une cohorte pour une période académique.
 *
 * <p>L'étudiant et la période sont des identifiants numériques du module people et de la
 * table {@code period}, comme pour {@link StudentGroup} et {@link CourseOffering}. Une
 * inscription ne mélange donc jamais des identifiants de personnes et des identifiants
 * générés.</p>
 *
 * <p>Une appartenance peut prendre fin : {@code leftAt} est renseigné quand l'étudiant
 * quitte le groupe. La ligne n'est jamais supprimée, de sorte qu'une appartenance passée
 * reste lisible. Tant que {@code leftAt} est null, l'étudiant est considéré comme membre
 * courant du groupe.</p>
 */
public record GroupEnrollment(UUID id, long studentId, UUID groupId,
                              long academicPeriodId, Instant enrolledAt, Instant leftAt)
{
    public GroupEnrollment
    {
        Objects.requireNonNull(id, "id");
        if (studentId <= 0)
        {
            throw new IllegalArgumentException("studentId must be positive");
        }
        Objects.requireNonNull(groupId, "groupId");
        if (academicPeriodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        Objects.requireNonNull(enrolledAt, "enrolledAt");
        if (leftAt != null && leftAt.isBefore(enrolledAt)) {
            throw new IllegalArgumentException("leftAt cannot precede enrolledAt");
        }
    }

    /**
     * @param studentId identifiant numérique de la personne étudiante
     * @param groupId identifiant de la cohorte
     * @param academicPeriodId identifiant de la période académique
     * @return une nouvelle inscription datée maintenant, sans date de sortie
     */
    public static GroupEnrollment create(long studentId, UUID groupId, long academicPeriodId)
    {
        return new GroupEnrollment(UUID.randomUUID(), studentId, groupId,
                academicPeriodId, Instant.now(), null);
    }

    /**
     * @param leftAt date de sortie du groupe
     * @return une copie de cette inscription marquée comme sortie à la date donnée
     */
    public GroupEnrollment left(Instant leftAt)
    {
        if (leftAt == null)
        {
            throw new IllegalArgumentException("leftAt is required");
        }
        if (leftAt.isBefore(enrolledAt)) {
            throw new IllegalArgumentException("leftAt cannot precede enrolledAt");
        }
        return new GroupEnrollment(id, studentId, groupId, academicPeriodId,
                enrolledAt, leftAt);
    }

    /** @return true lorsque l'étudiant appartient encore au groupe (pas de date de sortie). */
    public boolean isCurrent()
    {
        return leftAt == null;
    }
}
