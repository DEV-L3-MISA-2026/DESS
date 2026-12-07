package com.dess.platform.web.view;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** One course offering row on the offerings page. */
public final class CourseOfferingRow
{
    private final UUID id;
    private final String courseCode;
    private final String courseTitle;
    private final long academicPeriodId;
    private final int groupCount;
    private final int sessionCount;

    public CourseOfferingRow(UUID id, String courseCode, String courseTitle,
                             long academicPeriodId, int groupCount, int sessionCount)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.courseCode = Objects.requireNonNull(courseCode, "courseCode is required");
        this.courseTitle = Objects.requireNonNull(courseTitle, "courseTitle is required");
        this.academicPeriodId = academicPeriodId;
        this.groupCount = groupCount;
        this.sessionCount = sessionCount;
    }

    public UUID getId() { return id; }
    public String getCourseCode() { return courseCode; }
    public String getCourseTitle() { return courseTitle; }
    public long getAcademicPeriodId() { return academicPeriodId; }
    public int getGroupCount() { return groupCount; }
    public int getSessionCount() { return sessionCount; }
}
