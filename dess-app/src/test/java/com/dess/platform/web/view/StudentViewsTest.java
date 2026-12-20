package com.dess.platform.web.view;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentViewsTest
{
    @BeforeEach
    void useEnglish()
    {
        Messages.use(Locale.ENGLISH);
    }

    @AfterEach
    void clearLocale()
    {
        Messages.clear();
    }

    @Test
    void dashboardShowsZeroCountsAndEmptyStatesWithoutData()
    {
        StudentDashboardView view = new StudentDashboardView("Aina Rabe", "", "aina@example.com",
                0, 0, 0, 0, List.of(), List.of());

        assertEquals(0, view.getStats().size() > 0 ? view.getStats().get(0).getValue() : -1);
        assertEquals("No teaching session.", view.getSessionsEmpty().getTitle());
        assertEquals("No exam session.", view.getExamsEmpty().getTitle());
        assertEquals("/WEB-INF/views/student/index.jsp", view.getChrome().viewPath());
        assertEquals("student-overview", view.getChrome().activeNav());
    }

    @Test
    void academicEmptyStatesExplainEachSection()
    {
        StudentAcademicView view = new StudentAcademicView(List.of(), List.of(), List.of());

        assertEquals("No program enrollment.", view.getProgramsEmpty().getTitle());
        assertEquals("No class group.", view.getGroupsEmpty().getTitle());
        assertEquals("No course.", view.getCoursesEmpty().getTitle());
        assertEquals("student-academic", view.getChrome().activeNav());
    }

    @Test
    void listViewsUseSingularAndPluralCounts()
    {
        StudentScheduleView schedule = new StudentScheduleView(List.of());
        StudentExamsView exams = new StudentExamsView(List.of());
        StudentResultsView results = new StudentResultsView(List.of());

        assertEquals("0 teaching sessions", schedule.getCountLabel());
        assertEquals("0 exam sessions", exams.getCountLabel());
        assertEquals("0 results", results.getCountLabel());
        assertEquals("No teaching session.", schedule.getSessionsEmpty().getTitle());
        assertEquals("No exam session.", exams.getExamsEmpty().getTitle());
        assertEquals("No published result.", results.getResultsEmpty().getTitle());
    }

    @Test
    void messageViewCarriesItsState()
    {
        StudentMessageView view = new StudentMessageView("Unavailable", "Try again later.");

        assertEquals("Unavailable", view.getState().getTitle());
        assertEquals("Try again later.", view.getState().getMessage());
        assertTrue(view.getChrome().viewPath().endsWith("/student/message.jsp"));
    }
}
