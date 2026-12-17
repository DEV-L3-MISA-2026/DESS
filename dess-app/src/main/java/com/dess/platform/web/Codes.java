package com.dess.platform.web;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @brief Builds codes and keys from names, so users never type them.
 *
 * <p>The people who set up the institution are not developers. They give a name, for example
 * "Faculté des sciences", and the application derives the code {@code FACULTE_DES_SCIENCES} or the
 * attribute key {@code faculte_des_sciences}. A number is added when the result is already used.</p>
 */
public final class Codes
{
    private static final int MAX_LENGTH = 60;

    private Codes()
    {
    }

    /**
     * Builds an upper-case code, unique among the given codes without regard to case.
     *
     * @param name  source name
     * @param taken codes already used
     * @return a code that matches {@code [A-Za-z0-9][A-Za-z0-9_.-]*}
     */
    public static String code(String name, Collection<String> taken)
    {
        return unique(base(name, "UNIT").toUpperCase(Locale.ROOT), taken);
    }

    /**
     * Builds a lower-case attribute key, unique among the given keys without regard to case.
     *
     * @param name  source name
     * @param taken keys already used
     * @return a key that matches {@code [A-Za-z][A-Za-z0-9_]*}
     */
    public static String key(String name, Collection<String> taken)
    {
        String key = base(name, "field").toLowerCase(Locale.ROOT);

        // A key must start with a letter.
        if (!Character.isLetter(key.charAt(0)))
        {
            key = "f_" + key;
        }

        return unique(key, taken);
    }

    private static String base(String name, String fallback)
    {
        String ascii = Normalizer.normalize(name == null ? "" : name, Normalizer.Form.NFD)
                                 .replaceAll("\\p{M}", "");
        String cleaned = ascii.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "");

        if (cleaned.length() > MAX_LENGTH)
        {
            cleaned = cleaned.substring(0, MAX_LENGTH).replaceAll("_+$", "");
        }

        return cleaned.isEmpty() ? fallback : cleaned;
    }

    private static String unique(String candidate, Collection<String> taken)
    {
        Set<String> used = taken.stream().map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        String result = candidate;

        for (int number = 2; used.contains(result.toLowerCase(Locale.ROOT)); number++)
        {
            result = candidate + "_" + number;
        }

        return result;
    }
}
