package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a prerequisite link does not exist. */
public class CoursePrerequisiteNotFoundException extends AcademicException
{
    public CoursePrerequisiteNotFoundException(UUID courseId, UUID requiredCourseId)
    {
        super("course prerequisite not found: " + courseId + " requires " + requiredCourseId);
    }
}
