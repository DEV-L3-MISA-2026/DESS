package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * People, program and period pages (PPL-6): no generated identifier is printed (R1), and every
 * table stacks on a phone with a caption per cell (R4).
 */
class PeoplePagesMarkupTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views");
    private static final String[] PAGES = {
            "people/index.jsp", "people/import.jsp", "academic/index.jsp",
            "academic/programs/detail.jsp"};

    @Test
    void courseListsShowTitlesWithoutIdsOrGeneratedCodes() throws IOException
    {
        String academic = read("academic/index.jsp");
        String program = read("academic/programs/detail.jsp");

        assertFalse(academic.contains("${course.id}"), "course id printed");
        assertFalse(academic.contains("${course.code}"), "generated course code printed");
        assertFalse(academic.contains("key=\"academic.id\""), "id column header");
        assertFalse(program.contains("${module.courseCode}"), "generated course code printed");
    }

    @Test
    void everyTableStacksWithACaptionPerCell() throws IOException
    {
        Pattern table = Pattern.compile("<table([^>]*)>(.*?)</table>", Pattern.DOTALL);
        for (String name : PAGES)
        {
            Matcher matcher = table.matcher(read(name));
            int tables = 0;
            while (matcher.find())
            {
                tables++;
                assertTrue(matcher.group(1).contains("table-stack"), name + " has a table that does not stack");
                String body = matcher.group(2);
                String rows = body.substring(body.indexOf("<tbody>"), body.indexOf("</tbody>"));
                assertFalse(Pattern.compile("<td(?![^>]*data-label)[^>]*>").matcher(rows).find(),
                        name + " has a cell without data-label");
            }
            assertTrue(tables > 0, name + " has no table");
        }
    }

    private static String read(String name) throws IOException
    {
        return Files.readString(VIEWS.resolve(name), StandardCharsets.UTF_8);
    }
}
