package com.dess.platform.web;

import com.dess.security.application.AuthorizationService;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Small helpers shared by the server-rendered pages.
 *
 * <p>They keep servlets thin: read the current user, move flash messages from the
 * session to the request, and guard write actions.</p>
 */
public final class Web
{
    private static final String FLASH_KIND = "flashKind";
    private static final String FLASH_MESSAGE = "flashMessage";
    public static final ZoneId INSTITUTION_ZONE = ZoneId.of("Indian/Antananarivo");
    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter LOCAL_INPUT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private Web()
    {
    }

    /**
     * @param request current request
     * @return the signed-in user, or {@code null}
     */
    public static SessionUser currentUser(HttpServletRequest request)
    {
        HttpSession session = request.getSession(false);

        return session == null
                ? null
                : (SessionUser) session.getAttribute(SessionUser.SESSION_ATTRIBUTE);
    }

    /**
     * @param user signed-in user, may be null
     * @return true when the account is a student without the administrator role
     */
    public static boolean isStudentOnly(SessionUser user)
    {
        return user != null
                && user.hasRole(com.dess.security.domain.RoleCatalog.STUDENT)
                && !user.isAdmin();
    }

    /**
     * @param user signed-in user, may be null
     * @return true when the account is a professor without the administrator role
     */
    public static boolean isProfessorOnly(SessionUser user)
    {
        return user != null
                && user.hasRole(com.dess.security.domain.RoleCatalog.PROFESSOR)
                && !user.isAdmin();
    }

    /**
     * Stores a message for the next page.
     *
     * @param request current request
     * @param kind one of {@code success}, {@code error}, {@code warning}, {@code info}
     * @param message text to show
     */
    public static void flash(HttpServletRequest request, String kind, String message)
    {
        HttpSession session = request.getSession(true);
        session.setAttribute(FLASH_KIND, kind);
        session.setAttribute(FLASH_MESSAGE, message);
    }

    /**
     * Moves a stored flash message to the request and clears it.
     *
     * @param request current request
     */
    public static void exposeFlash(HttpServletRequest request)
    {
        HttpSession session = request.getSession(false);

        if (session == null)
        {
            return;
        }

        Object kind = session.getAttribute(FLASH_KIND);
        Object message = session.getAttribute(FLASH_MESSAGE);

        if (kind != null || message != null)
        {
            request.setAttribute(FLASH_KIND, kind);
            request.setAttribute(FLASH_MESSAGE, message);
            session.removeAttribute(FLASH_KIND);
            session.removeAttribute(FLASH_MESSAGE);
        }
    }

    /**
     * Checks a permission for the current user and writes an error response when it is
     * missing.
     *
     * @param request current request
     * @param response current response
     * @param authorization authorization service
     * @param permissionCode required permission
     * @return true when the request may continue
     * @throws IOException when the error response cannot be written
     */
    public static boolean requirePermission(HttpServletRequest request,
                                            HttpServletResponse response,
                                            AuthorizationService authorization,
                                            String permissionCode) throws IOException
    {
        SessionUser user = currentUser(request);

        if (user == null)
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        if (!canWrite(request, authorization, permissionCode))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.forbiddenAction"));
            return false;
        }

        return true;
    }

    /**
     * Tells whether the signed-in user holds a write permission. Pages use it to
     * show or hide their write controls.
     *
     * @param request current request
     * @param authorization authorization service
     * @param permissionCode permission to test
     * @return true when a user is signed in and holds the permission
     */
    public static boolean canWrite(HttpServletRequest request,
                                   AuthorizationService authorization,
                                   String permissionCode)
    {
        SessionUser user = currentUser(request);

        return user != null && authorization.isPermitted(user.toAccount(), permissionCode);
    }

    /**
     * Encodes a value for a query string.
     *
     * @param value raw value; {@code null} becomes an empty string
     * @return the encoded value
     */
    public static String urlEncode(String value)
    {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /**
     * Reads a trimmed request parameter.
     *
     * @param request current request
     * @param name parameter name
     * @return the trimmed value, or an empty string
     */
    public static String param(HttpServletRequest request, String name)
    {
        String value = request.getParameter(name);

        return value == null ? "" : value.trim();
    }

    /**
     * Formats an instant in Madagascar local time. Storage stays UTC.
     */
    public static String moment(OffsetDateTime value)
    {
        return MOMENT.format(value.atZoneSameInstant(INSTITUTION_ZONE));
    }

    /** Parses a local Madagascar date-time into the UTC instant to store. */
    public static OffsetDateTime parseLocal(String value)
    {
        return LocalDateTime.parse(value.trim()).atZone(INSTITUTION_ZONE)
                .toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
    }

    /** Formats an instant for a datetime-local input in Madagascar time. */
    public static String localInput(OffsetDateTime value)
    {
        return LOCAL_INPUT.format(value.atZoneSameInstant(INSTITUTION_ZONE));
    }

    public static LocalDate today()
    {
        return LocalDate.now(INSTITUTION_ZONE);
    }

    public static String readableLocal(String localDateTime)
    {
        if (localDateTime == null || localDateTime.isBlank())
        {
            return "";
        }
        try
        {
            return MOMENT.format(LocalDateTime.parse(localDateTime.trim()));
        }
        catch (RuntimeException exception)
        {
            return localDateTime;
        }
    }

    /**
     * @return a mutable map for form values
     */
    public static Map<String, String> form()
    {
        return new LinkedHashMap<>();
    }

    /**
     * Reads several trimmed request parameters into a form map.
     *
     * @param request current request
     * @param names parameter names, in display order
     * @return a mutable map with one trimmed value per name
     */
    public static Map<String, String> form(HttpServletRequest request, String... names)
    {
        Map<String, String> form = new LinkedHashMap<>();

        for (String name : names)
        {
            form.put(name, param(request, name));
        }

        return form;
    }

    /**
     * @return a mutable map for field errors
     */
    public static Map<String, String> errors()
    {
        return new LinkedHashMap<>();
    }

    /**
     * Redirects to an application-relative path.
     *
     * @param request current request
     * @param response current response
     * @param path path starting with a slash, optionally with a query string
     * @throws IOException when the redirect cannot be written
     */
    public static void redirect(HttpServletRequest request, HttpServletResponse response,
                                String path) throws IOException
    {
        response.sendRedirect(request.getContextPath() + path);
    }

    /**
     * Parses a UUID form field and records a readable error when it is missing
     * or malformed.
     *
     * @param value submitted value
     * @param label noun used in the error message, for example {@code session}
     * @param errors map receiving the error
     * @param field form field name
     * @return the parsed id, or {@code null} when the value is invalid
     */
    public static UUID parseUuid(String value, String label, Map<String, String> errors,
                                 String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("validation.id." + label + ".required"));
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(field, Messages.get("validation.id." + label + ".invalid"));
            return null;
        }
    }

    /**
     * Generates a unique uppercase ASCII code (at most 30 characters) from a
     * human-readable name or title.
     *
     * @param source input text
     * @param existingCodes codes already in use in the target scope
     * @param fallback prefix used when {@code source} has no ASCII letters/digits
     * @return a unique code within 30 characters
     */
    public static String generateCode(String source, Set<String> existingCodes, String fallback)
    {
        String ascii = Normalizer.normalize(source == null ? "" : source.trim(),
                        Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "-")
                .replaceAll("^-+|-+$", "");

        if (ascii.isBlank())
        {
            ascii = fallback;
        }
        if (ascii.length() > 24)
        {
            ascii = ascii.substring(0, 24).replaceAll("-+$", "");
        }

        if (!existingCodes.contains(ascii))
        {
            return ascii;
        }

        int suffix = 2;
        while (true)
        {
            String tag = "-" + suffix;
            int maxBase = 30 - tag.length();
            String base = ascii.length() > maxBase ? ascii.substring(0, maxBase) : ascii;
            String candidate = base + tag;
            if (!existingCodes.contains(candidate))
            {
                return candidate;
            }
            suffix++;
        }
    }
}
