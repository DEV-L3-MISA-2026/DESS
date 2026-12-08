package com.dess.academic.exception;

/** Exception levée lorsqu'une version ne peut pas être supprimée. */
public class ProgramVersionDeleteException extends AcademicException {
    public ProgramVersionDeleteException(String message) {
        super(message);
    }
}
