package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scheduling page (SCH-1, QUA-2): no English written in the page (R5), and data shown inside a
 * message goes through c:out, because fmt:message does not escape its parameters.
 */
class SchedulingPagesMarkupTest
{
    private static final Path PAGE = Path.of("src/main/webapp/WEB-INF/views/scheduling/index.jsp");

    @Test
    void thePageHasNoHardCodedEnglishText() throws IOException
    {
        assertEquals(List.of(), JspText.hardCoded("scheduling/index.jsp", read()));
    }

    @Test
    void dataIsNeverPassedUnescapedThroughAMessage() throws IOException
    {
        assertFalse(read().contains("<fmt:param value=\"${"),
                "fmt:message prints its parameters without escaping them");
    }

    @Test
    void theClassTreeSeparatesTheTypeAndWrapsLongNames() throws IOException
    {
        String css = Files.readString(Path.of("src/main/webapp/assets/css/pages.css"),
                StandardCharsets.UTF_8);

        assertTrue(css.contains(".inst-tree {\n    overflow-wrap: anywhere;")
                || css.contains(".inst-tree {\r\n    overflow-wrap: anywhere;"), "long names wrap");
        assertTrue(css.contains(".inst-tree .inst-type {"), "the type is set apart");
    }

    @Test
    void thePlanFormSelectsTheOfferingAndTheRoomByName() throws IOException
    {
        String page = read();

        // R2: the offering and the room are chosen by name from a list, never by typing an id.
        assertTrue(page.contains("<select id=\"planOffering\""), "offering is a native list");
        assertTrue(page.contains("<select id=\"planRoom\""), "room is a native list");
        assertTrue(page.contains("${page.offerings}"), "offerings come from the page data");
        assertTrue(page.contains("${page.rooms}"), "rooms come from the page data");
        assertTrue(page.contains("${page.planForm.date}"), "date is lost after a refused plan");
    }

    private static String read() throws IOException
    {
        return Files.readString(PAGE, StandardCharsets.UTF_8);
    }
}
