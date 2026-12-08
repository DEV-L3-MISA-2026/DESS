package com.dess.academic.application.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.spi.CourseOfferingRepository;
import com.dess.academic.application.spi.PeriodRepository;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.academic.infrastructure.CourseRepository;

/**
 * @brief Application service for course offerings.
 *
 * <p>The course and the period must exist, and every group must exist and belong
 * to the offering's period. The domain record repeats the group rules, so a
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

    @Inject
    public CourseOfferingServiceImpl(CourseOfferingRepository repository,
                                     CourseRepository courseRepository,
                                     PeriodRepository periodRepository,
                                     StudentGroupLookup groupLookup)
    {
        this.repository = repository;
        this.courseRepository = courseRepository;
        this.periodRepository = periodRepository;
        this.groupLookup = groupLookup;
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

        return repository.save(CourseOffering.create(command.courseId(),
                command.academicPeriodId(), groups));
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
    public CourseOffering addGroup(UUID offeringId, StudentGroup group)
    {
        if (offeringId == null)
        {
            throw new IllegalArgumentException("offeringId is required");
        }
        if (group == null)
        {
            throw new IllegalArgumentException("group is required");
        }

        CourseOffering offering = requireOffering(offeringId);
        requireGroupBelongsToPeriod(group, offering.academicPeriodId());

        List<UUID> updated = new ArrayList<>(offering.groupIds());
        if (updated.contains(group.id()))
        {
            throw new IllegalArgumentException(
                    "group " + group.code() + " is already assigned to this offering");
        }
        updated.add(group.id());

        return repository.save(new CourseOffering(offering.id(), offering.courseId(),
                offering.academicPeriodId(), updated, offering.createdAt()));
    }

    @Override
    public CourseOffering removeGroup(UUID offeringId, UUID groupId)
    {
        if (offeringId == null)
        {
            throw new IllegalArgumentException("offeringId is required");
        }
        if (groupId == null)
        {
            throw new IllegalArgumentException("groupId is required");
        }

        CourseOffering offering = requireOffering(offeringId);

        List<UUID> updated = new ArrayList<>(offering.groupIds());
        if (!updated.remove(groupId))
        {
            throw new IllegalArgumentException(
                    "group " + groupId + " is not assigned to this offering");
        }
        if (updated.isEmpty())
        {
            throw new IllegalArgumentException(
                    "a course offering needs at least one student group");
        }

        return repository.save(new CourseOffering(offering.id(), offering.courseId(),
                offering.academicPeriodId(), updated, offering.createdAt()));
    }

    private CourseOffering requireOffering(UUID id)
    {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "course offering not found: " + id));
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

    private void requireGroupBelongsToPeriod(StudentGroup group, long periodId)
    {
        if (group.academicPeriodId() != periodId)
        {
            throw new IllegalArgumentException("student group " + group.code()
                    + " belongs to period " + group.academicPeriodId()
                    + ", not " + periodId);
        }
    }
}
