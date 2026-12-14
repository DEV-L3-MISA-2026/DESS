package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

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
    void hubHasNoPrimaryAction()
    {
        ExamSessionsView view = new ExamSessionsView(true);

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
    }
}
