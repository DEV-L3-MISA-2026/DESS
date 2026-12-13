package com.dess.platform.export;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.platform.export.TimetableConstraints.GroupConstraint;
import com.dess.platform.export.TimetableConstraints.Interval;
import com.dess.platform.export.TimetableConstraints.RoomConstraint;
import com.dess.platform.export.TimetableConstraints.TeacherConstraint;

class TimetableConstraintsJsonTest
{
    private static final OffsetDateTime GENERATED_AT =
            OffsetDateTime.parse("2026-12-13T15:00:00Z");
    private static final LocalDate FROM = LocalDate.of(2026, 12, 14);
    private static final LocalDate TO = LocalDate.of(2026, 12, 20);

    @Test
    void writesTheVersionedDocumentAndEscapesText()
    {
        TimetableConstraints constraints = new TimetableConstraints(
                TimetableConstraints.FORMAT, GENERATED_AT, FROM, TO,
                List.of(new RoomConstraint(UUID.randomUUID(), "A\"1\\2", "Line\nBreak",
                        30, List.of(new Interval(
                                OffsetDateTime.parse("2026-12-15T08:00:00Z"),
                                OffsetDateTime.parse("2026-12-15T10:00:00Z"))))),
                List.of(new TeacherConstraint(1L, UUID.randomUUID(), "Zoé", "Zola",
                        "zoe@example.org", "Professor", List.of())),
                List.of(new GroupConstraint(UUID.randomUUID(), "L3-A", "Licence\u0007A",
                        2L, 12, List.of())));

        String json = TimetableConstraintsJson.serialize(constraints);

        assertTrue(json.startsWith("{\n  \"format\": \"dess.timetable-constraints/v1\",\n"));
        assertTrue(json.contains("\"generatedAt\": \"2026-12-13T15:00:00Z\""));
        assertTrue(json.contains("\"from\": \"2026-12-14\""));
        assertTrue(json.contains("\"to\": \"2026-12-20\""));
        assertTrue(json.contains("\"timeZone\": \"UTC\""));
        assertTrue(json.contains("\"intervalSemantics\": \"half-open [startsAt, endsAt)\""));
        assertTrue(json.contains("\"code\": \"A\\\"1\\\\2\""));
        assertTrue(json.contains("\"name\": \"Line\\nBreak\""));
        assertTrue(json.contains("\"name\": \"Licence\\u0007A\""));
        assertTrue(json.contains(
                "{\"startsAt\": \"2026-12-15T08:00:00Z\", \"endsAt\": \"2026-12-15T10:00:00Z\"}"));
        assertTrue(json.contains("\"personId\": 1"));
        assertTrue(json.contains("\"academicPeriodId\": 2"));
        assertTrue(json.contains("\"size\": 12"));
        assertTrue(json.endsWith("\n}\n"));
    }

    @Test
    void writesEmptyArraysWhenThereAreNoResources()
    {
        TimetableConstraints constraints = new TimetableConstraints(
                TimetableConstraints.FORMAT, GENERATED_AT, FROM, FROM,
                List.of(), List.of(), List.of());

        String json = TimetableConstraintsJson.serialize(constraints);

        assertTrue(json.contains("\"rooms\": [],\n"));
        assertTrue(json.contains("\"teachers\": [],\n"));
        assertTrue(json.contains("\"groups\": []\n"));
    }
}
