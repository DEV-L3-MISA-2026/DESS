package com.dess.people.exception;

/**
 * Raised when a student row cannot be stored for a technical reason.
 *
 * <p>It deliberately does not extend {@link PeopleException}: a storage
 * failure is not a validation error and must not be shown as one.</p>
 */
public class StudentPersistenceException extends RuntimeException
{
    public StudentPersistenceException(Throwable cause)
    {
        super("The student record could not be saved", cause);
    }
}
