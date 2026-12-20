package com.dess.academic.exception;

import java.util.UUID;

public class OfferingAlreadyHasTeacherException extends AcademicException
{
    public OfferingAlreadyHasTeacherException(UUID courseOfferingId, long currentTeacherPersonId,
                                              long refusedTeacherPersonId)
    {
        super("course offering " + courseOfferingId + " already has teacher "
                + currentTeacherPersonId + "; teacher " + refusedTeacherPersonId
                + " cannot be assigned to it");
    }
}
