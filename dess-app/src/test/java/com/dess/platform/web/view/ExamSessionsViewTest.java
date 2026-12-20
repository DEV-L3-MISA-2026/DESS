package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamSessionsViewTest
{
    @Test
    void hubCarriesTheSectionTitleAndContext()
    {
        ExamSessionsView view = new ExamSessionsView(true);

        assertEquals("Manage exam sessions", view.getChrome().title());
        assertEquals("Examinations", view.getChrome().topbarContext());
        assertEquals("/WEB-INF/views/exam-sessions/index.jsp",
                view.getChrome().viewPath());
    }

    @Test
    void hubWritabilityFollowsTheAccount()
    {
        assertTrue(new ExamSessionsView(true).getChrome().writable());
        assertFalse(new ExamSessionsView(false).getChrome().writable());
    }

    @Test
    void hubCarriesPendingRequestsWithCount()
    {
        SessionRequestRow row = new SessionRequestRow("r-1", "Jean Rabe",
                "WEB101 - Web", "Web exam", "Faculty / Mention / Programme",
                "R101", "2027-01-12 08:00", "2027-01-12 09:00", 12,
                "Aina", "Jean Rabe", Badge.of("warn", "Pending"), "", "",
                true);
        ExamSessionsView view = new ExamSessionsView(true, true, List.of(row));

        assertTrue(view.isShowRequests());
        assertEquals(1, view.getPendingCount());
        assertEquals("1 pending request", view.getPendingCountLabel());
        assertEquals("Web exam", view.getPendingRequests().get(0).getAssessment());
    }

    @Test
    void hubHasNoPrimaryAction()
    {
        ExamSessionsView view = new ExamSessionsView(true);

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
    }

    @Test
    void hubPendingCardCarriesRedBadgeCountAndAnchor() throws Exception
    {
        String hub = Files.readString(Path.of(
                "src/main/webapp/WEB-INF/views/exam-sessions/index.jsp"));
        String css = Files.readString(Path.of(
                "src/main/webapp/assets/css/pages.css"));

        assertTrue(hub.contains("menu-card-pending"));
        assertTrue(hub.contains("href=\"#pending-requests\""));
        assertTrue(hub.contains("${page.pendingCount > 0}"));
        assertTrue(hub.contains("menu-card-badge"));
        assertTrue(hub.contains("${page.pendingCountLabel}"));
        assertTrue(hub.contains("id=\"pending-requests\""));
        assertTrue(css.contains("background: var(--dess-danger-strong)"));
        assertEquals("0 pending requests",
                new ExamSessionsView(true, true, List.of()).getPendingCountLabel());
    }
}
