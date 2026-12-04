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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Holds the read-only rule of the institution editor in place (issue #145).
 *
 * <p>The tests run the real {@link SecurityFilter#doFilter} with a signed-in session. A professor
 * may read the editor and download the XML, but every write is refused with 403. The routes and
 * the editor actions are read from the webapp sources, so a new page or a new action is covered
 * without editing this test.</p>
 */
class InstitutionEditorGuardTest
{
    private static final Path WEBAPP = Path.of("src/main/webapp");
    private static final Pattern ACTION = Pattern.compile("\"(\\w+)\"\\.equals\\(action\\)");

    private final SecurityFilter filter = new SecurityFilter();

    @Test
    void professorCanReadTheEditorAndDownloadTheXml() throws Exception
    {
        for (String path : List.of("/", "/index.jsp", "/export.jsp"))
        {
            Outcome outcome = run(RoleCatalog.professor(), "GET", path, path);

            assertTrue(outcome.passed, "GET " + path + " must reach the page");
            assertEquals(0, outcome.status, "GET " + path);
        }
    }

    @Test
    void professorGetsForbiddenForEveryEditorAction() throws Exception
    {
        List<String> actions = editorActions();

        // The editor must keep its main write actions; an empty list would make the test pass
        // without checking anything.
        assertTrue(actions.containsAll(List.of("createUnit", "updateUnit", "moveUnit", "deleteUnit",
                                               "createType", "deleteType", "addPair", "removePair",
                                               "updateInfo", "initialize", "loadExample", "reload")),
                   actions.toString());

        for (String action : actions)
        {
            for (String path : List.of("/", "/index.jsp"))
            {
                Outcome outcome = run(RoleCatalog.professor(), "POST", path + "?action=" + action, path);

                assertFalse(outcome.passed, "POST " + action + " on " + path + " reached the editor");
                assertEquals(HttpServletResponse.SC_FORBIDDEN, outcome.status, action + " on " + path);
            }
        }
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
        // Per-module permissions now guard /app/people too: a professor may read it,
        // but a write needs PEOPLE_WRITE, which only an administrator has here.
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

    private static List<String> editorActions() throws IOException
    {
        Set<String> actions = new TreeSet<>();
        Matcher matcher = ACTION.matcher(Files.readString(WEBAPP.resolve("index.jsp")));

        while (matcher.find())
        {
            actions.add(matcher.group(1));
        }

        return new ArrayList<>(actions);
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
