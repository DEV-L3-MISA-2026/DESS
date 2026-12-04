package com.dess.academic.application;

import java.util.List;
import java.util.UUID;

/**
 * @brief Input of {@link CourseOfferingService#create(CreateCourseOfferingCommand)}.
 *
 * @param courseId course delivered by the offering
 * @param academicPeriodId period that owns the groups
 * @param groupIds the groups that attend the course, at least one
 */
public record CreateCourseOfferingCommand(UUID courseId, long academicPeriodId,
                                          List<UUID> groupIds)
{
}
