package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupOffersViewTest
{
    @Test
    void noGroupIsSelectedOnAFirstVisit()
    {
        GroupOffersView view = new GroupOffersView(null, null, null, 0, "",
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false,
                Map.of(), Map.of(), Map.of(), Map.of());

        assertFalse(view.isGroupSelected());
        assertTrue(view.getOfferings().isEmpty());
        assertEquals("0 offerings.", view.getOfferingCountLabel());
    }

    @Test
    void aSelectedGroupShowsItsOfferingsAndTeachers()
    {
        UUID offeringId = UUID.randomUUID();
        GroupOfferingRow row = new GroupOfferingRow(offeringId, "CS101", "Algorithms",
                List.of(new GroupOfferTeacherRow(7L, "Ada Lovelace", "Professor")), 2);

        GroupOffersView view = new GroupOffersView(UUID.randomUUID(), "G1", "Group one",
                3L, "2026-2027 · Semester 1", List.of(row), List.of(), List.of(), List.of(),
                List.of(), List.of(), true, Map.of(), Map.of(), Map.of(), Map.of());

        assertTrue(view.isGroupSelected());
        assertEquals("G1", view.getGroupCode());
        assertEquals("1 offering.", view.getOfferingCountLabel());
        assertEquals("Ada Lovelace — Professor",
                view.getOfferings().get(0).getTeachers().get(0).getLabel());
        assertEquals(2, view.getOfferings().get(0).getSessionCount());
    }

    @Test
    void fieldErrorsAreKeptForTheForm()
    {
        GroupOffersView view = new GroupOffersView(UUID.randomUUID(), "G1", "Group one",
                3L, "", List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                true, Map.of(), Map.of("courseId", "Choose a course."),
                Map.of(), Map.of());

        assertEquals("Choose a course.", view.getOfferingErrors().get("courseId"));
    }
}
