package com.dess.academic.application;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * @brief Input of {@link TeachingSessionService#create(CreateTeachingSessionCommand)}.
 *
 * @param courseOfferingId offering taught by the session
 * @param roomId room the session reserves
 * @param startsAt inclusive start of the range
 * @param endsAt exclusive end of the range
 * @param createdBy account that creates the session
 */
public record CreateTeachingSessionCommand(UUID courseOfferingId, UUID roomId,
                                           OffsetDateTime startsAt, OffsetDateTime endsAt,
                                           String createdBy)
{
}
