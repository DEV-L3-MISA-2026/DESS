package com.dess.scheduling.application;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.dess.scheduling.domain.OwnerType;
import com.dess.scheduling.domain.Room;

/**
 * @brief Pure ranking of rooms for an exam slot, and alternative slots.
 *
 * <p>The planner receives rooms and occupancies already loaded by the
 * caller, so it stays unit testable without a database. Rules, same as
 * the booking service: exam sessions may share a room while their
 * combined candidate count fits the capacity, a teaching session in the
 * room is always a conflict, and an old exam booking without a known
 * candidate count is treated prudently as a full room.</p>
 *
 * <p>Alternative slots keep the requested duration, start on a weekday
 * between {@link #DAY_START} and {@link #DAY_END} local time, are never
 * in the past, and stay within {@link #PROPOSAL_DAYS} days after the
 * requested day.</p>
 */
public final class ExamRoomAvailabilityPlanner
{
    /** First local start time proposed for an alternative slot. */
    public static final LocalTime DAY_START = LocalTime.of(7, 0);
    /** Last local end time proposed for an alternative slot. */
    public static final LocalTime DAY_END = LocalTime.of(18, 0);
    /** How many days after the requested day alternatives may fall. */
    public static final int PROPOSAL_DAYS = 14;
    /** Maximum number of alternative slots returned. */
    public static final int MAX_PROPOSALS = 5;
    private static final int STEP_MINUTES = 30;

    private ExamRoomAvailabilityPlanner()
    {
    }

    /** State of one room for the requested range, in words on screen. */
    public enum State
    {
        FREE, SHARED, COURSE, FULL, TOO_SMALL
    }

    /** One active room occupation, exam or teaching. */
    public record Occupancy(UUID roomId, String ownerType, UUID ownerId,
                            OffsetDateTime startsAt, OffsetDateTime endsAt,
                            int requiredCapacity)
    {
        public Occupancy
        {
            Objects.requireNonNull(roomId, "roomId is required");
            Objects.requireNonNull(ownerType, "ownerType is required");
            Objects.requireNonNull(startsAt, "startsAt is required");
            Objects.requireNonNull(endsAt, "endsAt is required");
        }

        boolean overlaps(OffsetDateTime from, OffsetDateTime to)
        {
            return startsAt.isBefore(to) && endsAt.isAfter(from);
        }

        boolean isTeaching()
        {
            return !OwnerType.EXAM_SESSION.name().equals(ownerType);
        }
    }

    /** One active occupation of a person, used for invigilator checks. */
    public record PersonOccupancy(UUID personResourceId, UUID ownerId,
                                  OffsetDateTime startsAt, OffsetDateTime endsAt,
                                  String ownerType, UUID roomId)
    {
        public PersonOccupancy(UUID personResourceId, UUID ownerId,
                               OffsetDateTime startsAt, OffsetDateTime endsAt)
        {
            this(personResourceId, ownerId, startsAt, endsAt,
                    OwnerType.SESSION.name(), null);
        }

        boolean overlaps(OffsetDateTime from, OffsetDateTime to)
        {
            return startsAt.isBefore(to) && endsAt.isAfter(from);
        }

        boolean compatibleWithExamRoom(UUID candidateRoomId)
        {
            return OwnerType.EXAM_SESSION.name().equals(ownerType)
                    && candidateRoomId != null && candidateRoomId.equals(roomId);
        }
    }

    /**
     * One ranked room.
     *
     * @param usedPlaces places already used at the busiest overlapping
     *                   moment, capped at the room capacity
     * @param remainingPlaces exact places left for this session
     * @param conflicts overlapping occupations that explain the state,
     *                  teaching first, then by start time
     * @param dayOccupancies every occupation of the requested local day,
     *                       for the day timeline, self excluded
     */
    public record RoomOption(Room room, State state, int usedPlaces,
                             int remainingPlaces, List<Occupancy> conflicts,
                             List<Occupancy> dayOccupancies)
    {
        public boolean selectable()
        {
            return state == State.FREE || state == State.SHARED;
        }
    }

    /**
     * One concrete alternative slot.
     *
     * @param blockedInvigilatorIds current invigilators already booked at
     *                              that time, empty when the slot is clean
     */
    public record Proposal(Room room, OffsetDateTime startsAt, OffsetDateTime endsAt,
                           State state, int remainingPlaces,
                           List<Long> blockedInvigilatorIds)
    {
    }

    /**
     * Ranks every active room for one range: free rooms that fit first,
     * tightest capacity first, then shareable rooms, then blocked rooms.
     *
     * @param candidateCount known candidates, or null when not known yet
     *                       (only capacity and sharing are then judged)
     * @param excludingOwnerId exam session being rescheduled, ignored in
     *                         every occupation, or null
     */
    public static List<RoomOption> evaluate(List<Room> rooms,
                                            List<Occupancy> occupancies,
                                            OffsetDateTime startsAt,
                                            OffsetDateTime endsAt,
                                            Integer candidateCount,
                                            UUID excludingOwnerId,
                                            ZoneId zone)
    {
        List<RoomOption> options = new ArrayList<>();
        LocalDate day = startsAt.atZoneSameInstant(zone).toLocalDate();
        OffsetDateTime dayFrom = day.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime dayTo = day.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        for (Room room : rooms)
        {
            if (!room.active())
            {
                continue;
            }
            List<Occupancy> own = occupancies.stream()
                    .filter(occupancy -> occupancy.roomId().equals(room.id()))
                    .filter(occupancy -> excludingOwnerId == null
                            || !excludingOwnerId.equals(occupancy.ownerId()))
                    .toList();
            List<Occupancy> overlapping = own.stream()
                    .filter(occupancy -> occupancy.overlaps(startsAt, endsAt))
                    .sorted(Comparator.comparing(Occupancy::isTeaching).reversed()
                            .thenComparing(Occupancy::startsAt))
                    .toList();
            List<Occupancy> dayOccupancies = own.stream()
                    .filter(occupancy -> occupancy.overlaps(dayFrom, dayTo))
                    .sorted(Comparator.comparing(Occupancy::startsAt))
                    .toList();
            boolean teaching = overlapping.stream().anyMatch(Occupancy::isTeaching);
            int used = teaching ? room.capacity()
                    : Math.min(room.capacity(),
                            maxConcurrent(overlapping, startsAt, endsAt, room.capacity()));
            int remaining = Math.max(0, room.capacity() - used);
            State state;
            if (teaching)
            {
                state = State.COURSE;
            }
            else if (candidateCount != null && candidateCount > room.capacity())
            {
                state = State.TOO_SMALL;
            }
            else if (remaining == 0
                    || (candidateCount != null && candidateCount > remaining))
            {
                state = State.FULL;
            }
            else if (used > 0)
            {
                state = State.SHARED;
            }
            else
            {
                state = State.FREE;
            }
            options.add(new RoomOption(room, state, used, remaining,
                    overlapping, dayOccupancies));
        }
        options.sort(Comparator
                .comparingInt((RoomOption option) -> rank(option.state()))
                .thenComparingInt(option -> option.state() == State.SHARED
                        ? option.remainingPlaces() : option.room().capacity())
                .thenComparing(option -> option.room().code()));
        return List.copyOf(options);
    }

    private static int rank(State state)
    {
        return switch (state)
        {
            case FREE -> 0;
            case SHARED -> 1;
            case COURSE -> 2;
            case FULL -> 3;
            case TOO_SMALL -> 4;
        };
    }

    private static int maxConcurrent(List<Occupancy> overlapping,
                                     OffsetDateTime startsAt, OffsetDateTime endsAt,
                                     int roomCapacity)
    {
        List<OffsetDateTime> points = new ArrayList<>();
        points.add(startsAt);
        points.add(endsAt);
        overlapping.forEach(occupancy ->
        {
            points.add(occupancy.startsAt().isBefore(startsAt)
                    ? startsAt : occupancy.startsAt());
            points.add(occupancy.endsAt().isAfter(endsAt)
                    ? endsAt : occupancy.endsAt());
        });
        points.sort(Comparator.naturalOrder());
        int maximum = 0;
        for (int index = 0; index + 1 < points.size(); index++)
        {
            OffsetDateTime from = points.get(index);
            OffsetDateTime to = points.get(index + 1);
            if (!from.isBefore(to))
            {
                continue;
            }
            int used = overlapping.stream()
                    .filter(occupancy -> occupancy.overlaps(from, to))
                    .mapToInt(occupancy -> occupancy.requiredCapacity() > 0
                            ? occupancy.requiredCapacity() : roomCapacity)
                    .sum();
            maximum = Math.max(maximum, used);
        }
        return maximum;
    }

    /**
     * Proposes up to {@link #MAX_PROPOSALS} concrete alternative slots of
     * the same duration. Weekdays only, local start at or after
     * {@link #DAY_START}, local end at or before {@link #DAY_END}, never
     * in the past, within {@link #PROPOSAL_DAYS} days after the requested
     * day. Ranking: clean invigilators first, then earliest day, then
     * start closest to the requested time of day, then free before
     * shared, then tightest room. At most two proposals per day, and two
     * proposals in the same room on the same day never overlap.
     *
     * @param invigilatorResources current invigilators, person resource
     *                             id to person id, checked but never
     *                             silently dropped: a blocked slot is
     *                             returned flagged with the names to show
     * @param now current instant, proposals start strictly after it
     */
    public static List<Proposal> proposals(List<Room> rooms,
                                           List<Occupancy> occupancies,
                                           List<PersonOccupancy> personOccupancies,
                                           OffsetDateTime desiredStart,
                                           Duration duration,
                                           Integer candidateCount,
                                           UUID excludingOwnerId,
                                           Map<UUID, Long> invigilatorResources,
                                           OffsetDateTime now,
                                           ZoneId zone)
    {
        if (duration == null || duration.isZero() || duration.isNegative()
                || duration.compareTo(Duration.between(DAY_START, DAY_END)) > 0)
        {
            return List.of();
        }
        LocalDateTime desiredLocal = desiredStart.atZoneSameInstant(zone).toLocalDateTime();
        LocalDate firstDay = desiredLocal.toLocalDate();
        LocalDate today = now.atZoneSameInstant(zone).toLocalDate();
        if (firstDay.isBefore(today))
        {
            firstDay = today;
        }
        List<Proposal> feasible = new ArrayList<>();
        for (int offset = 0; offset <= PROPOSAL_DAYS; offset++)
        {
            LocalDate day = firstDay.plusDays(offset);
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY
                    || day.getDayOfWeek() == DayOfWeek.SUNDAY)
            {
                continue;
            }
            for (LocalTime time = DAY_START;
                 !time.plus(duration).isAfter(DAY_END);
                 time = time.plusMinutes(STEP_MINUTES))
            {
                LocalDateTime localStart = LocalDateTime.of(day, time);
                OffsetDateTime start = localStart.atZone(zone).toOffsetDateTime();
                if (!start.isAfter(now))
                {
                    continue;
                }
                OffsetDateTime end = start.plus(duration);
                for (RoomOption option : evaluate(rooms, occupancies, start, end,
                        candidateCount, excludingOwnerId, zone))
                {
                    if (!option.selectable())
                    {
                        continue;
                    }
                    List<Long> blocked = blockedInvigilators(personOccupancies,
                            invigilatorResources, start, end, excludingOwnerId,
                            option.room().id());
                    feasible.add(new Proposal(option.room(), start, end,
                            option.state(), option.remainingPlaces(), blocked));
                }
            }
        }
        feasible.sort(Comparator
                .comparing((Proposal proposal) -> !proposal.blockedInvigilatorIds().isEmpty())
                .thenComparing(proposal -> proposal.startsAt()
                        .atZoneSameInstant(zone).toLocalDate())
                .thenComparingLong(proposal -> Math.abs(Duration.between(
                        desiredLocal.toLocalTime(),
                        proposal.startsAt().atZoneSameInstant(zone).toLocalTime())
                        .toMinutes()))
                .thenComparingInt(proposal -> rank(proposal.state()))
                .thenComparingInt(proposal -> proposal.state() == State.SHARED
                        ? proposal.remainingPlaces() : proposal.room().capacity())
                .thenComparing(Proposal::startsAt)
                .thenComparing(proposal -> proposal.room().code()));
        List<Proposal> chosen = new ArrayList<>();
        Map<LocalDate, Integer> perDay = new HashMap<>();
        for (Proposal proposal : feasible)
        {
            if (chosen.size() >= MAX_PROPOSALS)
            {
                break;
            }
            LocalDate day = proposal.startsAt().atZoneSameInstant(zone).toLocalDate();
            if (perDay.getOrDefault(day, 0) >= 2)
            {
                continue;
            }
            boolean clashesChosen = chosen.stream().anyMatch(other ->
                    other.room().id().equals(proposal.room().id())
                            && other.startsAt().isBefore(proposal.endsAt())
                            && other.endsAt().isAfter(proposal.startsAt()));
            if (clashesChosen)
            {
                continue;
            }
            chosen.add(proposal);
            perDay.merge(day, 1, Integer::sum);
        }
        return List.copyOf(chosen);
    }

    private static List<Long> blockedInvigilators(
            List<PersonOccupancy> personOccupancies,
            Map<UUID, Long> invigilatorResources,
            OffsetDateTime start, OffsetDateTime end, UUID excludingOwnerId,
            UUID roomId)
    {
        if (invigilatorResources == null || invigilatorResources.isEmpty())
        {
            return List.of();
        }
        return personOccupancies.stream()
                .filter(occupancy -> invigilatorResources
                        .containsKey(occupancy.personResourceId()))
                .filter(occupancy -> excludingOwnerId == null
                        || !excludingOwnerId.equals(occupancy.ownerId()))
                .filter(occupancy -> occupancy.overlaps(start, end))
                .filter(occupancy -> !occupancy.compatibleWithExamRoom(roomId))
                .map(occupancy -> invigilatorResources.get(occupancy.personResourceId()))
                .distinct()
                .sorted()
                .toList();
    }
}
