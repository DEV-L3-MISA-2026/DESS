package com.dess.academic.application;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

/**
 * @brief Input of {@link TeachingPatternService#create(CreateTeachingPatternCommand)}.
 *
 * @param courseOfferingId offering taught by the pattern
 * @param roomId room that each occurrence reserves
 * @param dayOfWeek weekday of every occurrence
 * @param startTime inclusive start of the daily range
 * @param endTime exclusive end of the daily range
 * @param createdBy account that creates the pattern
 */
public record CreateTeachingPatternCommand(UUID courseOfferingId, UUID roomId,
                                           DayOfWeek dayOfWeek, LocalTime startTime,
                                           LocalTime endTime, String createdBy)
{
}
