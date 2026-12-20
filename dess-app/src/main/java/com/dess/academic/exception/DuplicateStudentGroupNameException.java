package com.dess.academic.exception;

/**
 * Levée lorsqu'un groupe porte déjà ce nom dans la même période académique.
 *
 * <p>La comparaison ignore les espaces aux extrémités et la casse.</p>
 */
public class DuplicateStudentGroupNameException extends AcademicException
{
    public DuplicateStudentGroupNameException(String name, long periodId)
    {
        super("Un groupe nommé '" + name + "' existe déjà pour la période '" + periodId + "'");
    }
}
