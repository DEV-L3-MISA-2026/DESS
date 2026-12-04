package com.dess.platform.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ResultDetailViewTest
{
    @Test
    void showsTheStoredValueAndTheTrail()
    {
        ResultDetailView view = new ResultDetailView(
                "00000000-0000-4000-8000-000000000105",
                "Verification final exam",
                "Ada Lovelace",
                91001L,
                Badge.of("ok", "Scored"),
                "15 / 20",
                "professor",
                "2026-12-02 19:47",
                "2026-12-02 20:06",
                List.of(new ResultCorrectionRow("2026-12-02 20:06", "professor",
                        "Scored 25", "Scored 15")));

        assertEquals("Result detail", view.getChrome().title());
        assertEquals("/app/results", view.getChrome().headerActionHref());
        assertEquals("Ada Lovelace", view.getStudentName());
        assertEquals("Scored", view.getStatus().getLabel());
        assertEquals("15 / 20", view.getScoreLabel());
        assertEquals(1, view.getCorrections().size());
        assertEquals("Scored 25", view.getCorrections().get(0).getPreviousLabel());
        assertEquals("Scored 15", view.getCorrections().get(0).getNewLabel());
    }

    @Test
    void acceptsAResultThatWasNeverCorrected()
    {
        ResultDetailView view = new ResultDetailView(
                "00000000-0000-4000-8000-000000000105",
                "Verification final exam",
                "Ada Lovelace",
                91001L,
                Badge.of("ok", "Scored"),
                "15 / 20",
                "professor",
                "2026-12-02 19:47",
                "2026-12-02 19:47",
                List.of());

        assertTrue(view.getCorrections().isEmpty());
    }
}
