package com.dess.platform.web.view;

import java.util.Objects;

/** One row on the exam-session management page. */
public final class ManagedSessionRow
{
    private final String id;
    private final String assessment;
    private final String startsAt;
    private final String endsAt;
    private final String room;
    private final int candidateCount;
    private final String invigilators;
    private final Badge booking;
    private final String createdBy;
    private final String cancelledLabel;
    private final boolean cancelled;
    private final String assessmentId;
    private final String course;
    private final String hierarchy;

    /**
     * @param id session id
     * @param assessment assessment title or unknown label
     * @param startsAt formatted UTC start
     * @param endsAt formatted UTC end
     * @param room room label
     * @param candidateCount linked candidates
     * @param invigilators comma-separated invigilator display names
     * @param createdBy the account that created the session with its UTC moment
     * @param cancelledLabel who cancelled the session and when, empty when active
     * @param cancelled whether the session was cancelled
     */
    public ManagedSessionRow(String id, String assessment, String startsAt, String endsAt,
                             String room, int candidateCount, String invigilators,
                             String createdBy, String cancelledLabel, boolean cancelled)
    {
        this(id, assessment, startsAt, endsAt, room, candidateCount, invigilators,
                createdBy, cancelledLabel, cancelled, "", "", "");
    }

    public ManagedSessionRow(String id, String assessment, String startsAt, String endsAt,
                             String room, int candidateCount, String invigilators,
                             String createdBy, String cancelledLabel, boolean cancelled,
                             String assessmentId, String course)
    {
        this(id, assessment, startsAt, endsAt, room, candidateCount, invigilators,
                createdBy, cancelledLabel, cancelled, assessmentId, course, "");
    }

    public ManagedSessionRow(String id, String assessment, String startsAt, String endsAt,
                             String room, int candidateCount, String invigilators,
                             String createdBy, String cancelledLabel, boolean cancelled,
                             String assessmentId, String course, String hierarchy)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.candidateCount = candidateCount;
        this.invigilators = Objects.requireNonNull(invigilators, "invigilators is required");
        this.booking = cancelled ? Badge.booking(false) : Badge.confirmed();
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy is required");
        this.cancelledLabel =
                Objects.requireNonNull(cancelledLabel, "cancelledLabel is required");
        this.cancelled = cancelled;
        this.assessmentId = assessmentId == null ? "" : assessmentId;
        this.course = course == null ? "" : course;
        this.hierarchy = hierarchy == null ? "" : hierarchy;
    }

    /** Mention, Niveau, Parcours label, empty when unknown. */
    public String getHierarchy()
    {
        return hierarchy;
    }

    public String getId()
    {
        return id;
    }

    public String getAssessment()
    {
        return assessment;
    }

    public String getStartsAt()
    {
        return startsAt;
    }

    public String getEndsAt()
    {
        return endsAt;
    }

    public String getRoom()
    {
        return room;
    }

    public int getCandidateCount()
    {
        return candidateCount;
    }

    public String getInvigilators()
    {
        return invigilators;
    }

    public boolean isCancelled()
    {
        return cancelled;
    }

    public Badge getBooking()
    {
        return booking;
    }

    public String getCreatedBy()
    {
        return createdBy;
    }

    public String getCancelledLabel()
    {
        return cancelledLabel;
    }

    public String getAssessmentId() { return assessmentId; }
    public String getCourse() { return course; }
}
