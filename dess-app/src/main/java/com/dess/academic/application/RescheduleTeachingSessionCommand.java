package com.dess.academic.application;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * @brief Input of {@link TeachingSessionService#reschedule(RescheduleTeachingSessionCommand)}.
 *
 * @param sessionId session to move
 * @param roomId new room the session reserves
 * @param startsAt inclusive start of the new range
 * @param endsAt exclusive end of the new range
 */
public record RescheduleTeachingSessionCommand(UUID sessionId, UUID roomId,
                                               OffsetDateTime startsAt,
                                               OffsetDateTime endsAt)
{
}
