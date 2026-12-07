package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a course already requires the same course. */
public class DuplicateCoursePrerequisiteException extends AcademicException
{
    public DuplicateCoursePrerequisiteException(UUID courseId, UUID requiredCourseId)
    {
        super("course " + courseId + " already requires course " + requiredCourseId);
    }
}
