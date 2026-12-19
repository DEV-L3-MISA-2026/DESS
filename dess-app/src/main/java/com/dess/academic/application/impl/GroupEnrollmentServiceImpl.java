package com.dess.academic.application.impl;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.spi.GroupEnrollmentRepository;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.AlreadyLeftEnrollmentException;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.EnrollmentNotFoundException;
import com.dess.academic.exception.GroupNotLeafException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.people.application.PeopleService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Implémentation applicative des inscriptions dans les groupes.
 *
 * <p>L'inscription vérifie l'étudiant par l'interface applicative du module people et la
 * cohorte par le port de lecture des groupes. La cohorte doit appartenir à la période
 * demandée, sinon la ligne stockée contredirait la règle des offres de cours.</p>
 *
 * <p>Quitter un groupe renseigne la date de sortie au lieu de supprimer la ligne, de
 * sorte qu'une appartenance passée reste lisible.</p>
 */
@ApplicationScoped
@Transactional
public class GroupEnrollmentServiceImpl implements GroupEnrollmentService
{
    private final GroupEnrollmentRepository repository;
    private final PeopleService peopleService;
    private final StudentGroupLookup groupLookup;

    @Inject
    public GroupEnrollmentServiceImpl(GroupEnrollmentRepository repository,
                                      PeopleService peopleService,
                                      StudentGroupLookup groupLookup)
    {
        this.repository = repository;
        this.peopleService = peopleService;
        this.groupLookup = groupLookup;
    }

    @Override
    public GroupEnrollment enroll(long studentId, UUID groupId, long periodId)
    {
        if (studentId <= 0)
        {
            throw new IllegalArgumentException("studentId must be positive");
        }
        Objects.requireNonNull(groupId, "groupId");
        if (periodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }

        if (!peopleService.studentExists(studentId))
        {
            throw new InvalidEnrollmentException("Étudiant introuvable : " + studentId);
        }

        StudentGroup group = groupLookup.findById(groupId)
                .orElseThrow(() -> new InvalidEnrollmentException(
                        "Groupe introuvable : " + groupId));
        if (group.academicPeriodId() != periodId)
        {
            throw new InvalidEnrollmentException("Le groupe " + group.code()
                    + " appartient à la période " + group.academicPeriodId()
                    + ", pas à " + periodId);
        }
        if (groupLookup.hasChildren(groupId))
        {
            // DEC-3: the class of a student is a leaf group.
            throw new GroupNotLeafException(group.name());
        }

        if (repository.exists(studentId, groupId, periodId))
        {
            throw duplicate(studentId, groupId, periodId);
        }

        try
        {
            return repository.save(GroupEnrollment.create(studentId, groupId, periodId));
        }
        catch (RuntimeException exception)
        {
            if (repository.isDuplicateConstraintViolation(exception))
            {
                throw duplicate(studentId, groupId, periodId);
            }
            throw exception;
        }
    }

    @Override
    public void leave(UUID enrollmentId)
    {
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        GroupEnrollment enrollment = repository.findById(enrollmentId)
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollmentId));
        if (enrollment.leftAt() != null)
        {
            throw new AlreadyLeftEnrollmentException(enrollmentId);
        }
        repository.save(enrollment.left(Instant.now()));
    }

    @Override
    public GroupEnrollment get(UUID enrollmentId)
    {
        Objects.requireNonNull(enrollmentId, "enrollmentId");
        return repository.findById(enrollmentId)
                .orElseThrow(() -> new EnrollmentNotFoundException(enrollmentId));
    }

    @Override
    public List<GroupEnrollment> listByGroupAndPeriod(UUID groupId, long periodId)
    {
        Objects.requireNonNull(groupId, "groupId");
        if (periodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        return repository.findByGroupAndPeriod(groupId, periodId);
    }

    @Override
    public List<GroupEnrollment> listAllByGroupAndPeriod(UUID groupId, long periodId)
    {
        Objects.requireNonNull(groupId, "groupId");
        if (periodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        return repository.findAllByGroupAndPeriod(groupId, periodId);
    }

    @Override
    public List<GroupEnrollment> listByStudent(long studentId)
    {
        if (studentId <= 0)
        {
            throw new IllegalArgumentException("studentId must be positive");
        }
        return repository.findCurrentByStudent(studentId);
    }

    private DuplicateEnrollmentException duplicate(long studentId, UUID groupId, long periodId)
    {
        return new DuplicateEnrollmentException(studentId, groupId, periodId);
    }
}
