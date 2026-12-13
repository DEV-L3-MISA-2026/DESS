package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeHtmlTest
{
    @Test
    void renderReusesTheInstitutionTreeClassesAndKeepsTheTimetableLink()
    {
        TreeNode child = new TreeNode("Class A", "Class", "group=7", false, List.of());
        TreeNode root = new TreeNode("Faculty", "Unit", "unit=3", true, List.of(child));

        String html = TreeHtml.render(List.of(root), "/dess");

        assertTrue(html.startsWith("<ul class=\"inst-tree\">"));
        assertTrue(html.contains("<span class=\"inst-name\">Faculty</span>"));
        assertTrue(html.contains("<span class=\"inst-type\">Unit</span>"));
        assertTrue(html.contains(
                "<a href=\"/dess/app/scheduling?section=timetable&amp;unit=3\">"));
        assertTrue(html.contains("<span class=\"inst-name\">Class A</span>"));
    }

    @Test
    void renderEscapesLabelsAndMarksANodeWithoutALink()
    {
        TreeNode root = new TreeNode("<script>alert(1)</script>", "\"unsafe\"", "",
                false, List.of());

        String html = TreeHtml.render(List.of(root), "/dess");

        assertTrue(html.contains("<span class=\"inst-node\">"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("&quot;unsafe&quot;"));
        assertFalse(html.contains("<script>"));
    }
}
