package com.dess.platform.web.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @brief Server-side layout of a node graph drawn as SVG.
 *
 * <p>Each item has at most one layout parent, so the layout is a tree: children sit centered under
 * their parent. Other parent links are drawn as extra edges. An item whose parent is missing, or
 * that sits in a cycle, is placed as a root. A dashed "add" node ends the first row.</p>
 *
 * <p>The "+" control of a node hangs under it on a short line, as a labelled button. The edges to
 * its children start below that button, so the button reads as the place where children grow.</p>
 *
 * <p>Every node and every "+" control is a link, so the graph works with the keyboard and without
 * JavaScript.</p>
 */
public final class Graph
{
    public static final int NODE_WIDTH = 184;
    public static final int NODE_HEIGHT = 56;
    private static final int H_GAP = 40;
    private static final int V_GAP = 88;
    private static final int STEM = 12;
    private static final int PILL_HEIGHT = 26;
    private static final int PILL_CHAR = 7;
    private static final int PILL_PADDING = 24;
    private static final int MARGIN = 24;
    private static final int LABEL_MAX = 22;
    private static final int SUB_MAX = 28;
    private static final int LINE_HEIGHT = 16;
    private static final int LINES_PADDING = 6;

    /**
     * @brief One item to place.
     *
     * @param id            unique identifier
     * @param parentId      layout parent, or {@code null} for a root
     * @param otherParents  other parents, drawn as extra edges
     * @param label         first line
     * @param sub           second line
     * @param href          link of the node
     * @param addHref       link of its "+" control, or {@code null} for none
     * @param addLabel      accessible name of the "+" control
     * @param addText       visible text of the "+" control, for example "+ Department"
     * @param selected      {@code true} for the selected node
     * @param lines         extra lines under the sub line, for example the attributes of a type
     */
    public record Item(String id, String parentId, List<String> otherParents, String label, String sub,
                       String href, String addHref, String addLabel, String addText, boolean selected,
                       List<String> lines)
    {
        /**
         * Creates an item without extra lines.
         */
        public Item(String id, String parentId, List<String> otherParents, String label, String sub, String href,
                    String addHref, String addLabel, String addText, boolean selected)
        {
            this(id, parentId, otherParents, label, sub, href, addHref, addLabel, addText, selected, List.of());
        }
    }

    /**
     * @brief One placed node.
     *
     * @param label    first line, shortened to fit
     * @param sub      second line, shortened to fit
     * @param fullName full label and sub line, used as accessible name and tooltip
     * @param href     link of the node
     * @param addHref  link of its "+" control, or {@code null}
     * @param addLabel accessible name of the "+" control
     * @param addText  visible text of the "+" control
     * @param selected {@code true} for the selected node
     * @param x        left coordinate
     * @param y        top coordinate
     * @param height   height of the node box; every node of one graph has the same height
     * @param lines    extra lines, shortened to fit
     */
    public record Node(String label, String sub, String fullName, String href, String addHref, String addLabel,
                       String addText, boolean selected, int x, int y, int height, List<String> lines)
    {
        /** @return x of the line and of the button center */
        public int getCenterX()
        {
            return x + NODE_WIDTH / 2;
        }

        /** @return top of the line, at the bottom of the node */
        public int getStemTop()
        {
            return y + height;
        }

        /** @return top of the button */
        public int getPillY()
        {
            return y + height + STEM;
        }

        /** @return height of the button */
        public int getPillHeight()
        {
            return PILL_HEIGHT;
        }

        /** @return width of the button, from its text */
        public int getPillWidth()
        {
            return Math.min(NODE_WIDTH, PILL_PADDING + PILL_CHAR * (addText == null ? 1 : addText.length()));
        }

        /** @return left of the button */
        public int getPillX()
        {
            return getCenterX() - getPillWidth() / 2;
        }

        /** @return baseline of the button text */
        public int getPillTextY()
        {
            return getPillY() + 17;
        }
    }

    /**
     * @brief One edge, as an SVG path.
     *
     * @param path        SVG path data
     * @param highlighted {@code true} when it touches the selected node
     */
    public record Edge(String path, boolean highlighted)
    {
    }

    private final List<Node> nodes;
    private final List<OutlineRow> outline;
    private final List<Edge> edges;
    private final int addX;
    private final int addY;
    private final int width;
    private final int height;
    private final int nodeHeight;

    private Graph(List<Node> nodes, List<OutlineRow> outline, List<Edge> edges, int addX, int addY, int width,
                  int height, int nodeHeight)
    {
        this.outline = List.copyOf(outline);
        this.nodeHeight = nodeHeight;
        this.nodes = List.copyOf(nodes);
        this.edges = List.copyOf(edges);
        this.addX = addX;
        this.addY = addY;
        this.width = width;
        this.height = height;
    }

    /**
     * Places the items.
     *
     * @param items items in display order
     * @return the placed graph
     */
    public static Graph layout(List<Item> items)
    {
        Map<String, Item> byId = new LinkedHashMap<>();
        items.forEach(item -> byId.put(item.id(), item));

        Map<String, List<Item>> children = new HashMap<>();
        Set<String> placed = new HashSet<>();
        List<Box> roots = new ArrayList<>();

        for (Item item : items)
        {
            if (item.parentId() != null && byId.containsKey(item.parentId()))
            {
                children.computeIfAbsent(item.parentId(), key -> new ArrayList<>()).add(item);
            }
        }

        for (Item item : items)
        {
            if (item.parentId() == null || !byId.containsKey(item.parentId()))
            {
                roots.add(build(item, children, placed));
            }
        }

        // Items left over sit in a cycle; start a new root from each of them.
        for (Item item : items)
        {
            if (!placed.contains(item.id()))
            {
                roots.add(build(item, children, placed));
            }
        }

        int cursor = MARGIN;
        Map<String, int[]> positions = new HashMap<>();
        int maxLines = items.stream().mapToInt(item -> item.lines() == null ? 0 : item.lines().size()).max().orElse(0);
        // One height for every node keeps the rows straight.
        int nodeHeight = NODE_HEIGHT + (maxLines == 0 ? 0 : LINES_PADDING + maxLines * LINE_HEIGHT);

        for (Box root : roots)
        {
            measure(root);
            place(root, cursor, 0, nodeHeight, positions);
            cursor += root.width + H_GAP;
        }

        int addX = cursor;
        int addY = MARGIN;
        int width = addX + NODE_WIDTH + MARGIN;
        int height = MARGIN * 2 + nodeHeight;
        List<Node> nodes = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        String selectedId = items.stream().filter(Item::selected).map(Item::id).findFirst().orElse(null);

        for (Item item : items)
        {
            int[] at = positions.get(item.id());
            height = Math.max(height, at[1] + nodeHeight + STEM + PILL_HEIGHT + MARGIN);
            List<String> lines = item.lines() == null ? List.of()
                : item.lines().stream().map(line -> clip(line, SUB_MAX)).toList();
            String full = item.sub() == null || item.sub().isEmpty() ? item.label() : item.label() + ", " + item.sub();
            nodes.add(new Node(clip(item.label(), LABEL_MAX), clip(item.sub(), SUB_MAX), full, item.href(),
                               item.addHref(), item.addLabel(), clip(item.addText(), SUB_MAX), item.selected(),
                               at[0], at[1], nodeHeight, lines));

            List<String> parents = new ArrayList<>();

            if (item.parentId() != null)
            {
                parents.add(item.parentId());
            }

            if (item.otherParents() != null)
            {
                parents.addAll(item.otherParents());
            }

            for (String parentId : parents)
            {
                int[] from = positions.get(parentId);

                if (from != null)
                {
                    boolean highlighted = item.id().equals(selectedId) || parentId.equals(selectedId);
                    boolean button = byId.get(parentId).addHref() != null;
                    edges.add(new Edge(path(from, at, nodeHeight, button), highlighted));
                }
            }
        }

        List<OutlineRow> outline = new ArrayList<>();
        for (Box root : roots)
        {
            outline(root, 0, byId, outline);
        }

        return new Graph(nodes, outline, edges, addX, addY, width, height, nodeHeight);
    }

    /**
     * Lists a box and its descendants in reading order, for the list shown on small screens.
     */
    private static void outline(Box box, int depth, Map<String, Item> byId, List<OutlineRow> rows)
    {
        Item item = byId.get(box.id);
        rows.add(new OutlineRow(depth, item.label(), item.sub() == null ? "" : item.sub(), item.href(),
                                item.selected(), item.lines() == null ? List.of() : List.copyOf(item.lines())));

        for (Box child : box.children)
        {
            outline(child, depth + 1, byId, rows);
        }
    }

    /**
     * @return the same hierarchy as a list in reading order, with the depth of each row
     */
    public List<OutlineRow> getOutline()
    {
        return outline;
    }

    /**
     * One row of the list that replaces the graph on small screens (INST-2). It carries the full
     * texts, which the graph clips to fit its boxes.
     *
     * @param depth    0 for a root, 1 for its children, and so on
     * @param label    name of the node
     * @param sub      second line, may be empty
     * @param href     link that selects the node
     * @param selected {@code true} for the selected node
     * @param lines    detail lines
     */
    public record OutlineRow(int depth, String label, String sub, String href, boolean selected, List<String> lines)
    {
        /** @return left indent in design spacing steps, capped so deep trees stay readable */
        public int getIndent()
        {
            return Math.min(depth, 6);
        }
    }

    private static Box build(Item item, Map<String, List<Item>> children, Set<String> placed)
    {
        Box box = new Box(item.id());
        placed.add(item.id());

        for (Item child : children.getOrDefault(item.id(), List.of()))
        {
            if (!placed.contains(child.id()))
            {
                box.children.add(build(child, children, placed));
            }
        }

        return box;
    }

    private static int measure(Box box)
    {
        int total = 0;

        for (int index = 0; index < box.children.size(); index++)
        {
            total += (index > 0 ? H_GAP : 0) + measure(box.children.get(index));
        }

        box.width = Math.max(NODE_WIDTH, total);

        return box.width;
    }

    private static void place(Box box, int left, int depth, int nodeHeight, Map<String, int[]> positions)
    {
        int y = MARGIN + depth * (nodeHeight + V_GAP);
        int cursor = left;
        int first = -1;
        int last = -1;

        for (Box child : box.children)
        {
            place(child, cursor, depth + 1, nodeHeight, positions);
            int childX = positions.get(child.id)[0];
            first = first < 0 ? childX : first;
            last = childX;
            cursor += child.width + H_GAP;
        }

        int x = box.children.isEmpty()
            ? left + (box.width - NODE_WIDTH) / 2
            : (first + last) / 2;
        positions.put(box.id, new int[]{x, y});
    }

    private static String path(int[] from, int[] to, int nodeHeight, boolean fromButton)
    {
        int x1 = from[0] + NODE_WIDTH / 2;
        // Children hang from the "+" button when the parent has one.
        int y1 = from[1] + nodeHeight + (fromButton ? STEM + PILL_HEIGHT : 0);
        int x2 = to[0] + NODE_WIDTH / 2;
        int y2 = to[1];
        int bend = Math.max(16, Math.abs(y2 - y1) / 2);

        return "M" + x1 + "," + y1 + " C" + x1 + "," + (y1 + bend) + " " + x2 + "," + (y2 - bend) + " " + x2 + "," + y2;
    }

    private static String clip(String value, int max)
    {
        if (value == null)
        {
            return "";
        }

        String text = value.strip();

        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    public List<Node> getNodes()
    {
        return nodes;
    }

    public List<Edge> getEdges()
    {
        return edges;
    }

    public int getAddX()
    {
        return addX;
    }

    public int getAddY()
    {
        return addY;
    }

    public int getWidth()
    {
        return width;
    }

    public int getHeight()
    {
        return height;
    }

    public int getNodeWidth()
    {
        return NODE_WIDTH;
    }

    public int getNodeHeight()
    {
        return nodeHeight;
    }

    private static final class Box
    {
        private final String id;
        private final List<Box> children = new ArrayList<>();
        private int width;

        private Box(String id)
        {
            this.id = id;
        }
    }
}
