package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One active session with its eligible students, for the link-candidates section. */
public final class CandidateLinkGroup
{
    private final String sessionId;
    private final String sessionLabel;
    private final List<Option> candidates;

    /**
     * @param sessionId session id
     * @param sessionLabel readable session description
     * @param candidates eligible students, as checkbox options
     */
    public CandidateLinkGroup(String sessionId, String sessionLabel,
                              List<Option> candidates)
    {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.sessionLabel = Objects.requireNonNull(sessionLabel, "sessionLabel is required");
        this.candidates = List.copyOf(candidates);
    }

    public String getSessionId()
    {
        return sessionId;
    }

    public String getSessionLabel()
    {
        return sessionLabel;
    }

    public List<Option> getCandidates()
    {
        return candidates;
    }
}
