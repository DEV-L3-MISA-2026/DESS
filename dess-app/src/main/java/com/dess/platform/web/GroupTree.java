package com.dess.platform.web;

import com.dess.academic.domain.StudentGroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Orders the groups of one period as a tree (task GRP-3): each parent comes before its
 * children, and siblings are sorted by name.
 */
final class GroupTree
{
    /**
     * One group in tree order.
     *
     * @param group      the group
     * @param depth      0 for a top-level group
     * @param path       names from the top-level group down to this one, joined by " › "
     * @param parentName name of the parent group, or null
     * @param childCount number of direct child groups
     */
    record Node(StudentGroup group, int depth, String path, String parentName, int childCount)
    {
    }

    private static final Comparator<StudentGroup> BY_NAME =
            Comparator.comparing(StudentGroup::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(StudentGroup::code);

    private GroupTree()
    {
    }

    /**
     * @param groups groups of one period
     * @return every group once, parents before children
     */
    static List<Node> ordered(List<StudentGroup> groups)
    {
        Map<UUID, StudentGroup> byId = new HashMap<>();
        groups.forEach(group -> byId.put(group.id(), group));
        Map<UUID, List<StudentGroup>> children = new HashMap<>();
        List<StudentGroup> roots = new ArrayList<>();
        for (StudentGroup group : groups)
        {
            // A parent outside the list (another period, or removed) makes the group a root.
            if (group.parentId() != null && byId.containsKey(group.parentId()))
            {
                children.computeIfAbsent(group.parentId(), key -> new ArrayList<>()).add(group);
            }
            else
            {
                roots.add(group);
            }
        }

        List<Node> nodes = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        roots.sort(BY_NAME);
        for (StudentGroup root : roots)
        {
            visit(root, 0, null, children, nodes, seen);
        }
        return nodes;
    }

    private static void visit(StudentGroup group, int depth, Node parent,
                              Map<UUID, List<StudentGroup>> children, List<Node> nodes,
                              Set<UUID> seen)
    {
        if (!seen.add(group.id()))
        {
            return;
        }
        List<StudentGroup> kids = new ArrayList<>(children.getOrDefault(group.id(), List.of()));
        kids.sort(BY_NAME);
        Node node = new Node(group, depth,
                parent == null ? group.name() : parent.path() + " › " + group.name(),
                parent == null ? null : parent.group().name(), kids.size());
        nodes.add(node);
        for (StudentGroup kid : kids)
        {
            visit(kid, depth + 1, node, children, nodes, seen);
        }
    }
}
