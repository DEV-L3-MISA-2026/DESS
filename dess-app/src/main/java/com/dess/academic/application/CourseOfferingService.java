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

    /**
     * @param courseId course id
     * @return every offering of that course, oldest first
     */
    List<CourseOffering> findByCourse(UUID courseId);

    /**
     * @brief Tells whether a student is enrolled in an offering of a course.
     *
     * <p>The student must have a current group enrollment in one of the
     * offering's groups, for the offering's period. When {@code studentGroupId}
     * is not null, only offerings that include that group count.</p>
     *
     * @param courseId course whose offerings are inspected
     * @param studentGroupId class group the assessment is for, or null
     * @param studentPersonId numeric person id of the student
     * @return true when the student is enrolled in a matching offering
     */
    boolean isEnrolled(UUID courseId, UUID studentGroupId, long studentPersonId);

    /** Read view for other modules, without exposing the academic domain. */
    default Optional<CourseOfferingView> findViewById(UUID id)
    {
        return findById(id).map(offering -> new CourseOfferingView(offering.id(),
                offering.courseId(), offering.academicPeriodId(), offering.groupIds()));
    }

    /** Read views of every offering of a course, for other modules. */
    default List<CourseOfferingView> findViewsByCourse(UUID courseId)
    {
        return findByCourse(courseId).stream()
                .map(offering -> new CourseOfferingView(offering.id(),
                        offering.courseId(), offering.academicPeriodId(),
                        offering.groupIds()))
                .toList();
    }
}
