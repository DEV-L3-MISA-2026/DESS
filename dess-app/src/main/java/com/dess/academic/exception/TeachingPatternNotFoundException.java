package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a teaching pattern does not exist. */
public class TeachingPatternNotFoundException extends AcademicException
{
    public TeachingPatternNotFoundException(UUID id)
    {
        super("teaching pattern not found: " + id);
    }
}
