package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a teaching session does not exist. */
public class TeachingSessionNotFoundException extends AcademicException
{
    public TeachingSessionNotFoundException(UUID id)
    {
        super("teaching session not found: " + id);
    }

    public TeachingSessionNotFoundException(String message)
    {
        super(message);
    }
}
