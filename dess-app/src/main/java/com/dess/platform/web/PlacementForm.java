package com.dess.platform.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dess.assessment.domain.PlacementMode;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Placement chosen at session creation or request time.
 *
 * <p>Free placement is explicit. Assigned placement keeps manual seats,
 * automatic filling completes the other eligible candidates in order,
 * skipping blocked seats and seats already taken in a shared room.</p>
 */
final class PlacementForm
{
    record Proposal(PlacementMode mode, Map<Long, Integer> seats,
                    List<Integer> blockedSeats)
    {
    }

    private PlacementForm()
    {
    }

    static Proposal parse(HttpServletRequest request, List<Long> candidateIds,
                          Set<Integer> occupiedSeats)
    {
        PlacementMode mode = "FREE".equals(Web.param(request, "placementMode"))
                ? PlacementMode.FREE : PlacementMode.ASSIGNED;
        List<Integer> blocked = parseSeats(Web.param(request, "blockedSeats"));
        if (mode == PlacementMode.FREE)
        {
            return new Proposal(mode, Map.of(), blocked);
        }
        Map<Long, Integer> seats = new LinkedHashMap<>();
        for (Long candidateId : candidateIds)
        {
            String value = Web.param(request, "seat-" + candidateId);
            if (value != null && !value.isBlank())
            {
                seats.put(candidateId, Integer.parseInt(value.trim()));
            }
        }
        if ("on".equals(Web.param(request, "placementAuto"))
                || "true".equals(Web.param(request, "placementAuto")))
        {
            Set<Integer> taken = new java.util.HashSet<>(blocked);
            taken.addAll(seats.values());
            if (occupiedSeats != null)
            {
                taken.addAll(occupiedSeats);
            }
            int seat = 1;
            for (Long candidateId : candidateIds)
            {
                if (seats.containsKey(candidateId))
                {
                    continue;
                }
                while (taken.contains(seat))
                {
                    seat++;
                }
                seats.put(candidateId, seat);
                taken.add(seat);
            }
        }
        return new Proposal(mode, seats, blocked);
    }

    static List<Integer> parseSeats(String value)
    {
        List<Integer> seats = new ArrayList<>();
        if (value == null || value.isBlank())
        {
            return seats;
        }
        for (String part : value.split("[,; ]+"))
        {
            if (!part.isBlank())
            {
                seats.add(Integer.parseInt(part.trim()));
            }
        }
        return seats;
    }
}
