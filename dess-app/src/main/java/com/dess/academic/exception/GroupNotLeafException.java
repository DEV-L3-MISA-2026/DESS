package com.dess.academic.exception;

/**
 * Raised when a student would be enrolled in a group that has child groups. A student's class
 * is a leaf group (decision DEC-3), so enrollment goes to one of the children.
 */
public class GroupNotLeafException extends InvalidEnrollmentException
{
    /**
     * @param groupName name of the refused group
     */
    public GroupNotLeafException(String groupName)
    {
        super("Le groupe " + groupName + " a des sous-groupes : inscrivez l'étudiant dans l'un d'eux");
    }
}
