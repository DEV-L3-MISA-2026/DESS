package com.dess.academic.application;

import java.util.List;
import java.util.UUID;

/** Read view of a course offering for other modules. */
public record CourseOfferingView(UUID id, UUID courseId, long academicPeriodId,
                                 List<UUID> groupIds)
{
    public CourseOfferingView
    {
        groupIds = groupIds == null ? List.of() : List.copyOf(groupIds);
    }
}
