package com.dess.academic.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief A delivery of one course to one or more student groups in a period.
 *
 * <p>The groups are a set: the same group cannot appear twice, and an
 * offering without a group is meaningless. The groups of an offering must
 * belong to its academic period, so an offering never mixes two periods.</p>
 */
public record CourseOffering(
        UUID id,
        UUID courseId,
        long academicPeriodId,
        List<UUID> groupIds,
        Instant createdAt)
{
    public CourseOffering
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(courseId, "courseId is required");
        if (academicPeriodId <= 0)
        {
            throw new IllegalArgumentException("academicPeriodId must be positive");
        }
        Objects.requireNonNull(groupIds, "groupIds are required");
        if (groupIds.isEmpty())
        {
            throw new IllegalArgumentException("a course offering needs at least one student group");
        }
        if (groupIds.stream().anyMatch(Objects::isNull))
        {
            throw new IllegalArgumentException("group id is required");
        }
        if (new HashSet<>(groupIds).size() != groupIds.size())
        {
            throw new IllegalArgumentException(
                    "a student group must appear only once in a course offering");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
        groupIds = List.copyOf(groupIds);
    }

    /**
     * Creates an offering after checking that every group belongs to the period.
     *
     * @param courseId course delivered by the offering
     * @param academicPeriodId period that owns the groups
     * @param groups the groups that attend the course, at least one
     * @return the new offering
     */
    public static CourseOffering create(UUID courseId, long academicPeriodId,
                                        List<StudentGroup> groups)
    {
        Objects.requireNonNull(groups, "groups are required");
        if (groups.isEmpty())
        {
            throw new IllegalArgumentException(
                    "a course offering needs at least one student group");
        }

        List<UUID> groupIds = groups.stream()
                .map(group -> Objects.requireNonNull(group, "group is required"))
                .map(group ->
                {
                    if (group.academicPeriodId() != academicPeriodId)
                    {
                        throw new IllegalArgumentException("student group " + group.code()
                                + " belongs to period " + group.academicPeriodId()
                                + ", not " + academicPeriodId);
                    }
                    return group.id();
                })
                .toList();

        return new CourseOffering(UUID.randomUUID(), courseId, academicPeriodId,
                groupIds, Instant.now());
    }
}
