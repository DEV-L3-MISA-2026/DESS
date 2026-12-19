package com.dess.platform.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.ResourceBundle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief QUA-1: the page a refused request lands on explains the refusal in both languages and
 *        always offers a way back.
 */
class ForbiddenPageTest
{
    private static final Path WEB_XML = Path.of("src/main/webapp/WEB-INF/web.xml");
    private static final Path ERROR_PAGE = Path.of("src/main/webapp/WEB-INF/views/errors/error.jsp");

    @Test
    void status403IsSentToTheSharedErrorPage() throws IOException
    {
        String webXml = Files.readString(WEB_XML, StandardCharsets.UTF_8).replaceAll("\\s+", "");

        assertTrue(webXml.contains("<error-code>403</error-code>"
                + "<location>/WEB-INF/views/errors/error.jsp</location>"));
    }

    @Test
    void errorPageHasAForbiddenBranchAndAWayBack() throws IOException
    {
        String page = Files.readString(ERROR_PAGE, StandardCharsets.UTF_8);

        assertTrue(page.contains("status == 403"));
        assertTrue(page.contains("error.forbiddenTitle"));
        assertTrue(page.contains("error.forbiddenDescription"));
        // A signed-in person goes back to the overview, anyone else to the sign-in page.
        assertTrue(page.contains("href=\"${ctx}/app\""));
        assertTrue(page.contains("href=\"${ctx}/login\""));
    }

    @Test
    void refusalIsWrittenInFrenchAndEnglish()
    {
        ResourceBundle english = bundle(Locale.ENGLISH);
        ResourceBundle french = bundle(Locale.FRENCH);

        for (String key : new String[]{"error.forbiddenTitle", "error.forbiddenDescription"})
        {
            assertFalse(english.getString(key).isBlank(), key);
            assertFalse(french.getString(key).isBlank(), key);
            assertNotEquals(english.getString(key), french.getString(key), key);
        }
    }

    private static ResourceBundle bundle(Locale locale)
    {
        return ResourceBundle.getBundle("com.dess.shared.i18n.messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }
}
