package com.dess.academic.application.impl;

import java.util.List;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.TeachingAssignmentRepository;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.exception.CourseOfferingNotFoundException;
import com.dess.academic.exception.DuplicateTeachingAssignmentException;
import com.dess.academic.exception.TeachingAssignmentNotFoundException;
import com.dess.people.application.PeopleService;

/**
 * @brief Application service for the teachers of a course offering.
 *
 * <p>A teacher must be a known Person with a teacher profile. Assigning the same
 * teacher twice is rejected before the write; the database unique constraint
 * repeats the rule for concurrent callers.</p>
 */
@ApplicationScoped
@Transactional
public class TeachingAssignmentServiceImpl implements TeachingAssignmentService
{
    private final TeachingAssignmentRepository repository;
    private final CourseOfferingRepository offerings;
    private final PeopleService peopleService;

    @Inject
    public TeachingAssignmentServiceImpl(TeachingAssignmentRepository repository,
                                         CourseOfferingRepository offerings,
                                         PeopleService peopleService)
    {
        this.repository = repository;
        this.offerings = offerings;
        this.peopleService = peopleService;
    }

    @Override
    public TeachingAssignment assign(UUID courseOfferingId, long teacherPersonId)
    {
        requireOffering(courseOfferingId);
        requireProfessor(teacherPersonId);

        if (repository.findByOfferingAndTeacher(courseOfferingId, teacherPersonId).isPresent())
        {
            throw new DuplicateTeachingAssignmentException(courseOfferingId, teacherPersonId);
        }

        return repository.save(TeachingAssignment.create(courseOfferingId, teacherPersonId));
    }

    @Override
    public void remove(UUID courseOfferingId, long teacherPersonId)
    {
        requireOffering(courseOfferingId);
        TeachingAssignment assignment = repository
                .findByOfferingAndTeacher(courseOfferingId, teacherPersonId)
                .orElseThrow(() -> new TeachingAssignmentNotFoundException(
                        courseOfferingId, teacherPersonId));
        repository.delete(assignment);
    }

    @Override
    public List<TeachingAssignment> findByOffering(UUID courseOfferingId)
    {
        requireOffering(courseOfferingId);
        return repository.findByOffering(courseOfferingId);
    }

    @Override
    public List<TeachingAssignment> findByTeacher(long teacherPersonId)
    {
        if (teacherPersonId <= 0)
        {
            throw new IllegalArgumentException("teacherPersonId must be positive");
        }
        return repository.findByTeacher(teacherPersonId);
    }

    private void requireOffering(UUID courseOfferingId)
    {
        if (courseOfferingId == null)
        {
            throw new IllegalArgumentException("courseOfferingId is required");
        }
        if (offerings.findById(courseOfferingId).isEmpty())
        {
            throw new CourseOfferingNotFoundException(courseOfferingId);
        }
    }

    private void requireProfessor(long teacherPersonId)
    {
        if (teacherPersonId <= 0)
        {
            throw new IllegalArgumentException("teacherPersonId must be positive");
        }
        if (peopleService.findById(teacherPersonId).isEmpty())
        {
            throw new IllegalArgumentException("teacher not found: " + teacherPersonId);
        }
        if (!peopleService.teacherExists(teacherPersonId))
        {
            throw new IllegalArgumentException(
                    "person " + teacherPersonId + " is not a professor");
        }
    }
}
