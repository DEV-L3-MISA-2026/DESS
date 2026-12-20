package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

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
    void hubCarriesOnlyPendingCountForBadge()
    {
        ExamSessionsView view = new ExamSessionsView(true, true, 1);

        assertTrue(view.isShowRequests());
        assertEquals(1, view.getPendingCount());
        assertEquals("1 pending request", view.getPendingCountLabel());
    }

    @Test
    void hubHasNoPrimaryAction()
    {
        ExamSessionsView view = new ExamSessionsView(true);

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
    }

    @Test
    void hubIsNavigationOnlyAndPendingCardOpensDedicatedPage() throws Exception
    {
        String hub = Files.readString(Path.of(
                "src/main/webapp/WEB-INF/views/exam-sessions/index.jsp"));
        String css = Files.readString(Path.of(
                "src/main/webapp/assets/css/pages.css"));

        assertTrue(hub.contains("menu-card-pending"));
        assertTrue(hub.contains(
                "href=\"${ctx}/app/exam-sessions/requests\""));
        assertTrue(hub.contains("${page.pendingCount > 0}"));
        assertTrue(hub.contains("menu-card-badge"));
        assertTrue(hub.contains("${page.pendingCountLabel}"));
        assertFalse(hub.contains("id=\"pending-requests\""));
        assertFalse(hub.contains("page.pendingRequests"));
        assertFalse(hub.contains("<table"));
        assertFalse(hub.contains("<form"));
        String requests = Files.readString(Path.of(
                "src/main/webapp/WEB-INF/views/exam-sessions/requests.jsp"));
        assertTrue(requests.contains("pending-request-card"));
        assertTrue(requests.contains("sessionRequests.backToHub"));
        assertFalse(requests.contains("<table"));
        assertTrue(css.contains("background: var(--dess-danger-strong)"));
        assertEquals("0 pending requests",
                new ExamSessionsView(true, true, 0).getPendingCountLabel());
    }
}
