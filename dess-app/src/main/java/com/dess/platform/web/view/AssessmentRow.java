package com.dess.platform.web.view;

import java.util.Objects;

/** One assessment definition row on the assessments page. */
public final class AssessmentRow
{
    private final String title;
    private final String course;
    private final String type;
    private final String maximumScore;
    private final String duration;
    private final Badge status;
    private final String createdAt;

    /**
     * @param title assessment title
     * @param course course label, or an explicit unknown label
     * @param type assessment type label
     * @param maximumScore highest score, as plain text
     * @param duration duration label, for example {@code 90 min}
     * @param active whether the assessment still accepts new results
     * @param createdAt creation time, formatted for display
     */
    public AssessmentRow(String title, String course, String type, String maximumScore,
                         String duration, boolean active, String createdAt)
    {
        this.title = Objects.requireNonNull(title, "title is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.maximumScore = Objects.requireNonNull(maximumScore,
                "maximumScore is required");
        this.duration = Objects.requireNonNull(duration, "duration is required");
        this.status = Badge.active(active);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public String getTitle()
    {
        return title;
    }

    public String getCourse()
    {
        return course;
    }

    public String getType()
    {
        return type;
    }

    public String getMaximumScore()
    {
        return maximumScore;
    }

    public String getDuration()
    {
        return duration;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getCreatedAt()
    {
        return createdAt;
    }
}
