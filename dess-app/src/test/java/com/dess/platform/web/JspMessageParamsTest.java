package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @brief Keys given parameters in a JSP use MessageFormat placeholders.
 *
 * <p>{@code <fmt:message>} formats with {@code MessageFormat}, which knows {0} and not %s.
 * Java code formats with {@code String.format}, which knows %s. A key written for one and used
 * by the other shows its placeholder to the user, as "Salle %s" did on the timetable.</p>
 */
class JspMessageParamsTest
{
    private static final Pattern WITH_PARAMS = Pattern.compile(
            "<fmt:message key=\"([^\"]+)\"\\s*>\\s*<fmt:param", Pattern.DOTALL);

    @Test
    void everyKeyGivenParametersInAPageHasMessageFormatPlaceholders() throws IOException
    {
        List<String> wrong = new ArrayList<>();
        for (String bundle : List.of("messages.properties", "messages_fr.properties"))
        {
            Properties messages = load(bundle);
            for (String key : keysWithParams())
            {
                String value = messages.getProperty(key, "");
                if (!value.contains("{0}") || value.contains("%s"))
                {
                    wrong.add(bundle + ": " + key + "=" + value);
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    private static List<String> keysWithParams() throws IOException
    {
        List<String> keys = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/webapp")))
        {
            for (Path file : files.filter(path -> path.toString().endsWith(".jsp")
                    || path.toString().endsWith(".jspf")).toList())
            {
                Matcher matcher = WITH_PARAMS.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find())
                {
                    keys.add(matcher.group(1));
                }
            }
        }
        return keys;
    }

    private static Properties load(String name) throws IOException
    {
        Properties properties = new Properties();
        try (InputStream input = JspMessageParamsTest.class.getResourceAsStream(
                "/com/dess/shared/i18n/" + name))
        {
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return properties;
    }
}
