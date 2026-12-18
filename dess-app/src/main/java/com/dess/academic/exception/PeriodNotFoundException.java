package com.dess.academic.exception;

/** Levée lorsqu'une période académique choisie n'existe pas. */
public class PeriodNotFoundException extends AcademicException
{
    private final long periodId;

    public PeriodNotFoundException(long periodId)
    {
        super("Période académique introuvable : " + periodId);
        this.periodId = periodId;
    }

    /** @return l'identifiant de période demandé */
    public long periodId()
    {
        return periodId;
    }
}
