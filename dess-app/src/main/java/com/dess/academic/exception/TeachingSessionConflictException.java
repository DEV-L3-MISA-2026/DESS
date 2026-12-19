package com.dess.academic.exception;

import com.dess.scheduling.application.BookingConflict;

import java.util.Optional;

/** Thrown when a teaching session cannot be created or cancelled. */
public class TeachingSessionConflictException extends AcademicException
{
    private final transient BookingConflict conflict;

    public TeachingSessionConflictException(String message)
    {
        this(message, null);
    }

    /**
     * @param message English sentence for the logs
     * @param conflict the room, teacher or class already taken, or null
     */
    public TeachingSessionConflictException(String message, BookingConflict conflict)
    {
        super(message);
        this.conflict = conflict;
    }

    /** @return the resource already taken, when the refusal comes from a booking */
    public Optional<BookingConflict> conflict()
    {
        return Optional.ofNullable(conflict);
    }
}
