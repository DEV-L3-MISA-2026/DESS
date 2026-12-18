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
    void thePlanFormSearchesTheOfferingAndTheRoomByName() throws IOException
    {
        String page = read();

        // R2: nobody scrolls a full native list or types an identifier.
        assertFalse(page.contains("<select id=\"planOffering\""), "offering is a native list");
        assertFalse(page.contains("<select id=\"planRoom\""), "room is a native list");
        assertTrue(page.contains("<c:set var=\"searchScope\" value=\"offerings\"/>"));
        assertTrue(page.contains("<c:set var=\"searchScope\" value=\"rooms\"/>"));
        assertTrue(page.contains("${page.planForm.date}"), "date is lost after a refused plan");
    }

    private static String read() throws IOException
    {
        return Files.readString(PAGE, StandardCharsets.UTF_8);
    }
}
