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
 *
 * <p>Quitter un groupe ne supprime pas la ligne : la date de sortie est renseignée, de
 * sorte qu'une appartenance passée reste lisible. La liste par défaut exclut les
 * sortants.</p>
 */
public interface GroupEnrollmentService
{
    /**
     * @param studentId identifiant numérique de la personne étudiante
     * @param groupId identifiant de la cohorte
     * @param periodId identifiant de la période académique
     * @return l'inscription enregistrée, sans date de sortie
     * @throws com.dess.academic.exception.InvalidEnrollmentException quand l'étudiant
     *         n'existe pas, quand la cohorte n'existe pas ou quand elle appartient à une
     *         autre période
     * @throws com.dess.academic.exception.DuplicateEnrollmentException quand
     *         l'inscription existe déjà
     */
    GroupEnrollment enroll(long studentId, UUID groupId, long periodId);

    /**
     * @brief Marque l'étudiant comme sortant du groupe (date de sortie = maintenant).
     *        La ligne n'est pas supprimée, l'appartenance passée reste lisible.
     *
     * @param enrollmentId identifiant de l'inscription
     * @throws com.dess.academic.exception.EnrollmentNotFoundException
     *         quand l'inscription n'existe pas
     */
    void leave(UUID enrollmentId);

    GroupEnrollment get(UUID enrollmentId);

    /**
     * @param groupId identifiant de la cohorte
     * @param periodId identifiant de la période académique
     * @return les membres courants du groupe (sans date de sortie), oldest first
     */
    List<GroupEnrollment> listByGroupAndPeriod(UUID groupId, long periodId);

    /**
     * @param groupId identifiant de la cohorte
     * @param periodId identifiant de la période académique
     * @return toutes les appartenances du groupe pour la période, y compris les
     *         sortants (avec date de sortie), oldest first
     */
    List<GroupEnrollment> listAllByGroupAndPeriod(UUID groupId, long periodId);

    /**
     * @param studentId identifiant numérique de la personne étudiante
     * @return les appartenances courantes de l'étudiant (sans date de sortie),
     *         oldest first
     */
    List<GroupEnrollment> listByStudent(long studentId);
}
