package com.dess.academic.exception;

import java.util.UUID;

/**
 * Thrown when a course offering already exists for the same course, in the
 * same period, for one of the same student groups. The same course may be
 * offered to another group, or in another period.
 */
public class DuplicateCourseOfferingException extends AcademicException
{
    public DuplicateCourseOfferingException(UUID courseId, long academicPeriodId, UUID groupId)
    {
        super("course " + courseId + " already has an offering in period "
                + academicPeriodId + " for group " + groupId);
    }
}
