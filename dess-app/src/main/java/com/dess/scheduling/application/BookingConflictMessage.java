package com.dess.scheduling.application;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * The one sentence teaching and exam sessions use to explain a booking
 * conflict.
 *
 * <p>A conflict names the resource, the occupied range in Madagascar local time and the
 * owner of the conflicting booking. Both callers build their message
 * here so the wording cannot drift between the two modules.</p>
 */
public final class BookingConflictMessage
{
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BookingConflictMessage()
    {
    }

    /**
     * @param roomCode code of the conflicting room, or null when the
     *                 caller only holds the room id
     * @return the shared resource label for a room
     */
    public static String roomLabel(String roomCode)
    {
        return roomCode == null || roomCode.isBlank() ? "the room" : "room " + roomCode;
    }

    /** @return the shared resource label for a teacher (person) */
    public static String teacherLabel(long personId)
    {
        return "teacher " + personId;
    }

    /** @return the shared resource label for a student group */
    public static String studentGroupLabel(String groupCode)
    {
        return "student group " + groupCode;
    }

    /**
     * @return the shared sentence: resource, occupied range in Madagascar local time and the
     *         owner of the conflicting booking
     */
    public static String describe(String resourceLabel, OffsetDateTime startsAt,
                                  OffsetDateTime endsAt, String ownerType)
    {
        Objects.requireNonNull(resourceLabel, "resourceLabel");
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(endsAt, "endsAt");
        Objects.requireNonNull(ownerType, "ownerType");
        return resourceLabel + " is already booked from " + moment(startsAt)
                + " to " + moment(endsAt) + " Madagascar local time by " + ownerType + ".";
    }

    private static String moment(OffsetDateTime value)
    {
        return MOMENT.format(value.atZoneSameInstant(ZoneId.of("Indian/Antananarivo")));
    }
}
