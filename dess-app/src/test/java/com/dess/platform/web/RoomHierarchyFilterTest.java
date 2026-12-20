package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.scheduling.domain.Room;

class RoomHierarchyFilterTest
{
    private static OrganizationalUnit unit(String id, String name, String type,
                                           String parent)
    {
        return new OrganizationalUnit(id, id.toUpperCase(), name, "", type,
                parent, Map.of());
    }

    private static final Map<String, OrganizationalUnit> UNITS = Map.ofEntries(
            Map.entry("ua", unit("ua", "Universite", "UNIVERSITE", null)),
            Map.entry("sciences", unit("sciences", "Faculte des Sciences",
                    "FACULTE", "ua")),
            Map.entry("info", unit("info", "Mention Informatique", "MENTION",
                    "sciences")),
            Map.entry("info-l3", unit("info-l3", "L3", "NIVEAU", "info")),
            Map.entry("info-l3-dev", unit("info-l3-dev",
                    "Parcours Developpement", "PARCOURS", "info-l3")),
            Map.entry("info-l3-dev-a", unit("info-l3-dev-a", "Salle TP A",
                    "PARCOURS", "info-l3-dev")),
            Map.entry("degs", unit("degs", "Faculte DEGS", "FACULTE", "ua")),
            Map.entry("lycee", unit("lycee", "Lycee", "LYCEE", null)),
            Map.entry("lycee-seconde", unit("lycee-seconde", "Seconde",
                    "NIVEAU", "lycee")),
            Map.entry("college", unit("college", "College", "COLLEGE", null)));

    private static HierarchyService hierarchy()
    {
        return (HierarchyService) Proxy.newProxyInstance(
                RoomHierarchyFilterTest.class.getClassLoader(),
                new Class<?>[] { HierarchyService.class },
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getById" -> Optional.ofNullable(UNITS.get(args[0]));
                    case "getPath" -> path((String) args[0]);
                    default -> throw new UnsupportedOperationException(
                            method.getName());
                });
    }

    private static List<OrganizationalUnit> path(String id)
    {
        java.util.ArrayList<OrganizationalUnit> out = new java.util.ArrayList<>();
        String current = id;
        while (current != null && UNITS.containsKey(current))
        {
            out.add(0, UNITS.get(current));
            current = UNITS.get(current).parentId();
        }
        if (out.isEmpty())
        {
            throw new IllegalArgumentException("unknown unit");
        }
        return out;
    }

    private static Room room(String code, String unitId)
    {
        return new Room(UUID.randomUUID(), code, "Salle " + code, 40, true,
                null, unitId);
    }

    private static AssessmentHierarchyService.Path examPath()
    {
        return new AssessmentHierarchyService.Path(UUID.randomUUID(),
                UUID.randomUUID(), "DEV-L3-GROUPE-1", "L3 Developpement, Groupe 1",
                path("info-l3-dev"));
    }

    @Test
    void everyRoomIsFetchedBranchFirst()
    {
        Room faculty = room("AMPHI-SCIENCES", "sciences");
        Room mention = room("INFO-1", "info");
        Room leaf = room("DEV-1", "info-l3-dev");
        Room belowLeaf = room("TP-A", "info-l3-dev-a");
        Room otherFaculty = room("DEGS-1", "degs");
        Room unattached = room("LIBRE-1", null);
        Room removedUnit = room("VIEILLE-1", "unite-supprimee");

        var scope = RoomHierarchyFilter.visible(
                List.of(faculty, mention, leaf, belowLeaf, otherFaculty,
                        unattached, removedUnit),
                List.of(examPath()), hierarchy(), null, false, null);

        assertEquals(List.of("AMPHI-SCIENCES", "INFO-1", "DEV-1", "TP-A",
                        "DEGS-1", "LIBRE-1", "VIEILLE-1"),
                scope.rooms().stream().map(Room::code).toList());
        assertTrue(scope.anyLinked());
        assertFalse(scope.onlyHierarchy());
    }

    @Test
    void onlyHierarchyFilterIsOptional()
    {
        Room linked = room("INFO-1", "info");
        Room other = room("DEGS-1", "degs");
        var all = RoomHierarchyFilter.visible(List.of(other, linked),
                List.of(examPath()), hierarchy(), null, false, null);
        assertEquals(List.of("INFO-1", "DEGS-1"),
                all.rooms().stream().map(Room::code).toList());

        var only = RoomHierarchyFilter.visible(List.of(other, linked),
                List.of(examPath()), hierarchy(), null, true, null);
        assertEquals(List.of("INFO-1"),
                only.rooms().stream().map(Room::code).toList());
        assertTrue(only.onlyHierarchy());
    }

    @Test
    void scopedAccountStaysInItsBranch()
    {
        Room sciences = room("SCI-1", "sciences");
        Room degs = room("DEGS-1", "degs");
        Room unattached = room("LIBRE-1", null);
        var scope = RoomHierarchyFilter.visible(
                List.of(sciences, degs, unattached), List.of(examPath()),
                hierarchy(), "sciences", false, null);
        assertEquals(List.of("SCI-1"),
                scope.rooms().stream().map(Room::code).toList());
    }

    @Test
    void alreadyChosenRoomStaysVisible()
    {
        Room other = room("DEGS-1", "degs");
        var scope = RoomHierarchyFilter.visible(List.of(other),
                List.of(examPath()), hierarchy(), null, false,
                other.id().toString());
        assertEquals(1, scope.rooms().size());
        assertTrue(RoomHierarchyFilter.contains(scope, other.id().toString()));
    }

    @Test
    void lyceeAndCollegeUseTheSameGenericRule()
    {
        var lyceePath = new AssessmentHierarchyService.Path(UUID.randomUUID(),
                UUID.randomUUID(), "2NDE-1", "Seconde, Groupe 1",
                path("lycee-seconde"));
        Room lyceeRoom = room("LYC-1", "lycee");
        Room collegeRoom = room("COL-1", "college");
        var scope = RoomHierarchyFilter.visible(List.of(lyceeRoom, collegeRoom),
                List.of(lyceePath), hierarchy(), null, false, null);
        assertEquals(List.of("LYC-1", "COL-1"),
                scope.rooms().stream().map(Room::code).toList());
    }
}
