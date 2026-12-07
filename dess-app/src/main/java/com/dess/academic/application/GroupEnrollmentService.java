package com.dess.academic.application;

import com.dess.academic.domain.GroupEnrollment;

import java.util.List;
import java.util.UUID;

/**
 * API applicative des inscriptions dans les groupes.
 *
 * <p>Une inscription relie un étudiant réel (identifiant numérique du module people) à
 * une cohorte pour une période académique. L'étudiant doit exister, la cohorte doit
 * exister et appartenir à la période demandée, et une même inscription ne peut pas être
 * enregistrée deux fois.</p>
 */
public interface GroupEnrollmentService
{
    /**
     * @param studentId identifiant numérique de la personne étudiante
     * @param groupId identifiant de la cohorte
     * @param periodId identifiant de la période académique
     * @return l'inscription enregistrée
     * @throws com.dess.academic.exception.InvalidEnrollmentException quand l'étudiant
     *         n'existe pas, quand la cohorte n'existe pas ou quand elle appartient à une
     *         autre période
     * @throws com.dess.academic.exception.DuplicateEnrollmentException quand
     *         l'inscription existe déjà
     */
    GroupEnrollment enroll(long studentId, UUID groupId, long periodId);

    void remove(UUID enrollmentId);

    GroupEnrollment get(UUID enrollmentId);

    List<GroupEnrollment> listByGroupAndPeriod(UUID groupId, long periodId);
}
