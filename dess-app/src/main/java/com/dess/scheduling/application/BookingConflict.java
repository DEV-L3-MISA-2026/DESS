package com.dess.scheduling.application;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * @brief What a refused booking collided with, for a page to explain it.
 *
 * <p>The exception message stays an English sentence for the logs. This record carries the
 * facts so a page can write the sentence in the reader's language and name the teacher or
 * the class instead of showing an identifier.</p>
 *
 * @param kind which kind of resource is already taken
 * @param resourceId the room or group id, or the teacher's person id
 * @param resourceName the room code or the group name; empty for a teacher, whose name the
 *                     page looks up
 * @param startsAt start of the booking that holds the resource
 * @param endsAt end of the booking that holds the resource
 * @param ownerType what holds it, such as {@code SESSION} or {@code EXAM_SESSION}
 */
public record BookingConflict(Kind kind, String resourceId, String resourceName,
                              OffsetDateTime startsAt, OffsetDateTime endsAt, String ownerType)
{
    /** Resource kinds a teaching or exam session books. */
    public enum Kind
    {
        ROOM,
        TEACHER,
        STUDENT_GROUP
    }

    public BookingConflict
    {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(resourceId, "resourceId");
        resourceName = resourceName == null ? "" : resourceName;
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(endsAt, "endsAt");
        Objects.requireNonNull(ownerType, "ownerType");
    }
}
