package com.dess.academic.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.CoursePrerequisite;

/**
 * @brief Persistence port for the prerequisite graph.
 */
public interface CoursePrerequisiteRepository
{
    /**
     * @param prerequisite edge to insert or replace
     * @return the stored edge
     */
    CoursePrerequisite save(CoursePrerequisite prerequisite);

    /**
     * @param courseId course that carries the requirement
     * @param requiredCourseId course that must be taken first
     * @return the stored edge, or an empty result
     */
    Optional<CoursePrerequisite> find(UUID courseId, UUID requiredCourseId);

    /**
     * @param courseId course that carries the requirements
     * @return the edges of that course
     */
    List<CoursePrerequisite> findByCourse(UUID courseId);

    /**
     * @return every edge, used to detect a cycle before an insert
     */
    List<CoursePrerequisite> findAll();

    /**
     * @param prerequisite edge to remove
     */
    void delete(CoursePrerequisite prerequisite);
}
