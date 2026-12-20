package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseOfferingsViewTest
{
    @Test
    void emptyOfferingsListUsesEmptyStateAndAllPeriodsSelection()
    {
        CourseOfferingsView view = new CourseOfferingsView(
                List.of(),
                Map.of(1L, "2026-2027 · Semester 1"),
                List.of(Option.of("", "All periods", true)),
                0L,
                false);

        assertTrue(view.getOfferings().isEmpty());
        assertEquals(0L, view.getSelectedPeriodId());
        assertFalse(view.isCanWrite());
        assertEquals("0 offerings.", view.getOfferingCountLabel());
        assertEquals("/WEB-INF/views/academic/offerings/index.jsp",
                view.getChrome().viewPath());
        assertEquals("academic", view.getChrome().activeNav());
    }

    @Test
    void populatedOfferingsListExposesRowsAndPeriodLabels()
    {
        UUID offeringId = UUID.randomUUID();
        CourseOfferingRow row = new CourseOfferingRow(
                offeringId, "CS101", "Algorithms", 3L, 2, 4);

        CourseOfferingsView view = new CourseOfferingsView(
                List.of(row),
                Map.of(3L, "2026-2027 · Semester 1"),
                List.of(Option.of("", "All periods", false),
                        Option.of("3", "2026-2027 · Semester 1", true)),
                3L,
                true);

        assertEquals(1, view.getOfferings().size());
        assertEquals("CS101", view.getOfferings().get(0).getCourseCode());
        assertEquals(2, view.getOfferings().get(0).getGroupCount());
        assertEquals(4, view.getOfferings().get(0).getSessionCount());
        assertEquals("2026-2027 · Semester 1", view.getPeriodLabels().get(3L));
        assertEquals("1 offering.", view.getOfferingCountLabel());
        assertEquals(3L, view.getSelectedPeriodId());
        assertTrue(view.isCanWrite());
    }
}
