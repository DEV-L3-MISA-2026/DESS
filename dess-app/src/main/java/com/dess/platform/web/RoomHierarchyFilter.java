package com.dess.platform.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.scheduling.domain.Room;
import com.dess.shared.i18n.Messages;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Which rooms an exam room picker may fetch.
 *
 * <p>A room belongs to one institution unit: a faculty, a mention, a
 * parcours, a school level, any branch of the generic tree (university,
 * lycee and college share this code). An exam belongs to the branch of
 * its course and group. By default the picker fetches only the rooms of
 * that branch: rooms attached to an ancestor of the exam leaf (a faculty
 * room shared by its mentions), to the leaf itself, or below the leaf.
 * Rooms of another faculty and unattached rooms are never fetched in
 * silence. Widening to every room is explicit and only for accounts the
 * caller authorizes; a scoped account stays inside its own branch even
 * when widening. The room already chosen for an existing session stays
 * visible so a reschedule never loses it.</p>
 */
final class RoomHierarchyFilter
{
    /** Rooms to show, plus how the scope was decided. */
    record Scope(List<Room> rooms, boolean widened, boolean anyLinked,
                 String branchLabel)
    {
    }

    private RoomHierarchyFilter()
    {
    }

    /** Explicit widening request, never a default. */
    static boolean widenRequested(HttpServletRequest request)
    {
        return "all".equals(Web.param(request, "roomsScope"));
    }

    /** One line naming the fetched scope, empty when nothing is linked. */
    static String scopeNotice(Scope scope)
    {
        if (scope.widened())
        {
            return Messages.get("roomAvailability.widenedScope");
        }
        return scope.branchLabel().isBlank() ? ""
                : Messages.get("roomAvailability.linkedScope",
                        scope.branchLabel());
    }

    /** True when a submitted room is inside the fetched scope. */
    static boolean contains(Scope scope, String roomId)
    {
        return roomId != null && scope.rooms().stream()
                .anyMatch(room -> room.id().toString().equals(roomId));
    }

    static Scope visible(List<Room> allRooms,
                         List<AssessmentHierarchyService.Path> paths,
                         HierarchyService hierarchy, String scopeUnitId,
                         boolean widenRequested, boolean widenAllowed,
                         String selectedRoomId)
    {
        List<Room> all = allRooms == null ? List.of() : allRooms;
        Set<String> branchUnits = new LinkedHashSet<>();
        Set<String> leafUnits = new LinkedHashSet<>();
        String branchLabel = "";
        if (paths != null)
        {
            for (AssessmentHierarchyService.Path path : paths)
            {
                path.units().forEach(unit -> branchUnits.add(unit.id()));
                if (path.leafUnitId() != null)
                {
                    leafUnits.add(path.leafUnitId());
                }
                if (branchLabel.isBlank())
                {
                    branchLabel = path.label();
                }
            }
        }
        boolean widened = widenRequested && widenAllowed;
        String scope = scopeUnitId == null || scopeUnitId.isBlank()
                ? null : scopeUnitId.trim();
        List<Room> linked = all.stream()
                .filter(room -> inExamBranch(room, branchUnits, leafUnits,
                        hierarchy))
                .toList();
        List<Room> shown;
        if (widened)
        {
            shown = scope == null ? new ArrayList<>(all)
                    : all.stream()
                            .filter(room -> inScopeBranch(room, scope,
                                    hierarchy))
                            .collect(Collectors.toCollection(ArrayList::new));
        }
        else
        {
            shown = linked.stream()
                    .filter(room -> scope == null
                            || inScopeBranch(room, scope, hierarchy))
                    .collect(Collectors.toCollection(ArrayList::new));
        }
        if (selectedRoomId != null && !selectedRoomId.isBlank()
                && shown.stream().noneMatch(
                        room -> room.id().toString().equals(selectedRoomId)))
        {
            all.stream()
                    .filter(room -> room.id().toString().equals(selectedRoomId))
                    .findFirst().ifPresent(shown::add);
        }
        return new Scope(List.copyOf(shown), widened, !linked.isEmpty(),
                branchLabel);
    }

    /** True when the room unit is on, above or below the exam branch. */
    static boolean inExamBranch(Room room, Set<String> branchUnits,
                                Set<String> leafUnits,
                                HierarchyService hierarchy)
    {
        String unit = room.owningUnitId();
        if (unit == null || branchUnits.isEmpty())
        {
            return false;
        }
        if (branchUnits.contains(unit))
        {
            return true;
        }
        // Below the leaf: the leaf is on the path of the room unit.
        return pathIds(unit, hierarchy).stream().anyMatch(leafUnits::contains);
    }

    /** True when the room unit and the account scope share one branch. */
    static boolean inScopeBranch(Room room, String scopeUnitId,
                                 HierarchyService hierarchy)
    {
        String unit = room.owningUnitId();
        if (unit == null || scopeUnitId == null)
        {
            return false;
        }
        if (unit.equals(scopeUnitId))
        {
            return true;
        }
        return pathIds(unit, hierarchy).contains(scopeUnitId)
                || pathIds(scopeUnitId, hierarchy).contains(unit);
    }

    /** Owning unit display name per room, empty when unattached. */
    static Map<UUID, String> unitLabels(List<Room> rooms,
                                        HierarchyService hierarchy)
    {
        if (hierarchy == null)
        {
            return Map.of();
        }
        return rooms.stream()
                .filter(room -> room.owningUnitId() != null)
                .collect(Collectors.toMap(Room::id,
                        room -> hierarchy.getById(room.owningUnitId())
                                .map(OrganizationalUnit::name).orElse(""),
                        (first, second) -> first));
    }

    private static List<String> pathIds(String unitId,
                                        HierarchyService hierarchy)
    {
        if (hierarchy == null || unitId == null)
        {
            return List.of();
        }
        try
        {
            return hierarchy.getPath(unitId).stream()
                    .map(OrganizationalUnit::id).toList();
        }
        catch (RuntimeException exception)
        {
            // A room attached to a unit removed from the tree matches
            // nothing instead of breaking the picker.
            return List.of();
        }
    }
}
