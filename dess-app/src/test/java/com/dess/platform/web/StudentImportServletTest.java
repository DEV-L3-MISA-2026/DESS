package com.dess.platform.web;

import com.dess.people.application.StudentImportLine;
import com.dess.people.application.StudentImportReport;
import com.dess.people.application.StudentImportService;
import com.dess.people.exception.StudentImportFailedException;
import com.dess.platform.web.view.StudentImportView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Student import page (PPL-1): write guard (R3), upload errors and the report status codes. */
class StudentImportServletTest
{
    private static final byte[] FILE = "nom;prenom;email;matricule\nA;B;a@example.org;1\n"
            .getBytes(StandardCharsets.UTF_8);

    private StudentImportServlet servlet;
    private List<String> calls;
    private StudentImportReport nextReport;
    private RuntimeException nextFailure;

    @BeforeEach
    void setUp() throws Exception
    {
        Messages.use(Locale.ENGLISH);
        servlet = new StudentImportServlet();
        calls = new ArrayList<>();
        nextReport = report(List.of(), false);
        setField(servlet, "importService", importService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @AfterEach
    void tearDown()
    {
        Messages.clear();
    }

    @Test
    void readerCannotOpenOrPostTheImportPage() throws Exception
    {
        FakeResponse get = new FakeResponse();
        servlet.doGet(request(professor(), Map.of(), null, new HashMap<>()), get.proxy());
        FakeResponse post = new FakeResponse();
        servlet.doPost(request(professor(), Map.of("mode", "import"), FILE, new HashMap<>()),
                post.proxy());

        assertEquals(403, get.status);
        assertEquals(403, post.status);
        assertTrue(calls.isEmpty());
    }

    @Test
    void validFileIsImportedAndShownLineByLine() throws Exception
    {
        nextReport = report(List.of(line(2, List.of())), true);
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("mode", "import"), FILE, attributes), response.proxy());

        assertEquals(200, response.status);
        assertEquals(List.of("importStudents"), calls);
        StudentImportView view = (StudentImportView) attributes.get("page");
        assertTrue(view.isImported());
        assertEquals("1 student was created from the file.", view.getSummary());
    }

    @Test
    void checkModeNeverImports() throws Exception
    {
        nextReport = report(List.of(line(2, List.of())), false);
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("mode", "check"), FILE, attributes), response.proxy());

        assertEquals(200, response.status);
        assertEquals(List.of("check"), calls);
        StudentImportView view = (StudentImportView) attributes.get("page");
        assertFalse(view.isImported());
        assertTrue(view.getNextStep().startsWith("The file is valid."), view.getNextStep());
    }

    @Test
    void refusedLineAnswersBadRequestAndSaysNothingWasCreated() throws Exception
    {
        nextReport = report(List.of(line(2, List.of()), line(3, List.of("Enter the first name."))),
                false);
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("mode", "import"), FILE, attributes), response.proxy());

        assertEquals(400, response.status);
        StudentImportView view = (StudentImportView) attributes.get("page");
        assertEquals("1 accepted, 1 refused.", view.getSummary());
        assertTrue(view.getNextStep().startsWith("No student was created."), view.getNextStep());
    }

    @Test
    void missingFileIsExplained() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("mode", "import"), new byte[0], attributes),
                response.proxy());

        assertEquals(400, response.status);
        assertTrue(calls.isEmpty());
        assertEquals("Choose a CSV, XLSX or XML file.", ((StudentImportView) attributes.get("page")).getError());
    }

    @Test
    void tooLargeFileIsExplained() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();
        byte[] large = new byte[StudentImportServlet.MAX_BYTES + 1];

        servlet.doPost(request(admin(), Map.of("mode", "import"), large, attributes),
                response.proxy());

        assertEquals(400, response.status);
        assertTrue(calls.isEmpty());
        assertEquals("The file is larger than 1 MB.",
                ((StudentImportView) attributes.get("page")).getError());
    }

    @Test
    void saveFailureNamesTheLineAndKeepsTheForm() throws Exception
    {
        nextFailure = new StudentImportFailedException(4, new IllegalStateException("race"));
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("mode", "import"), FILE, attributes), response.proxy());

        assertEquals(409, response.status);
        StudentImportView view = (StudentImportView) attributes.get("page");
        assertTrue(view.getError().startsWith("Line 4 could not be saved"), view.getError());
        assertFalse(view.isHasReport());
    }

    @Test
    void sampleFileDownloadsAsCsv() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(admin(), Map.of("download", "template"), null, new HashMap<>()),
                response.proxy());

        assertEquals("text/csv; charset=UTF-8", response.contentType);
        String body = response.body.toString(StandardCharsets.UTF_8);
        assertTrue(body.startsWith("\uFEFFnom;prenom;email;matricule\r\n"), body);
    }

    @Test
    void emptyPageHasNoReport() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of(), null, attributes), new FakeResponse().proxy());

        StudentImportView view = (StudentImportView) attributes.get("page");
        assertFalse(view.isHasReport());
        assertNull(view.getError());
        assertEquals("", view.getSummary());
    }

    private static StudentImportLine line(int number, List<String> problems)
    {
        return new StudentImportLine(number, "Hery", "Rakoto", "hery@example.org", "R-" + number,
                problems);
    }

    private static StudentImportReport report(List<StudentImportLine> lines, boolean imported)
    {
        return new StudentImportReport(lines, List.of(), imported);
    }

    private StudentImportService importService()
    {
        return (StudentImportService) Proxy.newProxyInstance(
                StudentImportService.class.getClassLoader(),
                new Class<?>[]{StudentImportService.class},
                (proxy, method, args) -> {
                    calls.add(method.getName());
                    if (nextFailure != null)
                    {
                        throw nextFailure;
                    }
                    return nextReport;
                });
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator",
                "hash", true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-prof", "prof", "Professor",
                "hash", true, Set.of(RoleCatalog.professor())));
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static HttpServletRequest request(SessionUser user, Map<String, String> params,
                                              byte[] file, Map<String, Object> attributes)
    {
        Map<String, Object> sessionData = new HashMap<>();
        sessionData.put(SessionUser.SESSION_ATTRIBUTE, user);
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> sessionData.get(args[0]);
                    case "setAttribute" -> sessionData.put((String) args[0], args[1]);
                    case "removeAttribute" -> sessionData.remove(args[0]);
                    default -> null;
                });
        Part part = file == null ? null : (Part) Proxy.newProxyInstance(
                Part.class.getClassLoader(), new Class<?>[]{Part.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSize" -> (long) file.length;
                    case "getInputStream" -> new ByteArrayInputStream(file);
                    case "getSubmittedFileName" -> "etudiants.csv";
                    default -> null;
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getPart" -> "file".equals(args[0]) ? part : null;
                    case "getSession" -> session;
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> attributes.put((String) args[0], args[1]);
                    case "getContextPath" -> "";
                    case "getRequestDispatcher" -> Proxy.newProxyInstance(
                            RequestDispatcher.class.getClassLoader(),
                            new Class<?>[]{RequestDispatcher.class}, (d, m, a) -> null);
                    default -> null;
                });
    }

    private static final class FakeResponse
    {
        int status = 200;
        String contentType;
        final ByteArrayOutputStream body = new ByteArrayOutputStream();

        HttpServletResponse proxy()
        {
            ServletOutputStream output = new ServletOutputStream()
            {
                @Override
                public boolean isReady()
                {
                    return true;
                }

                @Override
                public void setWriteListener(WriteListener listener)
                {
                }

                @Override
                public void write(int b)
                {
                    body.write(b);
                }
            };
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus", "sendError" -> {
                            status = (Integer) args[0];
                            yield null;
                        }
                        case "setContentType" -> {
                            contentType = (String) args[0];
                            yield null;
                        }
                        case "getOutputStream" -> output;
                        default -> null;
                    });
        }
    }
}
