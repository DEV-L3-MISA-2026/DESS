package com.dess.academic.exception;

import java.util.UUID;

/** Levée lorsqu'une inscription identique existe déjà. */
public class DuplicateEnrollmentException extends AcademicException
{
    public DuplicateEnrollmentException(long studentId, UUID groupId, long periodId)
    {
        super("Student " + studentId + " is already enrolled in group " + groupId
                + " for period " + periodId);
    }

    public DuplicateEnrollmentException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
