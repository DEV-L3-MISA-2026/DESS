package com.dess.academic.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.CourseOffering;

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
}
