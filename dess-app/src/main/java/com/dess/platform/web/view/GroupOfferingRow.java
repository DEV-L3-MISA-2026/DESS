package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** One course offering shown on the group academic page. */
public final class GroupOfferingRow
{
    private final UUID id;
    private final String courseCode;
    private final String courseTitle;
    private final List<GroupOfferTeacherRow> teachers;
    private final int sessionCount;

    public GroupOfferingRow(UUID id, String courseCode, String courseTitle,
                            List<GroupOfferTeacherRow> teachers, int sessionCount)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.courseCode = Objects.requireNonNull(courseCode, "courseCode is required");
        this.courseTitle = Objects.requireNonNull(courseTitle, "courseTitle is required");
        this.teachers = List.copyOf(teachers);
        this.sessionCount = sessionCount;
    }

    public UUID getId()
    {
        return id;
    }

    public String getCourseCode()
    {
        return courseCode;
    }

    public String getCourseTitle()
    {
        return courseTitle;
    }

    public List<GroupOfferTeacherRow> getTeachers()
    {
        return teachers;
    }

    public int getSessionCount()
    {
        return sessionCount;
    }
}
