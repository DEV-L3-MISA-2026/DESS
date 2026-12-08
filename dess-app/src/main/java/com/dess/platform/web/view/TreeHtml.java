package com.dess.platform.web.view;

import java.util.List;

public final class TreeHtml
{
    private TreeHtml()
    {
    }

    public static String render(List<TreeNode> roots, String contextPath)
    {
        StringBuilder html = new StringBuilder();
        html.append("<ul class=\"org-tree\">");
        for (TreeNode root : roots)
        {
            appendNode(html, root, contextPath);
        }
        html.append("</ul>");
        return html.toString();
    }

    private static void appendNode(StringBuilder html, TreeNode node, String contextPath)
    {
        html.append("<li class=\"org-li\">");
        if (node.getLink().isEmpty())
        {
            html.append("<span class=\"org-card\">");
            appendCardContent(html, node);
            html.append("</span>");
        }
        else
        {
            html.append("<a class=\"org-card org-link\" href=\"")
                    .append(contextPath)
                    .append("/app/scheduling?section=timetable&amp;")
                    .append(node.getLink())
                    .append("\">");
            appendCardContent(html, node);
            html.append("</a>");
        }
        if (!node.getChildren().isEmpty())
        {
            html.append("<ul class=\"org-ul\">");
            for (TreeNode child : node.getChildren())
            {
                appendNode(html, child, contextPath);
            }
            html.append("</ul>");
        }
        html.append("</li>");
    }

    private static void appendCardContent(StringBuilder html, TreeNode node)
    {
        html.append("<span class=\"org-name\">")
                .append(escape(node.getLabel()))
                .append("</span>");
        html.append("<span class=\"org-sub\">")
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