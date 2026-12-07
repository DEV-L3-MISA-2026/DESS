package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a teacher is not assigned to a course offering. */
public class TeachingAssignmentNotFoundException extends AcademicException
{
    public TeachingAssignmentNotFoundException(UUID courseOfferingId, long teacherPersonId)
    {
        super("teacher " + teacherPersonId + " is not assigned to course offering "
                + courseOfferingId);
    }
}
