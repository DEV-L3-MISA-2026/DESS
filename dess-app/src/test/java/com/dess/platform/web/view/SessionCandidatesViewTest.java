package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SessionCandidatesViewTest
{
    @Test
    void eligibleStudentsAreListedWithTheirLinkState()
    {
        SessionCandidatesView view = new SessionCandidatesView(
                new CandidateLinkGroup("s-1", "Examen 1 - 2026-12-10",
                        List.of(Option.of("9200002", "Miora Ranaivo (9200002)", true),
                                Option.of("9200003", "Rija Andriana (9200003)", false))),
                1);

        assertEquals("2 eligible students. 1 student is not eligible.",
                view.getCountLabel());
        assertEquals("9200002",
                view.getGroup().getCandidates().get(0).getValue());
        assertEquals("selected",
                view.getGroup().getCandidates().get(0).getSelectedAttribute());
        assertEquals("", view.getGroup().getCandidates().get(1).getSelectedAttribute());
    }

    @Test
    void emptyListExplainsHowToEnroll()
    {
        SessionCandidatesView view = new SessionCandidatesView(
                new CandidateLinkGroup("s-1", "Examen 1 - 2026-12-10", List.of()), 0);

        assertEquals("No eligible student for this session.",
                view.getCandidatesEmpty().getTitle());
        assertEquals("0 eligible students.", view.getCountLabel());
    }
}
