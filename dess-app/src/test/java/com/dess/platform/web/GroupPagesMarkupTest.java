package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps technical identifiers off the group pages (rule R1). Identifiers may still travel in
 * links and hidden fields; they must not be printed as text.
 */
class GroupPagesMarkupTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views/academic/groups");

    @Test
    void groupListShowsNamesNotIdentifiers() throws IOException
    {
        String page = read("index.jsp");

        assertFalse(page.contains("<c:out value=\"${group.id}\"/>"), "group id printed");
        assertFalse(page.contains("${group.code}"), "group code printed");
        assertFalse(page.contains("<c:out value=\"${group.owningUnitId}\"/>"), "unit id printed");
        assertFalse(page.contains("key=\"academic.id\""), "id column header");
        assertTrue(page.contains("${group.owningUnitLabel}"), "unit name missing");
    }

    @Test
    void memberListShowsStudentNamesNotIdentifiers() throws IOException
    {
        String page = read("members.jsp");

        assertFalse(page.contains("${member.studentId}"), "student id printed");
        assertTrue(page.contains("${member.studentLabel}"), "student name missing");
    }

    @Test
    void offersTitleDoesNotPrintTheGroupCode() throws IOException
    {
        assertFalse(read("offers.jsp").contains("${page.groupCode}"), "group code printed");
    }

    @Test
    void groupTablesStackOnNarrowScreensWithACaptionPerCell() throws IOException
    {
        for (String name : new String[]{"index.jsp", "members.jsp"})
        {
            String page = read(name);
            String body = page.substring(page.indexOf("<tbody>"), page.indexOf("</tbody>"));

            assertTrue(page.contains("<table class=\"table-stack\">"), name + " does not stack");
            assertFalse(body.contains("<td>"), name + " has a cell without data-label");
        }
    }

    private static String read(String name) throws IOException
    {
        return Files.readString(VIEWS.resolve(name), StandardCharsets.UTF_8);
    }
}
