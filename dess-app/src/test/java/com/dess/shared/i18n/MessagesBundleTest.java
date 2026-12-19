package com.dess.shared.i18n;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
    }

    /**
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.HashSet;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesBundleTest
{
    private static final Path BUNDLE_DIR = Path.of("src/main/resources/com/dess/shared/i18n");

    @AfterEach
    void clearLocale()
    {
        Messages.clear();
    }

    @Test
    void englishAndFrenchBundlesHaveTheSameKeys()
    {
        ResourceBundle english = ResourceBundle.getBundle(Messages.BUNDLE, Locale.ENGLISH);
        ResourceBundle french = ResourceBundle.getBundle(Messages.BUNDLE, Locale.FRENCH);

        Set<String> englishKeys = new TreeSet<>(english.keySet());
        Set<String> frenchKeys = new TreeSet<>(french.keySet());

        assertEquals(englishKeys, frenchKeys);
    }

    @Test
    void frenchIsUsedWhenTheRequestLocaleIsFrench()
    {
        Messages.use(Locale.FRENCH);

        assertEquals("Vue d'ensemble", Messages.get("nav.overview"));
        assertEquals("Connexion", Messages.get("auth.signInTitle"));
    }

    @Test
    void englishIsTheDefaultOutsideARequest()
    {
        Messages.clear();

        assertEquals("Overview", Messages.get("nav.overview"));
    }

    @Test
    void englishDefaultDoesNotDependOnTheJvmLocale()
    {
        Locale previous = Locale.getDefault();
        try
        {
            Locale.setDefault(Locale.FRENCH);
            Messages.clear();

            assertEquals("Overview", Messages.get("nav.overview"));
            Messages.use(Locale.FRENCH);
            assertEquals("Vue d'ensemble", Messages.get("nav.overview"));
        }
        finally
        {
            Locale.setDefault(previous);
        }
    }

    @Test
    void pluralFormIsUsedForZeroAndSeveralItems()
    {
        assertEquals("0 sessions", Messages.count(0, "results.sessionCount.one", "results.sessionCount.many"));
        assertEquals("2 sessions", Messages.count(2, "results.sessionCount.one", "results.sessionCount.many"));
        assertEquals("1 session", Messages.count(1, "results.sessionCount.one", "results.sessionCount.many"));
    }

    @Test
    void frenchParameterizedJspMessagesFormatWithoutLosingText()
    {
        ResourceBundle french = ResourceBundle.getBundle(Messages.BUNDLE, Locale.FRENCH);

        for (String key : french.keySet())
        {
            String pattern = french.getString(key);

            if (!pattern.contains("{0}"))
            {
                continue;
            }

            int last = 0;

            for (int index = 0; index < 5; index++)
            {
                if (pattern.contains("{" + index + "}"))
                {
                    last = index;
                }
            }

            Object[] arguments = new Object[last + 1];

            for (int index = 0; index < arguments.length; index++)
            {
                arguments[index] = "X";
            }

            String formatted = new MessageFormat(pattern, Locale.FRENCH).format(arguments);

            assertNotNull(formatted, key);
            assertFalse(formatted.contains("''"), "double apostrophe left in " + key);
            assertFalse(formatted.contains("{0}"), "placeholder left in " + key);
            assertTrue(formatted.length() >= pattern.length() - 8, "text lost in " + key);
        }
    }

    @Test
    void everyMessageCanBeReadInBothLanguages()
    {
        ResourceBundle english = ResourceBundle.getBundle(Messages.BUNDLE, Locale.ENGLISH);
        ResourceBundle french = ResourceBundle.getBundle(Messages.BUNDLE, Locale.FRENCH);

        for (String key : english.keySet())
        {
            assertNotNull(english.getString(key), key);
            assertNotNull(french.getString(key), key);
        }
    }

    /**
     * A key removed from the bundles but still used by a page would print
     * "???key???" on screen. This keeps pages and bundles in step.
     */
    @Test
    void everyKeyUsedByAPageExistsInTheBundle() throws IOException
    {
        ResourceBundle english = ResourceBundle.getBundle(Messages.BUNDLE, Locale.ENGLISH);
        Pattern literalKey = Pattern.compile("<fmt:message\\s+key=\"([^\"$]+)\"");
        Set<String> missing = new TreeSet<>();

        try (Stream<Path> pages = Files.walk(Path.of("src/main/webapp")))
        {
            for (Path page : pages.filter(path -> path.toString().matches(".*\\.jspf?$")).toList())
            {
                Matcher matcher = literalKey.matcher(Files.readString(page));
                while (matcher.find())
                {
                    if (!english.containsKey(matcher.group(1)))
                    {
                        missing.add(page.getFileName() + ": " + matcher.group(1));
                    }
                }
            }
        }

        assertTrue(missing.isEmpty(), "Keys used by pages but missing from the bundle: " + missing);
    }

    /**
     * A properties file keeps the last of two equal keys without a warning, so a later
     * line can silently replace a message used elsewhere.
     */
    @Test
    void noKeyIsDefinedTwice() throws IOException
    {
        for (String file : new String[]{"messages.properties", "messages_fr.properties"})
        {
            Set<String> seen = new HashSet<>();
            Set<String> repeated = new TreeSet<>();
            for (String line : Files.readAllLines(BUNDLE_DIR.resolve(file), StandardCharsets.UTF_8))
            {
                int equals = line.indexOf('=');
                if (line.isBlank() || line.startsWith("#") || equals < 0)
                {
                    continue;
                }
                String key = line.substring(0, equals).trim();
                if (!seen.add(key))
                {
                    repeated.add(key);
                }
            }

            assertTrue(repeated.isEmpty(), file + " defines these keys twice: " + repeated);
        }
    }
}
