package com.dess.academic.application;

import java.util.List;
import java.util.UUID;

import com.dess.academic.domain.TeachingAssignment;

/**
 * @brief Teachers of a course offering.
 *
 * <p>A teacher is a Person with a teacher profile. The same teacher is assigned
 * at most once to an offering.</p>
 */
public interface TeachingAssignmentService
{
    /**
     * @brief Assigns a teacher to an offering and stores the link.
     * @param courseOfferingId offering id
     * @param teacherPersonId numeric Person id of a professor
     * @return the stored assignment
     * @throws com.dess.academic.exception.CourseOfferingNotFoundException when the offering
     *         does not exist
     * @throws com.dess.academic.exception.DuplicateTeachingAssignmentException when the
     *         teacher is already assigned
     * @throws IllegalArgumentException when the person is unknown or has no teacher profile
     */
    TeachingAssignment assign(UUID courseOfferingId, long teacherPersonId);

    /**
     * @brief Removes one assignment.
     * @param courseOfferingId offering id
     * @param teacherPersonId numeric Person id
     * @throws com.dess.academic.exception.TeachingAssignmentNotFoundException when the
     *         teacher is not assigned to the offering
     */
    void remove(UUID courseOfferingId, long teacherPersonId);

    /**
     * @param courseOfferingId offering id
     * @return the stored assignments of the offering
     */
    List<TeachingAssignment> findByOffering(UUID courseOfferingId);

    /**
     * @param teacherPersonId numeric Person id of a professor
     * @return every offering the professor teaches, co-teaching included
     */
    default List<TeachingAssignment> findByTeacher(long teacherPersonId)
    {
        return List.of();
    }
}
