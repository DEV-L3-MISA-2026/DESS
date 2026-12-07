package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a module is already attached to a program version. */
public class DuplicateProgramVersionModuleException extends AcademicException {

    public DuplicateProgramVersionModuleException(long programVersionId, UUID courseId) {
        super("Le cours " + courseId + " est déjà un module de la version " + programVersionId);
    }
}
