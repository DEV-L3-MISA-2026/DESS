package com.dess.academic.domain;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * @brief The link between one course offering and one teacher.
 *
 * <p>A teacher is a Person from the people module, identified by its numeric
 * id. The same teacher cannot be assigned twice to the same offering; the
 * database also enforces that rule.</p>
 */
public record TeachingAssignment(
        UUID id,
        UUID courseOfferingId,
        long teacherPersonId,
        Instant assignedAt)
{
    public TeachingAssignment
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(courseOfferingId, "courseOfferingId is required");
        if (teacherPersonId <= 0)
        {
            throw new IllegalArgumentException("teacherPersonId must be positive");
        }
        Objects.requireNonNull(assignedAt, "assignedAt is required");
    }

    /**
     * @param courseOfferingId offering that the teacher delivers
     * @param teacherPersonId numeric Person id with a teacher profile
     * @return a new assignment stamped now in UTC
     */
    public static TeachingAssignment create(UUID courseOfferingId, long teacherPersonId)
    {
        return new TeachingAssignment(UUID.randomUUID(), courseOfferingId, teacherPersonId,
                Instant.now());
    }
}
