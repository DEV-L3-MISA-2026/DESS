package com.dess.platform.web;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.Occupancy;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.PersonOccupancy;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.Proposal;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.RoomOption;
import com.dess.scheduling.application.ExamRoomAvailabilityPlanner.State;
import com.dess.scheduling.domain.Booking;
import com.dess.scheduling.domain.BookingSlot;
import com.dess.scheduling.domain.BookingStatus;
import com.dess.scheduling.domain.ResourceRef;
import com.dess.scheduling.domain.Room;
import com.dess.shared.i18n.Messages;

/**
 * Builds the ranked room panel shared by the wizard room step and the
 * session reschedule form. Occupations come from the booking service,
 * filtered to the window that matters: the requested day plus the
 * proposal horizon. All shown times are Madagascar local time.
 */
final class RoomAvailabilityPresentation
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private RoomAvailabilityPresentation()
    {
    }

    /**
     * @param candidateCount known candidates, or null when not chosen yet
     * @param invigilatorIds current invigilators, checked on proposals
     * @param personName resolves an invigilator name for blocked slots
     * @param forceProposals true when the user asked for proposals, they
     *                       also appear on their own when no room fits
     */
    static RoomAvailabilityPanel panel(BookingService bookingService, List<Room> rooms,
                                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                                       Integer candidateCount, UUID excludingSessionId,
                                       String selectedRoomId, List<Long> invigilatorIds,
                                       Function<Long, String> personName,
                                       boolean forceProposals)
    {
        return panel(bookingService, rooms, startsAt, endsAt, candidateCount,
                excludingSessionId, selectedRoomId, invigilatorIds, personName,
                forceProposals, Map.of(), Set.of());
    }

    static RoomAvailabilityPanel panel(BookingService bookingService, List<Room> rooms,
                                       OffsetDateTime startsAt, OffsetDateTime endsAt,
                                       Integer candidateCount, UUID excludingSessionId,
                                       String selectedRoomId, List<Long> invigilatorIds,
                                       Function<Long, String> personName,
                                       boolean forceProposals,
                                       Map<UUID, String> unitLabels,
                                       Set<UUID> linkedRoomIds)
    {
        LocalDate day = startsAt.atZoneSameInstant(Web.INSTITUTION_ZONE).toLocalDate();
        OffsetDateTime windowFrom = day.atStartOfDay(Web.INSTITUTION_ZONE)
                .toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        OffsetDateTime windowTo = day.plusDays(
                        ExamRoomAvailabilityPlanner.PROPOSAL_DAYS + 1L)
                .atStartOfDay(Web.INSTITUTION_ZONE)
                .toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        List<Occupancy> occupancies = new ArrayList<>();
        List<PersonOccupancy> personOccupancies = new ArrayList<>();
        if (bookingService != null)
        {
            for (Booking booking : bookingService.findAll())
            {
                if (booking.status() != BookingStatus.ACTIVE
                        || !booking.startsAt().isBefore(windowTo)
                        || !booking.endsAt().isAfter(windowFrom))
                {
                    continue;
                }
                List<BookingSlot> bookingSlots =
                        bookingService.findSlotsByBookingId(booking.id());
                UUID bookingRoomId = bookingSlots.stream()
                        .filter(slot -> slot.status() == BookingStatus.ACTIVE
                                && "ROOM".equals(slot.resourceType()))
                        .map(BookingSlot::resourceId)
                        .findFirst()
                        .orElse(null);
                for (BookingSlot slot : bookingSlots)
                {
                    if (slot.status() != BookingStatus.ACTIVE)
                    {
                        continue;
                    }
                    if ("ROOM".equals(slot.resourceType()))
                    {
                        occupancies.add(new Occupancy(slot.resourceId(),
                                booking.ownerType(), booking.ownerId(),
                                slot.startsAt(), slot.endsAt(),
                                slot.requiredCapacity()));
                    }
                    else if ("PERSON".equals(slot.resourceType()))
                    {
                        personOccupancies.add(new PersonOccupancy(slot.resourceId(),
                                booking.ownerId(), slot.startsAt(), slot.endsAt(),
                                booking.ownerType(), bookingRoomId));
                    }
                }
            }
        }
        List<RoomOption> options = ExamRoomAvailabilityPlanner.evaluate(rooms,
                occupancies, startsAt, endsAt, candidateCount, excludingSessionId,
                Web.INSTITUTION_ZONE);
        LocalTime windowStart = ExamRoomAvailabilityPlanner.DAY_START;
        LocalTime windowEnd = ExamRoomAvailabilityPlanner.DAY_END;
        LocalTime desiredStart = startsAt.atZoneSameInstant(Web.INSTITUTION_ZONE)
                .toLocalTime();
        LocalTime desiredEnd = endsAt.atZoneSameInstant(Web.INSTITUTION_ZONE)
                .toLocalTime();
        if (desiredStart.isBefore(windowStart))
        {
            windowStart = desiredStart.withMinute(0);
        }
        if (desiredEnd.isAfter(windowEnd))
        {
            windowEnd = desiredEnd.getMinute() == 0 ? desiredEnd
                    : desiredEnd.plusHours(1).withMinute(0);
            if (windowEnd.equals(LocalTime.MIDNIGHT))
            {
                windowEnd = LocalTime.of(23, 59);
            }
        }
        List<RoomOption> ranked = new ArrayList<>(options);
        ranked.sort(java.util.Comparator.comparing(
                option -> !linkedRoomIds.contains(option.room().id())));
        List<RoomAvailabilityPanel.RoomChoice> choices = new ArrayList<>();
        for (RoomOption option : ranked)
        {
            choices.add(choice(option, startsAt, endsAt, candidateCount,
                    selectedRoomId, day, windowStart, windowEnd,
                    unitLabels.getOrDefault(option.room().id(), "")));
        }
        boolean anySelectable = options.stream().anyMatch(RoomOption::selectable);
        boolean showProposals = !rooms.isEmpty()
                && (forceProposals || !anySelectable);
        List<RoomAvailabilityPanel.SlotProposal> proposals = List.of();
        if (showProposals)
        {
            Map<UUID, Long> invigilatorResources = new HashMap<>();
            for (Long personId : invigilatorIds == null ? List.<Long>of() : invigilatorIds)
            {
                invigilatorResources.put(ResourceRef.personId(personId).id(), personId);
            }
            List<Proposal> found = ExamRoomAvailabilityPlanner.proposals(rooms,
                    occupancies, personOccupancies, startsAt,
                    Duration.between(startsAt, endsAt), candidateCount,
                    excludingSessionId, invigilatorResources,
                    OffsetDateTime.now(ZoneOffset.UTC), Web.INSTITUTION_ZONE);
            proposals = proposalRows(found, personName);
        }
        String desiredLabel = Messages.get("roomAvailability.desiredRange",
                Web.moment(startsAt), timeOf(endsAt));
        String windowLabel = Messages.get("roomAvailability.dayWindow",
                TIME.format(windowStart), TIME.format(windowEnd));
        return new RoomAvailabilityPanel(true, candidateCount != null,
                candidateCount == null ? 0 : candidateCount, desiredLabel,
                windowLabel, choices, proposals, showProposals);
    }

    private static RoomAvailabilityPanel.RoomChoice choice(
            RoomOption option, OffsetDateTime startsAt, OffsetDateTime endsAt,
            Integer candidateCount, String selectedRoomId, LocalDate day,
            LocalTime windowStart, LocalTime windowEnd, String unitLabel)
    {
        Room room = option.room();
        String layoutLabel = room.hasConfiguredLayout()
                ? Messages.get("roomAvailability.layoutDefined")
                : Messages.get("roomAvailability.layoutDefault");
        String stateLabel = switch (option.state())
        {
            case FREE -> Messages.get("roomAvailability.stateFree");
            case SHARED -> Messages.get("roomAvailability.stateShared",
                    option.remainingPlaces());
            case COURSE -> Messages.get("roomAvailability.stateCourse");
            case FULL -> Messages.get("roomAvailability.stateFull");
            case TOO_SMALL -> Messages.get("roomAvailability.stateTooSmall");
        };
        String reason = reason(option, candidateCount);
        List<RoomAvailabilityPanel.TimelineBlock> timeline = new ArrayList<>();
        List<String> dayList = new ArrayList<>();
        for (Occupancy occupancy : option.dayOccupancies())
        {
            boolean teaching = !"EXAM_SESSION".equals(occupancy.ownerType());
            String label = Messages.get(teaching
                    ? "roomAvailability.timelineCourse"
                    : "roomAvailability.timelineExam",
                    timeOf(occupancy.startsAt()), timeOf(occupancy.endsAt()));
            dayList.add(label);
            double[] span = span(occupancy.startsAt(), occupancy.endsAt(), day,
                    windowStart, windowEnd);
            if (span != null)
            {
                timeline.add(new RoomAvailabilityPanel.TimelineBlock(label,
                        teaching ? "course" : "exam",
                        percent(span[0]), percent(span[1])));
            }
        }
        double[] requested = span(startsAt, endsAt, day, windowStart, windowEnd);
        String placesLabel = option.state() == State.SHARED
                ? Messages.get("roomAvailability.placesRemaining",
                        option.remainingPlaces())
                : Messages.get("roomAvailability.capacity", room.capacity());
        return new RoomAvailabilityPanel.RoomChoice(room.id().toString(), room.code(),
                room.name(), room.capacity(), layoutLabel, stateLabel,
                option.state().name().toLowerCase(Locale.ROOT).replace('_', '-'),
                reason, option.remainingPlaces(), option.selectable(),
                option.selectable() && room.id().toString().equals(selectedRoomId),
                timeline, dayList,
                requested == null ? "0" : percent(requested[0]),
                requested == null ? "0" : percent(requested[1]),
                requested != null, unitLabel, placesLabel);
    }

    private static String reason(RoomOption option, Integer candidateCount)
    {
        Occupancy first = option.conflicts().isEmpty() ? null : option.conflicts().get(0);
        return switch (option.state())
        {
            case FREE -> Messages.get("roomAvailability.reasonFree",
                    option.room().capacity());
            case SHARED -> Messages.get("roomAvailability.reasonShared",
                    option.usedPlaces(), option.remainingPlaces());
            case COURSE -> first == null
                    ? Messages.get("roomAvailability.stateCourse")
                    : Messages.get("roomAvailability.reasonCourse",
                            timeOf(first.startsAt()), timeOf(first.endsAt()));
            case FULL -> candidateCount != null && option.remainingPlaces() > 0
                    ? Messages.get("roomAvailability.reasonFullForCandidates",
                            option.remainingPlaces(), candidateCount)
                    : Messages.get("roomAvailability.reasonFull",
                            option.usedPlaces(), option.room().capacity());
            case TOO_SMALL -> Messages.get("roomAvailability.reasonTooSmall",
                    option.room().capacity(),
                    candidateCount == null ? 0 : candidateCount);
        };
    }

    private static List<RoomAvailabilityPanel.SlotProposal> proposalRows(
            List<Proposal> found, Function<Long, String> personName)
    {
        List<RoomAvailabilityPanel.SlotProposal> rows = new ArrayList<>();
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(
                "EEEE d MMMM yyyy", Messages.current());
        int index = 0;
        for (Proposal proposal : found)
        {
            index++;
            String value = proposal.room().id() + "|"
                    + Web.localInput(proposal.startsAt()) + "|"
                    + Web.localInput(proposal.endsAt());
            String places = proposal.state() == State.SHARED
                    ? Messages.get("roomAvailability.proposalPlacesShared",
                            proposal.remainingPlaces())
                    : Messages.get("roomAvailability.proposalPlacesFree",
                            proposal.room().capacity());
            String reason = index == 1
                    ? Messages.get("roomAvailability.proposalReasonFirst")
                    : proposal.state() == State.SHARED
                            ? Messages.get("roomAvailability.proposalReasonShared")
                            : Messages.get("roomAvailability.proposalReasonFree");
            String blocked = "";
            if (!proposal.blockedInvigilatorIds().isEmpty())
            {
                List<String> names = proposal.blockedInvigilatorIds().stream()
                        .map(personName).toList();
                blocked = Messages.get("roomAvailability.proposalInvigilatorBlocked",
                        String.join(", ", names));
            }
            rows.add(new RoomAvailabilityPanel.SlotProposal(value,
                    dateFormat.format(proposal.startsAt()
                            .atZoneSameInstant(Web.INSTITUTION_ZONE)),
                    Messages.get("roomAvailability.proposalTime",
                            timeOf(proposal.startsAt()), timeOf(proposal.endsAt())),
                    proposal.room().code() + " - " + proposal.room().name(),
                    places, reason, blocked));
        }
        return rows;
    }

    /** Left and width in percent of the day window, null when outside. */
    private static double[] span(OffsetDateTime from, OffsetDateTime to, LocalDate day,
                                 LocalTime windowStart, LocalTime windowEnd)
    {
        OffsetDateTime windowFrom = day.atTime(windowStart)
                .atZone(Web.INSTITUTION_ZONE).toOffsetDateTime();
        OffsetDateTime windowTo = day.atTime(windowEnd)
                .atZone(Web.INSTITUTION_ZONE).toOffsetDateTime();
        OffsetDateTime clippedFrom = from.isBefore(windowFrom) ? windowFrom : from;
        OffsetDateTime clippedTo = to.isAfter(windowTo) ? windowTo : to;
        if (!clippedFrom.isBefore(clippedTo))
        {
            return null;
        }
        double total = Duration.between(windowFrom, windowTo).toMinutes();
        double left = Duration.between(windowFrom, clippedFrom).toMinutes() * 100.0 / total;
        double width = Duration.between(clippedFrom, clippedTo).toMinutes() * 100.0 / total;
        return new double[] {left, Math.max(width, 1.5)};
    }

    private static String percent(double value)
    {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String timeOf(OffsetDateTime value)
    {
        return TIME.format(value.atZoneSameInstant(Web.INSTITUTION_ZONE));
    }
}
