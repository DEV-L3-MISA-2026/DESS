package com.dess.platform.web;

import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.TeachingSession;
import com.dess.platform.web.view.TimetableBlock;
import com.dess.scheduling.domain.Room;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimetablePresentationTest
{
    private static final OffsetDateTime START =
            OffsetDateTime.of(2026, 12, 8, 9, 0, 0, 0, ZoneOffset.UTC);

    @Test
    void showsCourseTimeAndRoomForSelectedGroup()
    {
        UUID groupId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID offeringId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        CourseOffering offering = new CourseOffering(offeringId, courseId, 1,
                List.of(groupId), START.toInstant());
        TeachingSession session = TeachingSession.create(offeringId, roomId,
                START, START.plusHours(2), "admin");

        List<TimetableBlock> result = TimetablePresentation.sessionsForGroups(
                List.of(session), Set.of(groupId), Map.of(offeringId, offering),
                Map.of(courseId, Course.create("CS101", "Algorithms")),
                Map.of(roomId, Room.create("A101", "Room A101", 30)));

        assertEquals(1, result.size());
        assertEquals(START.toLocalDate(), result.get(0).getDate());
        assertEquals("09:00 - 11:00", result.get(0).getTimeLabel());
        assertEquals("CS101 - Algorithms", result.get(0).getCourseLabel());
        assertEquals("A101", result.get(0).getRoomLabel());
        assertEquals("ACTIVE", result.get(0).getStatusLabel());
    }

    @Test
    void excludesSessionsForOtherGroupsAndPreservesCancelledStatus()
    {
        UUID groupId = UUID.randomUUID();
        UUID otherGroupId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID offeringId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        CourseOffering offering = new CourseOffering(offeringId, courseId, 1,
                List.of(otherGroupId), START.toInstant());
        TeachingSession cancelled = TeachingSession.create(offeringId, roomId,
                START, START.plusHours(1), "admin")
                .cancelled("admin", START.plusHours(1));

        List<TimetableBlock> result = TimetablePresentation.sessionsForGroups(
                List.of(cancelled), Set.of(groupId), Map.of(offeringId, offering),
                Map.of(courseId, Course.create("CS101", "Algorithms")),
                Map.of(roomId, Room.create("A101", "Room A101", 30)));

        assertEquals(List.of(), result);

        List<TimetableBlock> cancelledResult = TimetablePresentation.sessionsForGroups(
                List.of(cancelled), Set.of(otherGroupId), Map.of(offeringId, offering),
                Map.of(courseId, Course.create("CS101", "Algorithms")),
                Map.of(roomId, Room.create("A101", "Room A101", 30)));
        assertEquals("CANCELLED", cancelledResult.get(0).getStatusLabel());
    }
}