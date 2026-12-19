package com.dess.platform.web.view;

import java.util.Objects;

/** One exam session where the signed-in professor is an invigilator. */
public final class ProfessorExamRow
{
    private final String sessionId;
    private final String startsAt;
    private final String endsAt;
    private final String assessment;
    private final String course;
    private final String room;
    private final int candidateCount;
    private final Badge status;
    private final Badge publication;

    public ProfessorExamRow(String sessionId, String startsAt, String endsAt,
                            String assessment, String course, String room,
                            int candidateCount, Badge status, Badge publication)
    {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.candidateCount = candidateCount;
        this.status = Objects.requireNonNull(status, "status is required");
        this.publication = Objects.requireNonNull(publication, "publication is required");
    }

    public String getSessionId()
    {
        return sessionId;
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

    public String getCourse()
    {
        return course;
    }

    public String getRoom()
    {
        return room;
    }

    public int getCandidateCount()
    {
        return candidateCount;
    }

    public Badge getStatus()
    {
        return status;
    }

    public Badge getPublication()
    {
        return publication;
    }
}
