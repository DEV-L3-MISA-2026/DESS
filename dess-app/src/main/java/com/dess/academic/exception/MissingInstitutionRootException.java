package com.dess.academic.exception;

/** Levée lorsque l'institution n'a aucune unité racine où rattacher une période. */
public class MissingInstitutionRootException extends AcademicException
{
    public MissingInstitutionRootException()
    {
        super("La structure de l'institution n'a aucune unité racine.");
    }

    public MissingInstitutionRootException(Throwable cause)
    {
        super("La structure de l'institution n'est pas disponible.", cause);
    }
}
