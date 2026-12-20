package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.platform.web.view.InvigilatorChoice;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;

class InvigilatorAvailabilityPresentationTest
{
    private static final OffsetDateTime START =
            OffsetDateTime.parse("2026-12-21T09:00:00+03:00");
    private static final OffsetDateTime END =
            OffsetDateTime.parse("2026-12-21T11:00:00+03:00");

    @Test
    void ranksFreeThenSameRoomThenBlockedWithDayLoad()
    {
        UUID roomA = UUID.randomUUID();
        UUID roomB = UUID.randomUUID();
        Room a = new Room(roomA, "SALLE-A", "Salle A", 30);
        Room b = new Room(roomB, "SALLE-B", "Salle B", 30);
        Assessment exam = new Assessment(UUID.randomUUID(), UUID.randomUUID(),
                "Algorithmique L1", AssessmentType.EXAM, BigDecimal.TEN, 120,
                true, START);
        ExamSession sameRoomSession = ExamSession.create(exam.id(), roomA, START, END,
                "admin");
        Booking sameRoom = Booking.create(BookingService.EXAM_SESSION_OWNER,
                sameRoomSession.id(), START, END);
        Booking otherRoom = Booking.create(BookingService.EXAM_SESSION_OWNER,
                UUID.randomUUID(), START, END);
        Booking course = Booking.create(BookingService.TEACHING_SESSION_OWNER,
                UUID.randomUUID(), START, END);
        Map<UUID, List<BookingSlot>> slots = Map.of(
                sameRoom.id(), List.of(
                        slot(sameRoom, "ROOM", roomA),
                        slot(sameRoom, "PERSON", ResourceRef.personId(2).id())),
                otherRoom.id(), List.of(
                        slot(otherRoom, "ROOM", roomB),
                        slot(otherRoom, "PERSON", ResourceRef.personId(3).id())),
                course.id(), List.of(
                        slot(course, "ROOM", roomB),
                        slot(course, "PERSON", ResourceRef.personId(4).id())));

        BookingService bookings = proxy(BookingService.class, (method, args) ->
                switch (method)
                {
                    case "findAll" -> List.of(sameRoom, otherRoom, course);
                    case "findSlotsByBookingId" -> slots.getOrDefault(args[0], List.of());
                    default -> throw new UnsupportedOperationException(method);
                });
        RoomService rooms = proxy(RoomService.class, (method, args) ->
                switch (method)
                {
                    case "findAll" -> List.of(a, b);
                    case "findById" -> List.of(a, b).stream()
                            .filter(room -> room.id().equals(args[0])).findFirst();
                    default -> throw new UnsupportedOperationException(method);
                });
        ExamSessionService sessions = proxy(ExamSessionService.class, (method, args) ->
                switch (method)
                {
                    case "findById" -> sameRoomSession.id().equals(args[0])
                            ? Optional.of(sameRoomSession) : Optional.empty();
                    default -> throw new UnsupportedOperationException(method);
                });
        AssessmentService assessments = proxy(AssessmentService.class, (method, args) ->
                switch (method)
                {
                    case "list" -> List.of(exam);
                    default -> throw new UnsupportedOperationException(method);
                });

        List<InvigilatorChoice> choices = InvigilatorAvailabilityPresentation.choices(
                bookings, rooms, sessions, assessments, List.of(4L, 3L, 2L, 1L),
                id -> "Prof " + id, Set.of(3L), roomA, START, END, null);

        assertEquals(List.of("1", "2", "3", "4"),
                choices.stream().map(InvigilatorChoice::getValue).toList());
        assertEquals(List.of("free", "same-room", "blocked", "blocked"),
                choices.stream().map(InvigilatorChoice::getState).toList());
        assertTrue(choices.get(1).isSelectable());
        assertTrue(choices.get(1).getDetail().contains("Algorithmique L1"));
        assertFalse(choices.get(2).isSelectable());
        assertTrue(choices.get(2).isSelected());
        assertFalse(choices.get(2).isCheckboxDisabled());
        assertTrue(choices.get(3).isCheckboxDisabled());
        assertTrue(choices.get(1).getLoadLabel().contains("1 session"));
        assertTrue(choices.get(1).getLoadLabel().contains("2 h"));
    }

    private static BookingSlot slot(Booking booking, String type, UUID resourceId)
    {
        return new BookingSlot(UUID.randomUUID(), booking.id(), booking.ownerType(),
                type, resourceId, booking.startsAt(), booking.endsAt(),
                BookingStatus.ACTIVE, 0);
    }

    private interface Handler
    {
        Object handle(String method, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Handler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[] { type },
                (proxy, method, args) -> handler.handle(method.getName(),
                        args == null ? new Object[0] : args));
    }
}
