package com.dess.academic.application;

import java.util.List;
import java.util.UUID;

/**
 * @brief Prerequisite courses of the academic catalogue.
 *
 * <p>The service refuses a link that closes a dependency cycle, because a
 * course cannot require itself directly or through other courses. The read
 * returns {@link CoursePrerequisiteView}, an application type the assessment
 * module can use without importing the academic domain.</p>
 */
public interface CoursePrerequisiteService
{
    /**
     * @brief Declares that one course requires another course.
     *
     * @param command course, required course and minimum grade
     * @return the stored prerequisite
     * @throws com.dess.academic.exception.CourseNotFoundException when a course is unknown
     * @throws com.dess.academic.exception.DuplicateCoursePrerequisiteException
     *         when the link already exists
     * @throws com.dess.academic.exception.CoursePrerequisiteCycleException
     *         when the link would close a cycle
     */
    CoursePrerequisiteView add(AddCoursePrerequisiteCommand command);

    /**
     * @brief Removes one prerequisite link.
     *
     * @param courseId course that carries the requirement
     * @param requiredCourseId course that must be taken first
     * @throws com.dess.academic.exception.CoursePrerequisiteNotFoundException
     *         when the link does not exist
     */
    void remove(UUID courseId, UUID requiredCourseId);

    /**
     * @param courseId course that carries the requirements
     * @return the prerequisites of that course, sorted by required course code
     */
    List<CoursePrerequisiteView> listForCourse(UUID courseId);
}
