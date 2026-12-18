package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * @brief Checks that JSP files with non-ASCII text declare their encoding.
 *
 * <p>The JSP compiler reads each file with its own page directive. The
 * directive in head.jspf does not cover the page that includes it, so a
 * page without pageEncoding is read as ISO-8859-1 and a literal "·" shows
 * as "Â·".</p>
 */
class JspEncodingTest
{
    private static final Path WEBAPP = Path.of("src/main/webapp");

    @Test
    void everyJspWithNonAsciiTextDeclaresUtf8()
    {
        assertEquals(List.of(), filesMissingTheDirective(),
                "Add <%@ page pageEncoding=\"UTF-8\" %> to these files");
    }

    @Test
    void theRuleFlagsNonAsciiTextAndAcceptsTheDirective()
    {
        assertTrue(needsDirective("a · b"));
        assertFalse(needsDirective("plain ascii"));
        assertFalse(needsDirective("<%@ page pageEncoding=\"UTF-8\" %>\na · b"));
    }

    private static List<String> filesMissingTheDirective()
    {
        try (Stream<Path> files = Files.walk(WEBAPP))
        {
            return files
                    .filter(path -> path.toString().endsWith(".jsp") || path.toString().endsWith(".jspf"))
                    .filter(path -> needsDirective(read(path)))
                    .map(path -> WEBAPP.relativize(path).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
        catch (IOException exception)
        {
            throw new IllegalStateException(exception);
        }
    }

    private static boolean needsDirective(String content)
    {
        return content.chars().anyMatch(character -> character > 127)
                && !content.contains("pageEncoding=\"UTF-8\"");
    }

    private static String read(Path path)
    {
        try
        {
            return Files.readString(path, StandardCharsets.UTF_8);
        }
        catch (IOException exception)
        {
            throw new IllegalStateException(exception);
        }
    }
}
