package com.dess.platform.web;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.academic.application.UnitScopeService;
import com.dess.scheduling.domain.Room;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Issue #314: a scoped account only sees the rooms of its unit subtree. */
class SchedulingScopeFilterTest
{
    private static UnitScopeService scopesUnderFacSciences()
    {
        Set<String> inside = Set.of("fac-sciences", "dep-info", "dep-math");
        return (UnitScopeService) Proxy.newProxyInstance(
                UnitScopeService.class.getClassLoader(),
                new Class<?>[]{UnitScopeService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "unitInScope" -> inside.contains(args[0]);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Room room(String code, String owningUnitId)
    {
        return new Room(UUID.randomUUID(), code, code, 30, true, null, owningUnitId);
    }

    @Test
    void scopedAccountSeesOnlyItsSubtreeAndUnownedRooms()
    {
        List<Room> rooms = List.of(
                room("A1", "fac-sciences"), room("A2", "dep-info"), room("B1", "fac-droit"),
                room("C1", null));

        List<String> kept = SchedulingServlet.scopedRooms(rooms, "fac-sciences",
                scopesUnderFacSciences()).stream().map(Room::code).toList();

        assertEquals(List.of("A1", "A2", "C1"), kept);
    }

    @Test
    void unscopedAccountSeesEveryRoom()
    {
        List<Room> rooms = List.of(room("A1", "fac-sciences"), room("B1", "fac-droit"));

        assertEquals(rooms, SchedulingServlet.scopedRooms(rooms, null, scopesUnderFacSciences()));
        assertEquals(rooms, SchedulingServlet.scopedRooms(rooms, "fac-sciences", null));
    }
}
