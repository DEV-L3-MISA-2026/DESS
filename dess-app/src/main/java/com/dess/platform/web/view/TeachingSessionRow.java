package com.dess.platform.web.view;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.dess.platform.web.Web;

/** One teaching session row on the offering detail page. */
public final class TeachingSessionRow
{
    private final UUID id;
    private final OffsetDateTime startsAt;
    private final OffsetDateTime endsAt;
    private final UUID roomId;
    private final String roomLabel;
    private final boolean cancelled;
    private final String cancelledBy;

    public TeachingSessionRow(UUID id, OffsetDateTime startsAt, OffsetDateTime endsAt,
                              UUID roomId, String roomLabel, boolean cancelled,
                              String cancelledBy)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.roomId = Objects.requireNonNull(roomId, "roomId is required");
        this.roomLabel = Objects.requireNonNull(roomLabel, "roomLabel is required");
        this.cancelled = cancelled;
        this.cancelledBy = cancelledBy;
    }

    public UUID getId() { return id; }
    public String getStartsAt() { return Web.moment(startsAt); }
    public String getEndsAt() { return Web.moment(endsAt); }
    public UUID getRoomId() { return roomId; }
    public String getRoomLabel() { return roomLabel; }
    public boolean isCancelled() { return cancelled; }
    public String getCancelledBy() { return cancelledBy; }
}
