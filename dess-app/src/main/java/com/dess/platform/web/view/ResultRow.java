package com.dess.platform.web.view;

import java.util.Objects;

/** One exam-session row with its result progress on the results page. */
public final class ResultRow
{
    private final String assessment;
    private final String startsAt;
    private final String endsAt;
    private final String room;
    private final int candidateCount;
    private final Badge result;
    private final String sessionId;
    private final boolean enterable;

    /**
     * @param startsAt formatted UTC start
     * @param endsAt formatted UTC end
     * @param room room label
     * @param candidateCount linked candidates
     * @param result result-progress badge
     * @param sessionId session id, used by the result-entry link
     * @param enterable whether the session still accepts result entry
     */
    public ResultRow(String startsAt, String endsAt, String room, int candidateCount,
                     Badge result, String sessionId, boolean enterable)
    {
        this("", startsAt, endsAt, room, candidateCount, result, sessionId, enterable);
    }

    /**
     * @param assessment title of the assessment the session belongs to
     * @param startsAt formatted UTC start
     * @param endsAt formatted UTC end
     * @param room room label
     * @param candidateCount linked candidates
     * @param result result-progress badge
     * @param sessionId session id, used by the result-entry link
     * @param enterable whether the session still accepts result entry
     */
    public ResultRow(String assessment, String startsAt, String endsAt, String room,
                     int candidateCount, Badge result, String sessionId, boolean enterable)
    {
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.candidateCount = candidateCount;
        this.result = Objects.requireNonNull(result, "result is required");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.enterable = enterable;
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

    public Badge getResult()
    {
        return result;
    }

    public String getSessionId()
    {
        return sessionId;
    }

    public boolean isEnterable()
    {
        return enterable;
    }
}
