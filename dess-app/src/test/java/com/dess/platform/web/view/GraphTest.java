package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief The graph places children under their parent and survives cycles and missing parents.
 */
class GraphTest
{
    private static Graph.Item item(String id, String parent, List<String> others, boolean selected)
    {
        return new Graph.Item(id, parent, others, "Label " + id, "sub", "#" + id, "#add-" + id, "Add", "+ Child", selected);
    }

    @Test
    void childrenSitBelowAndCenteredUnderTheirParent()
    {
        Graph graph = Graph.layout(List.of(item("A", null, List.of(), false), item("B", "A", List.of(), false),
                                           item("C", "A", List.of(), true)));
        Graph.Node a = graph.getNodes().get(0);
        Graph.Node b = graph.getNodes().get(1);
        Graph.Node c = graph.getNodes().get(2);

        assertEquals(b.y(), c.y());
        assertTrue(b.y() > a.y());
        assertEquals((b.x() + c.x()) / 2, a.x());
        assertEquals(2, graph.getEdges().size());
        assertTrue(graph.getEdges().stream().allMatch(Graph.Edge::highlighted) == false);
        assertTrue(graph.getAddX() > c.x());
        assertTrue(graph.getWidth() > graph.getAddX());
    }

    @Test
    void extraParentsAddEdgesAndCyclesOrMissingParentsBecomeRoots()
    {
        Graph graph = Graph.layout(List.of(item("A", null, List.of(), false), item("B", null, List.of(), false),
                                           item("C", "A", List.of("B"), false), item("X", "Y", List.of(), false),
                                           item("P", "Q", List.of(), false), item("Q", "P", List.of(), false)));

        assertEquals(6, graph.getNodes().size());
        assertEquals(graph.getNodes().get(0).y(), graph.getNodes().get(3).y());
        assertEquals(4, graph.getEdges().size());
    }

    @Test
    void longLabelsAreShortened()
    {
        Graph graph = Graph.layout(List.of(new Graph.Item("A", null, List.of(), "A very long name for a faculty unit",
                                                          "", "#", null, "", null, false)));

        assertTrue(graph.getNodes().get(0).label().endsWith("…"));
        assertEquals("A very long name for a faculty unit", graph.getNodes().get(0).fullName());
    }

    @Test
    void childrenHangBelowTheAddButtonOfTheirParent()
    {
        Graph graph = Graph.layout(List.of(item("A", null, List.of(), false), item("B", "A", List.of(), false)));
        Graph.Node a = graph.getNodes().get(0);

        assertEquals(a.getCenterX(), a.getPillX() + a.getPillWidth() / 2);
        assertTrue(a.getPillY() > a.getStemTop());
        assertTrue(graph.getEdges().get(0).path().startsWith("M" + a.getCenterX() + "," + (a.getPillY() + a.getPillHeight())));
    }

    @Test
    void extraLinesMakeEveryNodeTallerAndMoveTheButtonDown()
    {
        Graph plain = Graph.layout(List.of(item("A", null, List.of(), false)));
        Graph withLines = Graph.layout(List.of(
            new Graph.Item("A", null, List.of(), "Faculty", "FACULTY", "#", "#add", "Add", "+ Child", false,
                           List.of("Dean · dean *", "E-mail · email")),
            item("B", null, List.of(), false)));

        assertTrue(withLines.getNodeHeight() > plain.getNodeHeight());
        assertEquals(withLines.getNodeHeight(), withLines.getNodes().get(1).height());
        assertEquals(List.of("Dean · dean *", "E-mail · email"), withLines.getNodes().get(0).lines());
        assertTrue(withLines.getNodes().get(0).getPillY() > plain.getNodes().get(0).getPillY());
    }
}
