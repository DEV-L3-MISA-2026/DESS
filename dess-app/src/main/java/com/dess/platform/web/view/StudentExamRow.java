package com.dess.platform.web.view;

import java.util.Objects;

/** One exam session where the signed-in student is a candidate. */
public final class StudentExamRow
{
    private final String startsAt;
    private final String endsAt;
    private final String assessment;
    private final String type;
    private final String course;
    private final String room;
    private final String seat;
    private final Badge status;
    private final String sessionId;

    /**
     * @param startsAt formatted Madagascar local start
     * @param endsAt formatted Madagascar local end
     * @param assessment assessment title
     * @param type assessment type label
     * @param course course code and title
     * @param room room label
     * @param seat own seat label, or the not assigned yet label
     * @param status confirmed or cancelled badge
     */
    public StudentExamRow(String startsAt, String endsAt, String assessment, String type,
                          String course, String room, String seat, Badge status)
    {
        this(startsAt, endsAt, assessment, type, course, room, seat, status, "");
    }

    public StudentExamRow(String startsAt, String endsAt, String assessment, String type,
                          String course, String room, String seat, Badge status,
                          String sessionId)
    {
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.seat = Objects.requireNonNull(seat, "seat is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.sessionId = sessionId == null ? "" : sessionId;
    }

    public String getStartsAt()
    {
        return startsAt;
    }

    public String getEndsAt()
    {
        return endsAt;
    }

    public String getAssessment()
    {
        return assessment;
    }

    public String getType()
    {
        return type;
    }

    public String getCourse()
    {
        return course;
    }

    public String getRoom()
    {
        return room;
    }

    public String getSeat()
    {
        return seat;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getSessionId()
    {
        return sessionId;
    }
}
