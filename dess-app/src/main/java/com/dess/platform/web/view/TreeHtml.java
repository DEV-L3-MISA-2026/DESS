package com.dess.platform.web.view;

import java.util.List;

/**
 * Renders the class tree on the scheduling page.
 *
 * <p>The markup reuses the institution tree classes, so both trees share one
 * list treatment instead of maintaining a second, decorative org chart.</p>
 */
public final class TreeHtml
{
    private TreeHtml()
    {
    }

    public static String render(List<TreeNode> roots, String contextPath)
    {
        StringBuilder html = new StringBuilder();
        html.append("<ul class=\"inst-tree\">");
        for (TreeNode root : roots)
        {
            appendNode(html, root, contextPath);
        }
        html.append("</ul>");
        return html.toString();
    }

    private static void appendNode(StringBuilder html, TreeNode node, String contextPath)
    {
        html.append("<li>");
        if (node.getLink().isEmpty())
        {
            html.append("<span class=\"inst-node\">");
            appendNodeContent(html, node);
            html.append("</span>");
        }
        else
        {
            html.append("<a href=\"")
                    .append(contextPath)
                    .append("/app/scheduling?section=timetable&amp;")
                    .append(node.getLink())
                    .append("\">");
            appendNodeContent(html, node);
            html.append("</a>");
        }
        if (!node.getChildren().isEmpty())
        {
            html.append("<ul>");
            for (TreeNode child : node.getChildren())
            {
                appendNode(html, child, contextPath);
            }
            html.append("</ul>");
        }
        html.append("</li>");
    }

    private static void appendNodeContent(StringBuilder html, TreeNode node)
    {
        html.append("<span class=\"inst-name\">")
                .append(escape(node.getLabel()))
                .append("</span>");
        html.append("<span class=\"inst-type\">")
                .append(escape(node.getSublabel()))
                .append("</span>");
    }

    private static String escape(String text)
    {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
