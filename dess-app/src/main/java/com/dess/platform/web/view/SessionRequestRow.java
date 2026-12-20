package com.dess.platform.web.view;

/** One professor session request, shown to the professor and to administrators. */
public final class SessionRequestRow
{
    private final String id;
    private final String professor;
    private final String course;
    private final String assessment;
    private final String hierarchy;
    private final String room;
    private final String startsAt;
    private final String endsAt;
    private final int candidateCount;
    private final String candidates;
    private final String invigilators;
    private final Badge status;
    private final String reason;
    private final String createdSessionId;
    private final boolean pending;

    public SessionRequestRow(String id, String professor, String course, String assessment,
                             String hierarchy, String room, String startsAt, String endsAt,
                             int candidateCount, String candidates, String invigilators,
                             Badge status, String reason, String createdSessionId,
                             boolean pending)
    {
        this.id = id;
        this.professor = professor;
        this.course = course;
        this.assessment = assessment;
        this.hierarchy = hierarchy;
        this.room = room;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.candidateCount = candidateCount;
        this.candidates = candidates;
        this.invigilators = invigilators;
        this.status = status;
        this.reason = reason == null ? "" : reason;
        this.createdSessionId = createdSessionId == null ? "" : createdSessionId;
        this.pending = pending;
    }

    public String getId() { return id; }
    public String getProfessor() { return professor; }
    public String getCourse() { return course; }
    public String getAssessment() { return assessment; }
    public String getHierarchy() { return hierarchy; }
    public String getRoom() { return room; }
    public String getStartsAt() { return startsAt; }
    public String getEndsAt() { return endsAt; }
    public int getCandidateCount() { return candidateCount; }
    public String getCandidates() { return candidates; }
    public String getInvigilators() { return invigilators; }
    public Badge getStatus() { return status; }
    public String getReason() { return reason; }
    public String getCreatedSessionId() { return createdSessionId; }
    public boolean isPending() { return pending; }
}
