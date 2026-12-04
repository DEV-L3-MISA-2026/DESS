package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a teacher is assigned twice to the same course offering. */
public class DuplicateTeachingAssignmentException extends AcademicException
{
    public DuplicateTeachingAssignmentException(UUID courseOfferingId, long teacherPersonId)
    {
        super("teacher " + teacherPersonId + " is already assigned to course offering "
                + courseOfferingId);
    }
}
