package com.dess.academic.application.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.exception.DuplicateCourseOfferingException;
import com.dess.academic.infrastructure.CourseRepository;

/**
 * @brief Application service for course offerings.
 *
 * <p>The course and the period must exist, and every group must exist and belong
 * to the offering's period. The same course cannot be offered twice to the
 * same group in the same period. The domain record repeats the group rules, so a
 * caller that skips the service still cannot build an inconsistent offering.</p>
 */
@ApplicationScoped
@Transactional
public class CourseOfferingServiceImpl implements CourseOfferingService
{
    private final CourseOfferingRepository repository;
    private final CourseRepository courseRepository;
    private final PeriodRepository periodRepository;
    private final StudentGroupLookup groupLookup;
    private final TeachingAssignmentService assignments;
    private final GroupEnrollmentService groupEnrollments;

    @Inject
    public CourseOfferingServiceImpl(CourseOfferingRepository repository,
                                     CourseRepository courseRepository,
                                     PeriodRepository periodRepository,
                                     StudentGroupLookup groupLookup,
                                     TeachingAssignmentService assignments,
                                     GroupEnrollmentService groupEnrollments)
    {
        this.repository = repository;
        this.courseRepository = courseRepository;
        this.periodRepository = periodRepository;
        this.groupLookup = groupLookup;
        this.assignments = assignments;
        this.groupEnrollments = groupEnrollments;
    }

    @Override
    public CourseOffering create(CreateCourseOfferingCommand command)
    {
        if (command == null)
        {
            throw new IllegalArgumentException("command is required");
        }
        if (command.courseId() == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        if (command.academicPeriodId() <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        if (command.groupIds() == null || command.groupIds().isEmpty())
        {
            throw new IllegalArgumentException(
                    "a course offering needs at least one student group");
        }

        if (courseRepository.findById(command.courseId()).isEmpty())
        {
            throw new CourseNotFoundException("course not found: " + command.courseId());
        }
        if (periodRepository.findById(command.academicPeriodId()).isEmpty())
        {
            throw new IllegalArgumentException(
                    "academic period not found: " + command.academicPeriodId());
        }

        List<StudentGroup> groups = command.groupIds().stream()
                .map(this::requireGroup)
                .toList();

        for (CourseOffering existing : repository.findByPeriod(command.academicPeriodId()))
        {
            if (!existing.courseId().equals(command.courseId()))
            {
                continue;
            }
            for (UUID groupId : command.groupIds())
            {
                if (existing.groupIds().contains(groupId))
                {
                    throw new DuplicateCourseOfferingException(command.courseId(),
                            command.academicPeriodId(), groupId);
                }
            }
        }

        return repository.save(CourseOffering.create(command.courseId(),
                command.academicPeriodId(), groups));
    }

    @Override
    public CourseOffering createWithTeacher(CreateCourseOfferingCommand command,
                                            long teacherPersonId)
    {
        if (teacherPersonId <= 0)
        {
            throw new IllegalArgumentException("teacherPersonId must be positive");
        }

        CourseOffering offering = create(command);
        assignments.assign(offering.id(), teacherPersonId);
        return offering;
    }

    @Override
    public Optional<CourseOffering> findById(UUID id)
    {
        return repository.findById(id);
    }

    @Override
    public List<CourseOffering> findByPeriod(long academicPeriodId)
    {
        if (academicPeriodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        return repository.findByPeriod(academicPeriodId);
    }

    @Override
    public List<CourseOffering> findByCourse(UUID courseId)
    {
        if (courseId == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        return repository.findByCourse(courseId);
    }

    @Override
    public boolean isEnrolled(UUID courseId, UUID studentGroupId, long studentPersonId)
    {
        if (courseId == null)
        {
            throw new IllegalArgumentException("courseId is required");
        }
        if (studentPersonId <= 0)
        {
            throw new IllegalArgumentException("studentPersonId must be positive");
        }

        List<GroupEnrollment> memberships = groupEnrollments.listByStudent(studentPersonId);

        if (memberships.isEmpty())
        {
            return false;
        }

        return repository.findByCourse(courseId).stream()
                .filter(offering -> studentGroupId == null
                        || offering.groupIds().contains(studentGroupId))
                .anyMatch(offering -> memberships.stream()
                        .anyMatch(membership ->
                                membership.academicPeriodId() == offering.academicPeriodId()
                                        && offering.groupIds().contains(membership.groupId())));
    }

    private StudentGroup requireGroup(UUID groupId)
    {
        if (groupId == null)
        {
            throw new IllegalArgumentException("group id is required");
        }
        return groupLookup.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "student group not found: " + groupId));
    }
}
