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
 */
public record GroupEnrollment(UUID id, long studentId, UUID groupId,
                              long academicPeriodId, Instant enrolledAt)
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
    }

    /**
     * @param studentId identifiant numérique de la personne étudiante
     * @param groupId identifiant de la cohorte
     * @param academicPeriodId identifiant de la période académique
     * @return une nouvelle inscription datée maintenant
     */
    public static GroupEnrollment create(long studentId, UUID groupId, long academicPeriodId)
    {
        return new GroupEnrollment(UUID.randomUUID(), studentId, groupId,
                academicPeriodId, Instant.now());
    }
}
