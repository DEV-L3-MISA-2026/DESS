package com.dess.academic.exception;

/** Thrown when a teaching session cannot be created or cancelled. */
public class TeachingSessionConflictException extends AcademicException
{
    public TeachingSessionConflictException(String message)
    {
        super(message);
    }
}
