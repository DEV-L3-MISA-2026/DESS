package com.dess.academic.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief A recurring weekly class of one course offering.
 *
 * <p>The pattern states the weekday, the room and the daily time range. It
 * carries no date: the application unfolds it into dated teaching sessions for
 * a term. The occurrence start and end are half-open and stored in UTC, like a
 * teaching session.</p>
 */
public record TeachingPattern
(
        UUID id,
        UUID courseOfferingId,
        UUID roomId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        String createdBy,
        OffsetDateTime createdAt
)
{
    public TeachingPattern
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(courseOfferingId, "courseOfferingId is required");
        Objects.requireNonNull(roomId, "roomId is required");
        Objects.requireNonNull(dayOfWeek, "dayOfWeek is required");
        Objects.requireNonNull(startTime, "startTime is required");
        Objects.requireNonNull(endTime, "endTime is required");




       
        
        if (!startTime.isBefore(endTime))
        {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        if (createdBy == null || createdBy.isBlank())
        {
            throw new IllegalArgumentException("createdBy is required");
        }
        if (createdBy.length() > 200)
        {
            throw new IllegalArgumentException("createdBy must contain at most 200 characters");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
        createdBy = createdBy.trim();
        createdAt = createdAt.withOffsetSameInstant(ZoneOffset.UTC);
    }

    /**
     * @param courseOfferingId offering taught by the pattern
     * @param roomId room that each occurrence reserves
     * @param dayOfWeek weekday of every occurrence
     * @param startTime inclusive start of the daily range
     * @param endTime exclusive end of the daily range
     * @param createdBy account that creates the pattern
     * @return a new pattern stamped now in UTC
     */
    public static TeachingPattern create(UUID courseOfferingId, UUID roomId,
                                         DayOfWeek dayOfWeek, LocalTime startTime,
                                         LocalTime endTime, String createdBy)
    {
        return new TeachingPattern(UUID.randomUUID(), courseOfferingId, roomId,
                dayOfWeek, startTime, endTime, createdBy,
                OffsetDateTime.now(ZoneOffset.UTC));
    }

    /**
     * @param date a candidate calendar date
     * @return true when the date falls on the pattern weekday
     */
    public boolean occursOn(LocalDate date)
    {
        Objects.requireNonNull(date, "date is required");
        return date.getDayOfWeek() == dayOfWeek;
    }

    /**
     * @param date date on which the pattern occurs
     * @return inclusive UTC start of that occurrence
     */
    public OffsetDateTime startsAtOn(LocalDate date)
    {
        requireOccurrence(date);
        return date.atTime(startTime).atOffset(ZoneOffset.UTC);
    }

    /**
     * @param date date on which the pattern occurs
     * @return exclusive UTC end of that occurrence
     */
    public OffsetDateTime endsAtOn(LocalDate date)
    {
        requireOccurrence(date);
        return date.atTime(endTime).atOffset(ZoneOffset.UTC);
    }

    private void requireOccurrence(LocalDate date)
    {
        Objects.requireNonNull(date, "date is required");
        if (!occursOn(date))
        {
            throw new IllegalArgumentException(
                    "the pattern does not occur on " + date + " (" + dayOfWeek + ")");
        }
    }
}
