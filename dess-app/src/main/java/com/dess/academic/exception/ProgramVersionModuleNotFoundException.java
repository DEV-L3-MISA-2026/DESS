package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a module is not attached to a program version. */
public class ProgramVersionModuleNotFoundException extends AcademicException {

    public ProgramVersionModuleNotFoundException(long programVersionId, UUID courseId) {
        super("Le cours " + courseId + " n'est pas un module de la version " + programVersionId);
    }
}
