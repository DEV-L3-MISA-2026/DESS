package com.dess.academic.exception;

import java.util.UUID;

/** Thrown when a student tries to leave a group they have already left. */
public class AlreadyLeftEnrollmentException extends AcademicException {

    public AlreadyLeftEnrollmentException(UUID enrollmentId) {
        super("L'étudiant a déjà quitté le groupe : " + enrollmentId);
    }
}
