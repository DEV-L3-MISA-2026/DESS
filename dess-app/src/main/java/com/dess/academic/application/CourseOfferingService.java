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
     * @brief Creates an offering and assigns its first teacher in one transaction.
     *
     * <p>A course delivered to a group always has at least one teacher. If the
     * assignment fails, the whole operation is rolled back.</p>
     *
     * @param command course, period and group ids
     * @param teacherPersonId numeric Person id of a professor
     * @return the persisted offering
     */
    CourseOffering createWithTeacher(CreateCourseOfferingCommand command, long teacherPersonId);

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
