package com.dess.platform.web.view;

import java.util.Objects;

/** One recorded result of the signed-in student. */
public final class StudentResultRow
{
    private final String assessment;
    private final String course;
    private final String type;
    private final String score;
    private final Badge status;
    private final String validity;
    private final String updatedAt;

    /**
     * @param assessment assessment title
     * @param course course code and title
     * @param type assessment type label
     * @param score formatted score out of the maximum, or a no-score label
     * @param status result status badge
     * @param updatedAt formatted UTC update time
     */
    public StudentResultRow(String assessment, String course, String type, String score,
                            Badge status, String validity, String updatedAt)
    {
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.score = Objects.requireNonNull(score, "score is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.validity = Objects.requireNonNull(validity, "validity is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
    }

    public String getAssessment()
    {
        return assessment;
    }

    public String getCourse()
    {
        return course;
    }

    public String getType()
    {
        return type;
    }

    public String getScore()
    {
        return score;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getValidity()
    {
        return validity;
    }

    public String getUpdatedAt()
    {
        return updatedAt;
    }
}
