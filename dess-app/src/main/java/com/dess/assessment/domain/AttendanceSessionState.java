package com.dess.assessment.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

/**
 * Attendance settings of one session: placement mode and roll call
 * closure. A session without a stored state defaults to assigned
 * seats and an open roll call.
 */
public record AttendanceSessionState(UUID sessionId, PlacementMode placementMode,
                                     OffsetDateTime closedAt, String closedBy)
{
    public AttendanceSessionState
    {
        Objects.requireNonNull(sessionId, "sessionId is required");
        placementMode = placementMode == null ? PlacementMode.ASSIGNED : placementMode;
        if (closedAt != null)
        {
            closedAt = closedAt.withOffsetSameInstant(ZoneOffset.UTC);
        }
        if (closedBy != null)
        {
            closedBy = closedBy.trim();
        }
    }

    public static AttendanceSessionState defaults(UUID sessionId)
    {
        return new AttendanceSessionState(sessionId, PlacementMode.ASSIGNED, null, null);
    }

    public boolean isClosed()
    {
        return closedAt != null;
    }

    public AttendanceSessionState withPlacementMode(PlacementMode mode)
    {
        return new AttendanceSessionState(sessionId, mode, closedAt, closedBy);
    }

    public AttendanceSessionState closed(String actor, OffsetDateTime at)
    {
        return new AttendanceSessionState(sessionId, placementMode, at, actor);
    }
}
