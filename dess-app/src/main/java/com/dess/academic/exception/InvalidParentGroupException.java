package com.dess.academic.exception;

import java.util.UUID;

/**
 * Raised when the parent chosen for a new group cannot hold it.
 */
public class InvalidParentGroupException extends AcademicException
{
    /** Why the parent was refused. */
    public enum Reason
    {
        /** No group has this id. */
        NOT_FOUND,
        /** The parent belongs to another academic period. */
        OTHER_PERIOD,
        /** Students are enrolled in the parent: it is their class and must stay a leaf. */
        HAS_MEMBERS
    }

    private final Reason reason;

    /**
     * @param parentId refused parent
     * @param reason   why it was refused
     */
    public InvalidParentGroupException(UUID parentId, Reason reason)
    {
        super("Groupe parent refusé (" + reason + ") : " + parentId);
        this.reason = reason;
    }

    /**
     * @return why the parent was refused
     */
    public Reason getReason()
    {
        return reason;
    }
}
