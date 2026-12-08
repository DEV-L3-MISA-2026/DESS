package com.dess.academic.exception;

/** Exception levée lorsqu'un curriculum est modifié hors du statut DRAFT. */
public class ProgramVersionNotEditableException extends AcademicException {
    public ProgramVersionNotEditableException(long versionId, String status) {
        super("La version " + versionId + " ne peut être modifiée dans le statut " + status
                + " ; seule une version DRAFT est modifiable");
    }
}
