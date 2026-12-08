package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamSessionsViewTest
{
    @Test
    void countLabelShowsVisibleAndTotalSessions()
    {
        ExamSessionsView view = view("", List.of());

        assertEquals("0 of 2 sessions shown.", view.getCountLabel());
    }

    @Test
    void anEmptyFirstVisitExplainsHowToSchedule()
    {
        ExamSessionsView view = view("", List.of());

        assertEquals("No exam session yet.", view.getSessionsEmpty().getTitle());
        assertEquals("", view.getSessionsEmpty().getActionLabel());
    }

    @Test
    void aSearchWithNoMatchOffersToClearIt()
    {
        ExamSessionsView view = view("abc", List.of());

        assertEquals("No session matches this id.", view.getSessionsEmpty().getTitle());
        assertEquals("Clear search", view.getSessionsEmpty().getActionLabel());
        assertEquals("/app/exam-sessions", view.getSessionsEmpty().getActionHref());
    }

    @Test
    void optionsKeepTheirSelection()
    {
        ExamSessionsView view = new ExamSessionsView(List.of(),
                List.of(Option.of("s-1", "2026-11-21 10:00 - B202", true)),
                "", true,
                Map.of("sessionId", "s-1"), Map.of(), Map.of(),
                Map.of("sessionId", "s-1"), Map.of(),
                List.of(Option.of("9200001", "Hery Rakoto (9200001)", true)),
                List.of(Option.of("9200002", "Miora Ranaivo (9200002)")));

        assertEquals("selected", view.getSelectableSessions().get(0).getSelectedAttribute());
        assertEquals("selected", view.getTeacherOptions().get(0).getSelectedAttribute());
        assertEquals("", view.getStudentOptions().get(0).getSelectedAttribute());
        assertTrue(view.getChrome().writable());
    }

    @Test
    void submittedCandidatesAreKeptAfterAnError()
    {
        ExamSessionsView view = new ExamSessionsView(List.of(), List.of(),
                "", true, Map.of(), Map.of(), Map.of(),
                Map.of("sessionId", "s-1", "candidates", "9200002"), Map.of(),
                List.of(), List.of());

        assertEquals("s-1", view.getCandidatesForm().get("sessionId"));
        assertEquals("9200002", view.getCandidatesForm().get("candidates"));
    }

    @Test
    void noCandidateErrorByDefault()
    {
        ExamSessionsView view = view("", List.of());

        assertTrue(view.getCandidatesErrors().isEmpty());
    }

    private static ExamSessionsView view(String query, List<ManagedSessionRow> sessions)
    {
        return new ExamSessionsView(sessions,
                List.of(Option.of("s-1", "2026-11-21 10:00 - B202"),
                        Option.of("s-2", "2026-11-22 10:00 - B203")),
                query, true,
                Map.of(), Map.of(), Map.of(),
                Map.of(), Map.of(),
                List.of(), List.of());
    }
}
