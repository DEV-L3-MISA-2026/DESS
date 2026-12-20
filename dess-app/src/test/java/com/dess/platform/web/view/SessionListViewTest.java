package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionListViewTest
{
    @Test
    void countLabelShowsVisibleAndTotalSessions()
    {
        SessionListView view = view("", List.of(), 2);

        assertEquals("0 of 2 sessions shown.", view.getCountLabel());
    }

    @Test
    void anEmptyFirstVisitExplainsHowToSchedule()
    {
        SessionListView view = view("", List.of(), 0);

        assertEquals("No exam session yet.", view.getSessionsEmpty().getTitle());
        assertEquals("Schedule a session", view.getSessionsEmpty().getActionLabel());
    }

    @Test
    void aSearchWithNoMatchOffersToClearIt()
    {
        SessionListView view = view("abc", List.of(), 2);

        assertEquals("No session matches these criteria.", view.getSessionsEmpty().getTitle());
        assertEquals("Clear search", view.getSessionsEmpty().getActionLabel());
        assertEquals("/app/exam-sessions/sessions",
                view.getSessionsEmpty().getActionHref());
    }

    @Test
    void noCancelErrorByDefault()
    {
        SessionListView view = view("", List.of(), 0);

        assertTrue(view.getCancelErrors().isEmpty());
    }

    private static SessionListView view(String query, List<ManagedSessionRow> sessions,
                                        int total)
    {
        return new SessionListView(sessions, query, true, Map.of(), total);
    }
}
