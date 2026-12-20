package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/** One marked presence: who, which session, status, when, by whom, how. */
public record AttendanceRecord(UUID sessionId, long personId,
                               AttendanceStatus status, OffsetDateTime markedAt,
                               String markedBy, Method method)
{
    public enum Method
    {
        QR,
        CODE,
        MANUAL
    }

    public AttendanceRecord
    {
        Objects.requireNonNull(sessionId, "sessionId is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(markedAt, "markedAt is required");
        Objects.requireNonNull(method, "method is required");
        if (markedBy == null || markedBy.isBlank())
        {
            throw new IllegalArgumentException("markedBy is required");
        }
        markedAt = markedAt.withOffsetSameInstant(ZoneOffset.UTC);
        markedBy = markedBy.trim();
    }

    public boolean isPresentOrLate()
    {
        return status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE;
    }
}
