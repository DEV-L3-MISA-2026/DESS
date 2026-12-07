package com.dess.platform.web.view;

import java.util.List;

/** One card of the timetable tree: a unit, or a class at the last level. */
public class TreeNode
{
    private final String label;
    private final String sublabel;
    private final String link;
    private final boolean hasGroups;
    private final List<TreeNode> children;

    public TreeNode(String label, String sublabel, String link, boolean hasGroups,
                    List<TreeNode> children)
    {
        this.label = label;
        this.sublabel = sublabel;
        this.link = link;
        this.hasGroups = hasGroups;
        this.children = List.copyOf(children);
    }

    public String getLabel()
    {
        return label;
    }

    public String getSublabel()
    {
        return sublabel;
    }

    /** Query string of the timetable link ("unit=..." or "group=..."), empty when not clickable. */
    public String getLink()
    {
        return link;
    }

    public boolean isHasGroups()
    {
        return hasGroups;
    }

    public List<TreeNode> getChildren()
    {
        return children;
    }
}