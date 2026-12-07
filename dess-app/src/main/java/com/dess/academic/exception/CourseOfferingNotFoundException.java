package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a course offering does not exist. */
public class CourseOfferingNotFoundException extends AcademicException
{
    public CourseOfferingNotFoundException(UUID id)
    {
        super("course offering not found: " + id);
    }
}
