package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.ProgramVersionStatus;
import com.dess.academic.domain.RetakeRule;
import com.dess.assessment.application.ProgramAverage;
import com.dess.assessment.application.ProgramAverageLine;
import com.dess.assessment.application.ProgramAverageService;
import com.dess.assessment.application.ProgramAverageStatus;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.ProgramAverageRow;
import com.dess.platform.web.view.ProgramAveragesView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * ASM-1: the program averages page lists every student of a version with a readable state.
 */
class ProgramAveragesServletTest
{
    private static final long VERSION = 5L;

    private ProgramAveragesServlet servlet;
    private List<ProgramAverage> averages;
    private RetakeRule updatedRule;
    private long updatedProgramId;

    @BeforeEach
    void setUp() throws Exception
    {
        Messages.use(Locale.ENGLISH);
        servlet = new ProgramAveragesServlet();
        UUID course = UUID.randomUUID();
        averages = List.of(
                new ProgramAverage(2L, ProgramAverageStatus.INCOMPLETE, null, List.of(
                        new ProgramAverageLine(UUID.randomUUID(), "Final", course, 4,
                                new BigDecimal("15"), false),
                        new ProgramAverageLine(UUID.randomUUID(), "Partial", course, 2, null,
                                false))),
                new ProgramAverage(1L, ProgramAverageStatus.COMPLETE,
                        new BigDecimal("12.6666666667"), List.of(
                        new ProgramAverageLine(UUID.randomUUID(), "Final", course, 4,
                                new BigDecimal("14"), true),
                        new ProgramAverageLine(UUID.randomUUID(), "Partial", course, 2,
                                new BigDecimal("10"), false))));

        setField("programService", fake(ProgramService.class, Map.of(
                "listAll", args -> List.of(new AcademicProgram(1L, "LIC", "Licence informatique",
                        AcademicProgramStatus.ACTIVE)),
                "listVersions", args -> List.of(version()),
                "findVersion", args -> ((Long) args[0]) == VERSION
                        ? Optional.of(version()) : Optional.empty(),
                "updateRetakeRule", this::recordRetakeRule)));
        setField("averageService", fake(ProgramAverageService.class, Map.of(
                "forProgramVersion", args -> averages)));
        setField("peopleService", fake(PeopleService.class, Map.of(
                "listStudentsIncludingInactive", args -> List.of(
                        new StudentProfile(1L, "REG-1"), new StudentProfile(2L, "REG-2")),
                "findById", args -> ((Long) args[0]) == 1L
                        ? Optional.of(new Person(1L, "a@x.org", "Rabe", "Aina", true))
                        : Optional.of(new Person(2L, "b@x.org", "Rasoa", "Miora", true)))));
        setField("authorizationService", new AuthorizationServiceImpl());
    }

    @AfterEach
    void tearDown()
    {
        Messages.clear();
    }

    private Object recordRetakeRule(Object[] args)
    {
        updatedProgramId = (Long) args[0];
        updatedRule = (RetakeRule) args[1];
        return null;
    }

    @Test
    void withoutAVersionAsksToChooseOne() throws Exception
    {
        ProgramAveragesView view = view(admin(), Map.of());

        assertFalse(view.isVersionChosen());
        assertEquals(2, view.getVersionOptions().size());
        assertEquals("Licence informatique · version V2026",
                view.getVersionOptions().get(1).getLabel());
        assertEquals("Choose a program version", view.getEmptyState().getTitle());
        assertTrue(view.getRows().isEmpty());
    }

    @Test
    void showsEachStudentWithTheAverageOrWhatIsMissing() throws Exception
    {
        ProgramAveragesView view = view(admin(), Map.of("programVersionId", "5"));

        assertTrue(view.isVersionChosen());
        assertTrue(view.getVersionOptions().get(1).isSelected());
        assertEquals("2 students", view.getCountLabel());
        ProgramAverageRow aina = view.getRows().get(0);
        assertEquals("Aina Rabe", aina.getStudentName(), "rows are sorted by name");
        assertEquals("REG-1", aina.getRegistrationNumber());
        assertEquals("12.67", aina.getAverageLabel());
        assertEquals("Complete", aina.getState().getLabel());
        assertEquals(List.of("Final: 14/20 from the retake, 4 credits",
                "Partial: 10/20, 2 credits"), aina.getCalculation());
        ProgramAverageRow miora = view.getRows().get(1);
        assertFalse(miora.isHasAverage());
        assertEquals("No average yet", miora.getAverageLabel());
        assertEquals("Incomplete: 1 grade missing", miora.getState().getLabel());
        assertEquals("warn", miora.getState().getTone());
        assertEquals("Partial: no grade yet, 2 credits", miora.getCalculation().get(1));
    }

    @Test
    void aVersionWithoutStudentsSaysSo() throws Exception
    {
        averages = List.of();

        ProgramAveragesView view = view(admin(), Map.of("programVersionId", "5"));

        assertEquals("No student in this version", view.getEmptyState().getTitle());
    }

    @Test
    void anUnreadableVersionIdMeansNothingChosen() throws Exception
    {
        ProgramAveragesView view = view(admin(), Map.of("programVersionId", "abc"));

        assertFalse(view.isVersionChosen());
    }

    @Test
    void anUnknownVersionIsNotFound() throws Exception
    {
        assertEquals(404, status(admin(), Map.of("programVersionId", "99")));
    }

    @Test
    void anAccountWithoutAssessmentReadIsRefused() throws Exception
    {
        SessionUser peopleReader = SessionUser.from(new UserAccount("u-r", "reader", "Reader",
                "hash", true, Set.of(RoleCatalog.forModule("people", false))));

        assertEquals(403, status(peopleReader, Map.of()));
    }

    @Test
    void aProfessorMayReadTheAverages() throws Exception
    {
        SessionUser professor = SessionUser.from(new UserAccount("u-p", "prof", "Prof",
                "hash", true, Set.of(RoleCatalog.professor())));

        assertEquals(2, view(professor, Map.of("programVersionId", "5")).getRows().size());
    }

    @Test
    void aProfessorChoosesTheRetakeRuleOfTheProgram() throws Exception
    {
        SessionUser professor = SessionUser.from(new UserAccount("u-p", "prof", "Prof",
                "hash", true, Set.of(RoleCatalog.professor())));
        int[] status = {200};

        servlet.doPost(request(professor,
                        Map.of("programVersionId", "5", "retakeRule", "REPLACE"),
                        new HashMap<>(), new AtomicReference<>()),
                response(status));

        assertEquals(RetakeRule.REPLACE, updatedRule);
        assertEquals(1L, updatedProgramId);
    }

    @Test
    void aStudentCannotChooseTheRetakeRule() throws Exception
    {
        SessionUser student = SessionUser.from(new UserAccount("u-s", "stud", "Stud",
                "hash", true, Set.of(RoleCatalog.student())));
        int[] status = {200};

        servlet.doPost(request(student,
                        Map.of("programVersionId", "5", "retakeRule", "BEST"),
                        new HashMap<>(), new AtomicReference<>()),
                response(status));

        assertEquals(403, status[0]);
        assertNull(updatedRule);
    }

    // ------------------------------------------------------------------ helpers

    private static ProgramVersion version()
    {
        return new ProgramVersion(VERSION, 1L, "V2026", LocalDate.of(2026, 9, 1), null,
                ProgramVersionStatus.ACTIVE, 0, null, null);
    }

    private ProgramAveragesView view(SessionUser user, Map<String, String> params)
            throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        int[] status = {200};
        servlet.doGet(request(user, params, attributes, forward), response(status));
        assertEquals(200, status[0]);
        assertEquals("/WEB-INF/views/results/averages.jsp", forward.get());
        ProgramAveragesView view = (ProgramAveragesView) attributes.get("page");
        assertNotNull(view);
        return view;
    }

    private int status(SessionUser user, Map<String, String> params) throws Exception
    {
        int[] status = {200};
        servlet.doGet(request(user, params, new HashMap<>(), new AtomicReference<>()),
                response(status));
        return status[0];
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator", "hash",
                true, Set.of(RoleCatalog.admin())));
    }

    private interface Answer
    {
        Object answer(Object[] args);
    }

    /** Fakes only the methods a test needs; any other call fails loudly. */
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Map<String, Answer> answers)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) ->
                {
                    Answer answer = answers.get(method.getName());
                    if (answer == null)
                    {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    return answer.answer(args);
                });
    }

    private void setField(String name, Object value) throws Exception
    {
        Field field = ProgramAveragesServlet.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(servlet, value);
    }

    private static HttpServletResponse response(int[] status)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "setStatus", "sendError" -> {
                        status[0] = (int) args[0];
                        yield null;
                    }
                    default -> null;
                });
    }

    private static HttpServletRequest request(SessionUser user, Map<String, String> params,
                                              Map<String, Object> attributes,
                                              AtomicReference<String> forward)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName())
                        && SessionUser.SESSION_ATTRIBUTE.equals(args[0]) ? user : null);
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(), new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> attributes.get(args[0]);
                    case "getRequestDispatcher" -> {
                        forward.set((String) args[0]);
                        yield dispatcher;
                    }
                    default -> null;
                });
    }
}
