package com.dess.academic.exception;

/**
 * Raised when an account limited to one unit (task PPL-4) acts on a group or a student outside
 * that unit and the units below it.
 */
public class OutsideUnitScopeException extends AcademicException
{
    /**
     * @param what what was refused, for the server log only
     */
    public OutsideUnitScopeException(String what)
    {
        super("Hors de la zone du compte : " + what);
    }
}
