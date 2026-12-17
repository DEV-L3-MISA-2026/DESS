package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanSessionFormTest
{
    @Test
    void parsesAValidSubmissionAndKeepsItsValues()
    {
        UUID offeringId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        Map<String, String> values = Map.of(
                "offeringId", offeringId.toString(),
                "roomId", roomId.toString(),
                "date", "2026-12-16",
                "startsAt", "09:00",
                "endsAt", "10:30");

        PlanSessionForm form = PlanSessionForm.from(values);

        assertTrue(form.isValid());
        assertEquals(offeringId, form.offeringId());
        assertEquals(roomId, form.roomId());
        assertEquals(LocalDate.of(2026, 12, 16), form.date());
        assertEquals(LocalTime.of(9, 0), form.startsAt());
        assertEquals(LocalTime.of(10, 30), form.endsAt());
        assertEquals(values, form.values());
    }

    @Test
    void associatesInvalidValuesWithFieldsAndPreservesThem()
    {
        Map<String, String> values = Map.of(
                "offeringId", "",
                "roomId", "not-a-uuid",
                "date", "not-a-date",
                "startsAt", "11:00",
                "endsAt", "10:00");

        PlanSessionForm form = PlanSessionForm.from(values);

        assertFalse(form.isValid());
        assertTrue(form.errors().containsKey("offeringId"));
        assertTrue(form.errors().containsKey("roomId"));
        assertTrue(form.errors().containsKey("date"));
        assertTrue(form.errors().containsKey("endsAt"));
        assertEquals(values, form.values());
    }
}