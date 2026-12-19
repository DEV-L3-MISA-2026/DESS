package com.dess.platform.web;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief The exam pages search and show what a person reads, never a session id or the raw
 *        ISO time the browser sends (rules R1, R2 and R5).
 */
class ExamPagesWithoutIdsTest
{
    private static final ManagedSessionRow ROW = new ManagedSessionRow(
            "c2bee7dc-dce2-4ab4-bee4-af89b1ff92ec", "Partiel algorithmique S1",
            "2027-01-15 09:00", "2027-01-15 11:00", "A101 - Amphi A", 3,
            "Edsger Dijkstra", "admin · 2026-12-18 10:00", "", false);

    @Test
    void searchFindsASessionByWhatThePageShows()
    {
        assertTrue(SessionListServlet.matches(ROW, "algorithmique"));
        assertTrue(SessionListServlet.matches(ROW, " a101 "));
        assertTrue(SessionListServlet.matches(ROW, "2027-01-15"));
        assertTrue(SessionListServlet.matches(ROW, "dijkstra"));
        assertTrue(SessionListServlet.matches(ROW, ""));
        assertTrue(SessionListServlet.matches(ROW, null));
    }

    @Test
    void searchIgnoresTheHiddenSessionId()
    {
        assertFalse(SessionListServlet.matches(ROW, "c2bee7dc"));
        assertFalse(SessionListServlet.matches(ROW, "B202"));
    }

    @Test
    void wizardTimesReadLikeTheOtherExamPages()
    {
        assertEquals("2027-01-15 09:00", ScheduleWizardServlet.slot("2027-01-15T09:00"));
    }

    @Test
    void roomConflictNamesTheBookingInWords()
    {
        String sentence = ScheduleWizardServlet.roomBusy("B202",
                OffsetDateTime.of(2027, 2, 3, 9, 0, 0, 0, ZoneOffset.UTC),
                OffsetDateTime.of(2027, 2, 3, 11, 0, 0, 0, ZoneOffset.UTC), "EXAM_SESSION");

        assertEquals(Messages.get("scheduleWizard.roomBusy", "B202", "2027-02-03 09:00",
                "2027-02-03 11:00", Messages.get("scheduleWizard.owner.exam")), sentence);
        assertFalse(sentence.contains("EXAM_SESSION"));
    }

    @Test
    void unknownBookingOwnerStaysReadable()
    {
        String sentence = ScheduleWizardServlet.roomBusy("B202",
                OffsetDateTime.of(2027, 2, 3, 9, 0, 0, 0, ZoneOffset.UTC),
                OffsetDateTime.of(2027, 2, 3, 11, 0, 0, 0, ZoneOffset.UTC), "MAINTENANCE");

        assertTrue(sentence.contains(Messages.get("scheduleWizard.owner.other")));
        assertFalse(sentence.contains("MAINTENANCE"));
    }

    @Test
    void wizardKeepsAnUnreadableTimeAsTyped()
    {
        assertEquals("demain", ScheduleWizardServlet.slot("demain"));
        assertEquals("", ScheduleWizardServlet.slot(null));
    }
}
