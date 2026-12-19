package com.dess.academic.application.spi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dess.academic.domain.TeachingAssignment;

/**
 * @brief Persistence port for the teachers of a course offering.
 */
public interface TeachingAssignmentRepository
{
    /**
     * @param assignment assignment to insert
     * @return the stored assignment
     */
    TeachingAssignment save(TeachingAssignment assignment);

    /**
     * @param courseOfferingId offering id
     * @param teacherPersonId numeric Person id
     * @return the stored assignment, or an empty result
     */
    Optional<TeachingAssignment> findByOfferingAndTeacher(UUID courseOfferingId,
                                                          long teacherPersonId);

    /**
     * @param courseOfferingId offering id
     * @return the teachers of the offering, in assignment order
     */
    List<TeachingAssignment> findByOffering(UUID courseOfferingId);

    /**
     * @param teacherPersonId numeric Person id
     * @return the assignments of the teacher, in assignment order
     */
    default List<TeachingAssignment> findByTeacher(long teacherPersonId)
    {
        return List.of();
    }

    /**
     * @param assignment assignment to remove
     */
    void delete(TeachingAssignment assignment);
}
