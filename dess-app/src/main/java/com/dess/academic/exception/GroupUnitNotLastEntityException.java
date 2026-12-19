package com.dess.academic.exception;

/**
 * Raised when a group would be attached to an organizational unit that has child units.
 * Groups attach to the last entities of the structure only (decision DEC-3).
 */
public class GroupUnitNotLastEntityException extends AcademicException
{
    private final String unitId;

    /**
     * @param unitId the refused unit
     */
    public GroupUnitNotLastEntityException(String unitId)
    {
        super("L'unité " + unitId + " a des sous-unités : rattachez le groupe à une unité sans enfant");
        this.unitId = unitId;
    }

    /**
     * @return the refused unit
     */
    public String getUnitId()
    {
        return unitId;
    }
}
