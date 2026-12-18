package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * People, program and period pages (PPL-6): no generated identifier is printed (R1).
 */
class PeoplePagesMarkupTest
{
    private static final Path VIEWS = Path.of("src/main/webapp/WEB-INF/views");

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

    private static String read(String name) throws IOException
    {
        return Files.readString(VIEWS.resolve(name), StandardCharsets.UTF_8);
    }
}
