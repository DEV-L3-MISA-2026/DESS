package com.dess.security.web.filter;

import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Holds the read-only rule of the institution editor in place (issue #145).
 *
 * <p>The tests run the real {@link SecurityFilter#doFilter} with a signed-in session. Since the
 * professor exam space landed, a non-administrator professor is restricted to that space: the
 * editor, the XML download and every write are refused with 403. The root pages
 * are read from the webapp sources, so a new page is covered without editing this test. The
 * institution page itself is guarded by its servlet; see {@code InstitutionServletTest}.</p>
 */
class InstitutionEditorGuardTest
{
    private static final Path WEBAPP = Path.of("src/main/webapp");

    private final SecurityFilter filter = new SecurityFilter();

    @Test
    void professorCanReadEditorAndCannotDownloadTheXml() throws Exception
    {
        for (String path : List.of("/", "/index.jsp"))
        {
            Outcome outcome = run(RoleCatalog.professor(), "GET", path, path);

            assertTrue(outcome.passed, "GET " + path + " is allowed by institution:read");
            assertEquals(0, outcome.status, "GET " + path);
        }

        Outcome export = run(RoleCatalog.professor(), "GET", "/export.jsp", "/export.jsp");
        assertFalse(export.passed, "GET /export.jsp must stay forbidden");
        assertEquals(HttpServletResponse.SC_FORBIDDEN, export.status, "GET /export.jsp");
    }

    @Test
    void everyPageAtTheWebappRootRefusesAProfessorWrite() throws Exception
    {
        List<String> pages = rootPages();

        assertTrue(pages.containsAll(List.of("/index.jsp", "/export.jsp")), pages.toString());

        for (String page : pages)
        {
            for (String method : List.of("POST", "PUT", "DELETE", "PATCH"))
            {
                Outcome outcome = run(RoleCatalog.professor(), method, page, page);

                assertEquals(HttpServletResponse.SC_FORBIDDEN, outcome.status, method + " " + page);
                assertFalse(outcome.passed, method + " " + page);
            }
        }
    }

    @Test
    void studentCannotWriteEither() throws Exception
    {
        Outcome outcome = run(RoleCatalog.student(), "POST", "/", "/");

        assertEquals(HttpServletResponse.SC_FORBIDDEN, outcome.status);
    }

    @Test
    void encodedOrDotSegmentsCannotBypassTheGuard() throws Exception
    {
        // The raw URI looks like an application page; the container resolves it to the editor.
        Outcome outcome = run(RoleCatalog.professor(), "POST", "/app/%2e%2e/index.jsp", "/index.jsp");

        assertEquals(HttpServletResponse.SC_FORBIDDEN, outcome.status);
        assertFalse(outcome.passed);
    }

    @Test
    void administratorCanWrite() throws Exception
    {
        Outcome outcome = run(RoleCatalog.admin(), "POST", "/", "/");

        assertTrue(outcome.passed);
        assertEquals(0, outcome.status);
    }

    @Test
    void otherApplicationAreasKeepTheirOwnChecks() throws Exception
    {
        // Professor holds PEOPLE_READ so GET /app/people is allowed, while writes
        // need PEOPLE_WRITE and remain forbidden with 403.
        Outcome read = run(RoleCatalog.professor(), "GET", "/app/people", "/app/people");
        assertTrue(read.passed);
        assertEquals(0, read.status);

        Outcome write = run(RoleCatalog.professor(), "POST", "/app/people", "/app/people");
        assertFalse(write.passed);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, write.status);

        Outcome adminWrite = run(RoleCatalog.admin(), "POST", "/app/people", "/app/people");
        assertTrue(adminWrite.passed);
        assertEquals(0, adminWrite.status);
    }

    /**
     * @brief What the filter did with one request.
     */
    private record Outcome(boolean passed, int status)
    {
    }

    private Outcome run(Role role, String method, String uriAndQuery, String servletPath) throws Exception
    {
        String uri = uriAndQuery.contains("?") ? uriAndQuery.substring(0, uriAndQuery.indexOf('?')) : uriAndQuery;
        SessionUser user = SessionUser.from(new UserAccount("u-1", "user", "User", "hash", true, Set.of(role)));
        HttpSession session = proxy(HttpSession.class, (name, args) ->
            "getAttribute".equals(name) && SessionUser.SESSION_ATTRIBUTE.equals(args[0]) ? user : null);
        HttpServletRequest request = proxy(HttpServletRequest.class, (name, args) -> switch (name)
        {
            case "getRequestURI" -> "/dess-app" + uri;
            case "getContextPath" -> "/dess-app";
            case "getServletPath" -> servletPath;
            case "getMethod" -> method;
            case "getSession" -> session;
            default -> null;
        });
        AtomicInteger status = new AtomicInteger();
        HttpServletResponse response = proxy(HttpServletResponse.class, (name, args) ->
        {
            if ("sendError".equals(name))
            {
                status.set((Integer) args[0]);
            }

            return null;
        });
        AtomicBoolean passed = new AtomicBoolean();
        FilterChain chain = (req, res) -> passed.set(true);

        filter.doFilter(request, response, chain);

        return new Outcome(passed.get(), status.get());
    }

    private static List<String> rootPages() throws IOException
    {
        try (Stream<Path> files = Files.list(WEBAPP))
        {
            return files.filter(file -> file.getFileName().toString().endsWith(".jsp"))
                        .map(file -> "/" + file.getFileName())
                        .sorted()
                        .toList();
        }
    }

    @FunctionalInterface
    private interface Handler
    {
        Object handle(String method, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Handler handler)
    {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                                                (instance, method, args) -> handler.handle(method.getName(), args)));
    }
}
