package com.dess.assessment.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.dess.assessment.domain.SeatAssignment;
import com.dess.scheduling.domain.RoomLayout;

/**
 * @brief Optional automatic seat filling for one room plan.
 *
 * <p>Manual assignments are always kept. Automatic assignments are kept
 * too unless the caller explicitly asks to redo them. The simple cases
 * stay simple: alphabetical and row-by-row need no level information,
 * spaced spreads candidates in the room, and alternating levels only
 * changes anything when several groups or sessions are really present.
 * Candidates without a known group form their own plain group; no level
 * is invented for them.</p>
 */
public final class SeatAutoAssigner
{
    public enum Mode
    {
        ALPHABETICAL,
        ROW_BY_ROW,
        SPACED,
        ALTERNATE_LEVELS
    }

    /** One candidate to place; groupKey may be a session or group key. */
    public record Candidate(UUID sessionId, long personId, String groupKey, String sortKey)
    {
        public Candidate
        {
            Objects.requireNonNull(sessionId, "sessionId is required");
            groupKey = groupKey == null || groupKey.isBlank() ? "sans-groupe" : groupKey;
            sortKey = sortKey == null ? "" : sortKey;
        }
    }

    private SeatAutoAssigner()
    {
    }

    /**
     * Computes new automatic assignments. Existing assignments that must
     * stay are not returned again.
     *
     * @param layout room architecture, configured or default
     * @param candidates every candidate of the plan, seated or not
     * @param existing current assignments of the plan
     * @param mode filling mode
     * @param redoAutomatic true to recompute automatic seats, manual seats stay
     * @return proposed automatic assignments, seat order
     */
    public static List<SeatAssignment> assign(RoomLayout layout, List<Candidate> candidates,
                                              List<SeatAssignment> existing, Mode mode,
                                              boolean redoAutomatic)
    {
        Objects.requireNonNull(layout, "layout is required");
        Objects.requireNonNull(candidates, "candidates are required");
        Objects.requireNonNull(existing, "existing assignments are required");
        Objects.requireNonNull(mode, "mode is required");

        Map<String, SeatAssignment> existingByCandidate = new HashMap<>();
        Set<Integer> occupied = new HashSet<>();
        for (SeatAssignment assignment : existing)
        {
            if (!layout.isUsable(assignment.seatNumber()))
            {
                continue;
            }
            if (assignment.isManual() || !redoAutomatic)
            {
                existingByCandidate.put(key(assignment.sessionId(), assignment.personId()),
                        assignment);
                occupied.add(assignment.seatNumber());
            }
        }

        List<Candidate> toPlace = candidates.stream()
                .filter(candidate -> !existingByCandidate.containsKey(
                        key(candidate.sessionId(), candidate.personId())))
                .toList();
        if (toPlace.isEmpty())
        {
            return List.of();
        }

        List<Integer> freeSeats = layout.positions().stream()
                .map(RoomLayout.SeatPosition::seatNumber)
                .filter(layout::isUsable)
                .filter(seat -> !occupied.contains(seat))
                .toList();
        if (toPlace.size() > freeSeats.size())
        {
            throw new IllegalArgumentException("not enough usable seats: "
                    + freeSeats.size() + " free seats for " + toPlace.size() + " candidates");
        }

        Map<Integer, Candidate> placedBySeat = new HashMap<>();
        Map<String, Candidate> candidateByKey = new HashMap<>();
        candidates.forEach(candidate -> candidateByKey.put(
                key(candidate.sessionId(), candidate.personId()), candidate));
        existingByCandidate.values().forEach(assignment ->
        {
            Candidate candidate = candidateByKey.get(
                    key(assignment.sessionId(), assignment.personId()));
            if (candidate != null)
            {
                placedBySeat.put(assignment.seatNumber(), candidate);
            }
        });

        List<SeatAssignment> result = new ArrayList<>();
        switch (mode)
        {
            case ALPHABETICAL ->
            {
                List<Candidate> ordered = toPlace.stream()
                        .sorted(Comparator.comparing(Candidate::sortKey,
                                        String.CASE_INSENSITIVE_ORDER)
                                .thenComparingLong(Candidate::personId))
                        .toList();
                placeInSeatOrder(ordered, freeSeats, result);
            }
            case ROW_BY_ROW -> placeInSeatOrder(toPlace, freeSeats, result);
            case SPACED ->
            {
                List<Candidate> ordered = toPlace.stream()
                        .sorted(Comparator.comparing(Candidate::sortKey,
                                        String.CASE_INSENSITIVE_ORDER)
                                .thenComparingLong(Candidate::personId))
                        .toList();
                List<Integer> seats = spacedSeatOrder(layout, freeSeats, occupied);
                placeInSeatOrder(ordered, seats, result);
            }
            case ALTERNATE_LEVELS -> placeAlternating(layout, toPlace, freeSeats,
                    placedBySeat, result);
        }
        result.sort(Comparator.comparingInt(SeatAssignment::seatNumber));
        return List.copyOf(result);
    }

    private static void placeInSeatOrder(List<Candidate> ordered, List<Integer> seats,
                                         List<SeatAssignment> result)
    {
        for (int index = 0; index < ordered.size(); index++)
        {
            Candidate candidate = ordered.get(index);
            result.add(new SeatAssignment(candidate.sessionId(), candidate.personId(),
                    seats.get(index), SeatAssignment.Source.AUTOMATIC));
        }
    }

    private static List<Integer> spacedSeatOrder(RoomLayout layout, List<Integer> freeSeats,
                                                 Set<Integer> occupied)
    {
        List<Integer> remaining = new ArrayList<>(freeSeats);
        List<Integer> chosen = new ArrayList<>(occupied);
        List<Integer> order = new ArrayList<>();
        while (!remaining.isEmpty())
        {
            int best = remaining.get(0);
            double bestScore = -1;
            for (int seat : remaining)
            {
                double score;
                if (chosen.isEmpty())
                {
                    RoomLayout.SeatPosition position = layout.positionOf(seat);
                    score = position.row() + position.column() / 100.0;
                    score = -score;
                }
                else
                {
                    score = chosen.stream()
                            .mapToDouble(other -> distance(layout, seat, other))
                            .min().orElse(0);
                }
                if (score > bestScore)
                {
                    bestScore = score;
                    best = seat;
                }
            }
            remaining.remove(Integer.valueOf(best));
            chosen.add(best);
            order.add(best);
        }
        return order;
    }

    private static double distance(RoomLayout layout, int first, int second)
    {
        RoomLayout.SeatPosition a = layout.positionOf(first);
        RoomLayout.SeatPosition b = layout.positionOf(second);
        int row = a.row() - b.row();
        int column = a.column() - b.column();
        return Math.sqrt(row * row + column * column);
    }

    private static void placeAlternating(RoomLayout layout, List<Candidate> toPlace,
                                         List<Integer> freeSeats,
                                         Map<Integer, Candidate> placedBySeat,
                                         List<SeatAssignment> result)
    {
        Map<String, List<Candidate>> byGroup = new LinkedHashMap<>();
        toPlace.stream()
                .sorted(Comparator.comparing(Candidate::sortKey, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingLong(Candidate::personId))
                .forEach(candidate -> byGroup
                        .computeIfAbsent(candidate.groupKey(), ignored -> new ArrayList<>())
                        .add(candidate));
        Map<String, Integer> placedCounts = new HashMap<>();
        placedBySeat.values().forEach(candidate ->
                placedCounts.merge(candidate.groupKey(), 1, Integer::sum));

        for (int seat : freeSeats)
        {
            if (byGroup.values().stream().allMatch(List::isEmpty))
            {
                break;
            }
            Set<String> neighbourGroups = new HashSet<>();
            placedBySeat.forEach((otherSeat, candidate) ->
            {
                if (layout.areNeighbours(seat, otherSeat))
                {
                    neighbourGroups.add(candidate.groupKey());
                }
            });
            String chosenGroup = byGroup.entrySet().stream()
                    .filter(entry -> !entry.getValue().isEmpty())
                    .min(Comparator
                            .comparing((Map.Entry<String, List<Candidate>> entry) ->
                                    neighbourGroups.contains(entry.getKey()))
                            .thenComparingInt(entry -> placedCounts.getOrDefault(entry.getKey(), 0))
                            .thenComparing(entry -> -entry.getValue().size())
                            .thenComparing(Map.Entry::getKey))
                    .map(Map.Entry::getKey)
                    .orElseThrow();
            Candidate candidate = byGroup.get(chosenGroup).remove(0);
            placedBySeat.put(seat, candidate);
            placedCounts.merge(chosenGroup, 1, Integer::sum);
            result.add(new SeatAssignment(candidate.sessionId(), candidate.personId(), seat,
                    SeatAssignment.Source.AUTOMATIC));
        }
    }

    private static String key(UUID sessionId, long personId)
    {
        return sessionId + ":" + personId;
    }
}
