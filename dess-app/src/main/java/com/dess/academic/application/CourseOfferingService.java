package com.dess.academic.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;

/**
 * @brief Course offerings of the academic module.
 *
 * <p>An offering is a delivery of a course to one or more student groups in an
 * academic period. The groups must belong to that period; an offering never
 * mixes two periods.</p>
 */
public interface CourseOfferingService
{
    /**
     * @brief Creates an offering and persists it with its groups.
     * @param command course, period and group ids
     * @return the persisted offering
     * @throws com.dess.academic.exception.CourseNotFoundException when the course is unknown
     * @throws IllegalArgumentException when the period or a group is unknown, or a group
     *         belongs to another period
     */
    CourseOffering create(CreateCourseOfferingCommand command);

    /**
     * @param id offering id
     * @return the stored offering, or an empty result
     */
    Optional<CourseOffering> findById(UUID id);

    /**
     * @param academicPeriodId period id
     * @return the offerings of that period, oldest first
     */
    List<CourseOffering> findByPeriod(long academicPeriodId);

    /**
     * @brief Adds one student group to an existing offering.
     * @param offeringId offering id
     * @param group student group to add
     * @return the updated offering
     * @throws IllegalArgumentException when the offering or the group is unknown,
     *         or the group belongs to another period
     */
    CourseOffering addGroup(UUID offeringId, StudentGroup group);

    /**
     * @brief Removes one student group from an existing offering.
     * @param offeringId offering id
     * @param groupId group id to remove
     * @return the updated offering
     * @throws IllegalArgumentException when the offering or the group is unknown,
     *         or the group is not assigned to the offering
     */
    CourseOffering removeGroup(UUID offeringId, UUID groupId);
}
