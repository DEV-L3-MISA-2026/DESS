package com.dess.shared.i18n;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Looks up interface text in the message bundles.
 *
 * <p>The bundle base name is shared with the JSTL configuration in {@code web.xml},
 * so Java view models and JSP pages read the same translations.</p>
 *
 * <p>The active locale is kept in a thread-local for the duration of a request by
 * {@code LocaleFilter}. Code that runs outside a request, including unit tests,
 * uses English, which is the root bundle. The application default is French and is
 * applied by the filter.</p>
 */
public final class Messages
{
    /** Bundle base name used by Java and by JSTL. */
    public static final String BUNDLE = "com.dess.shared.i18n.messages";

    private static final ThreadLocal<Locale> CURRENT = new ThreadLocal<>();

    private Messages()
    {
    }

    /**
     * Selects the locale for the current request thread.
     *
     * @param locale locale to use, or {@code null} for English
     */
    public static void use(Locale locale)
    {
        CURRENT.set(locale == null ? Locale.ENGLISH : locale);
    }

    /** Clears the request locale from the current thread. */
    public static void clear()
    {
        CURRENT.remove();
    }

    /**
     * @return the locale of the current request, or English outside a request
     */
    public static Locale current()
    {
        Locale locale = CURRENT.get();

        return locale == null ? Locale.ENGLISH : locale;
    }

    /**
     * Looks up a message in the current locale.
     *
     * @param key bundle key
     * @param arguments values for {@code %s} placeholders, in order
     * @return the formatted message
     * @throws MissingResourceException when the key is absent
     */
    public static String get(String key, Object... arguments)
    {
        return get(current(), key, arguments);
    }

    /**
     * Looks up a message in a given locale.
     *
     * @param locale locale to use
     * @param key bundle key
     * @param arguments values for {@code %s} placeholders, in order
     * @return the formatted message
     * @throws MissingResourceException when the key is absent
     */
    public static String get(Locale locale, String key, Object... arguments)
    {
        // Without this control, a missing English bundle falls back to the JVM default locale,
        // so an English request on a French server would get French text.
        ResourceBundle bundle = ResourceBundle.getBundle(BUNDLE,
                locale == null ? Locale.ENGLISH : locale,
                ResourceBundle.Control.getNoFallbackControl(
                        ResourceBundle.Control.FORMAT_PROPERTIES));
        String pattern = bundle.getString(key);

        return arguments.length == 0 ? pattern : String.format(pattern, arguments);
    }

    /**
     * Chooses a singular or plural message and inserts the count.
     *
     * @param count number of items
     * @param singularKey key used for exactly one item
     * @param pluralKey key used for zero or several items
     * @return the formatted message
     */
    public static String count(int count, String singularKey, String pluralKey)
    {
        return get(count == 1 ? singularKey : pluralKey, count);
    }
}
