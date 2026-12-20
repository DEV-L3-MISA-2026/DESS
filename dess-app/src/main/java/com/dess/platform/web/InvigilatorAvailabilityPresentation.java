package com.dess.platform.web;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.platform.web.view.InvigilatorChoice;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.shared.i18n.Messages;

/**
 * Ranks teachers for one exam room and time range: free first by day
 * load, then teachers already invigilating another exam in the same
 * room, then blocked teachers with the place and time named.
 */
final class InvigilatorAvailabilityPresentation
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private InvigilatorAvailabilityPresentation()
    {
    }

    private record Occupation(Booking booking, UUID roomId)
    {
        boolean overlaps(OffsetDateTime from, OffsetDateTime to)
        {
            return booking.startsAt().isBefore(to) && booking.endsAt().isAfter(from);
        }

        boolean sameExamRoom(UUID candidateRoomId)
        {
            return BookingService.EXAM_SESSION_OWNER.equals(booking.ownerType())
                    && candidateRoomId != null && candidateRoomId.equals(roomId);
        }
    }

    private record Ranked(InvigilatorChoice choice, int rank, long loadMinutes,
                          int loadSessions)
    {
    }

    static List<InvigilatorChoice> choices(BookingService bookingService,
                                           RoomService roomService,
                                           ExamSessionService examSessionService,
                                           AssessmentService assessmentService,
                                           List<Long> teacherIds,
                                           Function<Long, String> personName,
                                           Set<Long> selectedIds,
                                           UUID roomId,
                                           OffsetDateTime startsAt,
                                           OffsetDateTime endsAt,
                                           UUID excludingSessionId)
    {
        Map<UUID, List<Occupation>> byPerson = new HashMap<>();
        if (bookingService != null)
        {
            for (Booking booking : bookingService.findAll())
            {
                if (booking.status() != BookingStatus.ACTIVE)
                {
                    continue;
                }
                List<BookingSlot> slots = bookingService.findSlotsByBookingId(booking.id());
                UUID bookingRoomId = slots.stream()
                        .filter(slot -> slot.status() == BookingStatus.ACTIVE
                                && "ROOM".equals(slot.resourceType()))
                        .map(BookingSlot::resourceId)
                        .findFirst()
                        .orElse(null);
                for (BookingSlot slot : slots)
                {
                    if (slot.status() == BookingStatus.ACTIVE
                            && "PERSON".equals(slot.resourceType()))
                    {
                        byPerson.computeIfAbsent(slot.resourceId(),
                                        ignored -> new ArrayList<>())
                                .add(new Occupation(booking, bookingRoomId));
                    }
                }
            }
        }
        Map<UUID, Room> rooms = roomService == null ? Map.of()
                : roomService.findAll().stream()
                        .collect(Collectors.toMap(Room::id, room -> room));
        Map<UUID, String> assessmentLabels = assessmentService == null ? Map.of()
                : AssessmentPresentation.labels(assessmentService.list());
        LocalDate day = startsAt.atZoneSameInstant(Web.INSTITUTION_ZONE).toLocalDate();
        OffsetDateTime dayFrom = day.atStartOfDay(Web.INSTITUTION_ZONE).toOffsetDateTime();
        OffsetDateTime dayTo = day.plusDays(1).atStartOfDay(Web.INSTITUTION_ZONE)
                .toOffsetDateTime();

        List<Ranked> ranked = new ArrayList<>();
        for (Long teacherId : teacherIds)
        {
            List<Occupation> occupations = byPerson.getOrDefault(
                    ResourceRef.personId(teacherId).id(), List.of()).stream()
                    .filter(occupation -> excludingSessionId == null
                            || !excludingSessionId.equals(occupation.booking().ownerId())
                            || !BookingService.EXAM_SESSION_OWNER.equals(
                                    occupation.booking().ownerType()))
                    .toList();
            List<Occupation> overlapping = occupations.stream()
                    .filter(occupation -> occupation.overlaps(startsAt, endsAt))
                    .sorted(Comparator.comparing(occupation -> occupation.booking().startsAt()))
                    .toList();
            List<Occupation> blocked = overlapping.stream()
                    .filter(occupation -> !occupation.sameExamRoom(roomId))
                    .toList();
            List<Occupation> sameRoom = overlapping.stream()
                    .filter(occupation -> occupation.sameExamRoom(roomId))
                    .toList();
            List<Occupation> dayOccupations = occupations.stream()
                    .filter(occupation -> occupation.overlaps(dayFrom, dayTo))
                    .toList();
            long loadMinutes = unionMinutes(dayOccupations, dayFrom, dayTo);
            String loadLabel = Messages.get("invigilatorChoice.dayLoad",
                    dayOccupations.size(), durationLabel(loadMinutes));
            String name = personName.apply(teacherId);
            boolean selected = selectedIds != null && selectedIds.contains(teacherId);
            InvigilatorChoice choice;
            int rank;
            if (!blocked.isEmpty())
            {
                rank = 2;
                String detail = blocked.stream()
                        .map(occupation -> describe(occupation, rooms,
                                examSessionService, assessmentLabels, true))
                        .collect(Collectors.joining("; "));
                choice = new InvigilatorChoice(String.valueOf(teacherId), name,
                        "blocked", Messages.get("invigilatorChoice.stateBlocked"),
                        detail, loadLabel, selected, false);
            }
            else if (!sameRoom.isEmpty())
            {
                rank = 1;
                String detail = sameRoom.stream()
                        .map(occupation -> describe(occupation, rooms,
                                examSessionService, assessmentLabels, false))
                        .collect(Collectors.joining("; "));
                choice = new InvigilatorChoice(String.valueOf(teacherId), name,
                        "same-room", Messages.get("invigilatorChoice.stateSameRoom"),
                        detail, loadLabel, selected, true);
            }
            else
            {
                rank = 0;
                choice = new InvigilatorChoice(String.valueOf(teacherId), name,
                        "free", Messages.get("invigilatorChoice.stateFree"),
                        Messages.get("invigilatorChoice.freeDetail"),
                        loadLabel, selected, true);
            }
            ranked.add(new Ranked(choice, rank, loadMinutes, dayOccupations.size()));
        }
        ranked.sort(Comparator.comparingInt(Ranked::rank)
                .thenComparingLong(Ranked::loadMinutes)
                .thenComparingInt(Ranked::loadSessions)
                .thenComparing(rankedChoice -> rankedChoice.choice().getName(),
                        String.CASE_INSENSITIVE_ORDER));
        return ranked.stream().map(Ranked::choice).toList();
    }

    private static String describe(Occupation occupation, Map<UUID, Room> rooms,
                                   ExamSessionService examSessionService,
                                   Map<UUID, String> assessmentLabels,
                                   boolean includeRoom)
    {
        Booking booking = occupation.booking();
        String time = timeOf(booking.startsAt()) + " - " + timeOf(booking.endsAt());
        if (BookingService.EXAM_SESSION_OWNER.equals(booking.ownerType()))
        {
            String exam = examSessionService == null ? ""
                    : examSessionService.findById(booking.ownerId())
                            .map(ExamSession::assessmentId)
                            .map(id -> assessmentLabels.getOrDefault(id,
                                    Messages.get("assessments.unknown")))
                            .orElse(Messages.get("assessments.unknown"));
            return includeRoom
                    ? Messages.get("invigilatorChoice.examOtherRoom", exam,
                            roomLabel(rooms.get(occupation.roomId())), time)
                    : Messages.get("invigilatorChoice.examSameRoom", exam, time);
        }
        return Messages.get("invigilatorChoice.courseBlocked",
                roomLabel(rooms.get(occupation.roomId())), time);
    }

    private static String roomLabel(Room room)
    {
        return room == null ? Messages.get("examSessions.unknownRoom")
                : room.code() + " - " + room.name();
    }

    private static long unionMinutes(List<Occupation> occupations,
                                     OffsetDateTime from, OffsetDateTime to)
    {
        List<OffsetDateTime[]> intervals = occupations.stream()
                .map(occupation -> new OffsetDateTime[] {
                        occupation.booking().startsAt().isBefore(from)
                                ? from : occupation.booking().startsAt(),
                        occupation.booking().endsAt().isAfter(to)
                                ? to : occupation.booking().endsAt() })
                .filter(interval -> interval[0].isBefore(interval[1]))
                .sorted(Comparator.comparing(interval -> interval[0]))
                .toList();
        long minutes = 0;
        OffsetDateTime currentStart = null;
        OffsetDateTime currentEnd = null;
        for (OffsetDateTime[] interval : intervals)
        {
            if (currentStart == null)
            {
                currentStart = interval[0];
                currentEnd = interval[1];
            }
            else if (!interval[0].isAfter(currentEnd))
            {
                if (interval[1].isAfter(currentEnd))
                {
                    currentEnd = interval[1];
                }
            }
            else
            {
                minutes += Duration.between(currentStart, currentEnd).toMinutes();
                currentStart = interval[0];
                currentEnd = interval[1];
            }
        }
        if (currentStart != null)
        {
            minutes += Duration.between(currentStart, currentEnd).toMinutes();
        }
        return minutes;
    }

    private static String durationLabel(long minutes)
    {
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours == 0)
        {
            return rest + " min";
        }
        return rest == 0 ? hours + " h" : hours + " h " + rest;
    }

    private static String timeOf(OffsetDateTime value)
    {
        return TIME.format(value.atZoneSameInstant(Web.INSTITUTION_ZONE));
    }
}
