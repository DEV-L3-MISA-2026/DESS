package com.dess.platform.web;

import com.dess.academic.domain.StudentGroup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tree order of the groups page (GRP-3): parents first, siblings by name. */
class GroupTreeTest
{
    private static final long PERIOD = 7L;

    @Test
    void parentsComeBeforeChildrenAndSiblingsAreSortedByName()
    {
        StudentGroup b = group("B", null);
        StudentGroup a = group("A", null);
        StudentGroup a2 = group("A2", a.id());
        StudentGroup a1 = group("A1", a.id());
        StudentGroup a21 = group("A21", a2.id());

        List<GroupTree.Node> nodes = GroupTree.ordered(List.of(a21, b, a2, a1, a));

        assertEquals(List.of("A", "A1", "A2", "A21", "B"),
                nodes.stream().map(node -> node.group().name()).toList());
        assertEquals(List.of(0, 1, 1, 2, 0), nodes.stream().map(GroupTree.Node::depth).toList());
        assertEquals("A › A2 › A21", nodes.get(3).path());
        assertEquals("A2", nodes.get(3).parentName());
        assertEquals(2, nodes.get(0).childCount());
    }

    @Test
    void aGroupWhoseParentIsMissingIsShownAtTheTop()
    {
        StudentGroup orphan = group("Orphan", UUID.randomUUID());

        List<GroupTree.Node> nodes = GroupTree.ordered(List.of(orphan));

        assertEquals(1, nodes.size());
        assertEquals(0, nodes.get(0).depth());
        assertEquals(null, nodes.get(0).parentName());
    }

    private static StudentGroup group(String name, UUID parentId)
    {
        return new StudentGroup(name, name, "unit", PERIOD, parentId);
    }
}
