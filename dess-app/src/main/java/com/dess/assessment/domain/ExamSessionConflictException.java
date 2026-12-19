package com.dess.assessment.domain;

import java.time.OffsetDateTime;

/**
 * @brief An exam session cannot be booked because a resource is already reserved.
 *
 * <p>The structured fields let the web layer explain the conflict in the
 * user's language, naming the person or room, the occupied local time
 * range and the kind of session that holds it.</p>
 */
public class ExamSessionConflictException extends RuntimeException
{
    private final String resourceLabel;
    private final OffsetDateTime conflictStartsAt;
    private final OffsetDateTime conflictEndsAt;
    private final String conflictOwnerType;

    public ExamSessionConflictException(String message)
    {
        this(message, null, null, null, null);
    }

    public ExamSessionConflictException(String message, String resourceLabel,
                                        OffsetDateTime conflictStartsAt,
                                        OffsetDateTime conflictEndsAt,
                                        String conflictOwnerType)
    {
        super(message);
        this.resourceLabel = resourceLabel;
        this.conflictStartsAt = conflictStartsAt;
        this.conflictEndsAt = conflictEndsAt;
        this.conflictOwnerType = conflictOwnerType;
    }

    public String resourceLabel() { return resourceLabel; }
    public OffsetDateTime conflictStartsAt() { return conflictStartsAt; }
    public OffsetDateTime conflictEndsAt() { return conflictEndsAt; }
    public String conflictOwnerType() { return conflictOwnerType; }
    public boolean hasConflictDetail()
    {
        return resourceLabel != null && conflictStartsAt != null && conflictEndsAt != null;
    }
}
