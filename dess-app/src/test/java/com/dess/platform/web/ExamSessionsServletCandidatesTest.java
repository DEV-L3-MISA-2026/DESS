package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityReason;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

class ExamSessionsServletCandidatesTest
{
    private static final UUID ASSESSMENT_ID =
            UUID.fromString("00000000-0000-4000-8000-00000000e050");
    private static final UUID ROOM_ID =
            UUID.fromString("00000000-0000-4000-8000-00000000e04a");
    private static final UUID SESSION_ID =
            UUID.fromString("d266c2db-4161-4198-8566-28af47569a2f");

    private ExamSessionsServlet servlet;
    private Map<String, String> params;
    private Map<String, String[]> multiParams;
    private Map<String, Object> attributes;
    private AtomicReference<String> redirect;
    private AtomicReference<String> forwarded;
    private AtomicReference<List<Long>> linked;
    private AtomicReference<List<Long>> invigilated;
    private boolean eligible;
    private ExamSession session;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new ExamSessionsServlet();
        params = new HashMap<>();
        multiParams = new HashMap<>();
        attributes = new HashMap<>();
        redirect = new AtomicReference<>();
        forwarded = new AtomicReference<>();
        linked = new AtomicReference<>();
        invigilated = new AtomicReference<>();
        eligible = true;
        session = new ExamSession(SESSION_ID, ASSESSMENT_ID, ROOM_ID,
                OffsetDateTime.parse("2026-12-10T09:00Z"),
                OffsetDateTime.parse("2026-12-10T11:00Z"),
                List.of(), List.of(), OffsetDateTime.now(ZoneOffset.UTC), "admin",
                ExamSessionStatus.ACTIVE, null, null);

        inject("examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" -> Optional.of(session);
                    case "findAll" -> List.of(session);
                    case "withCandidates" ->
                    {
                        linked.set((List<Long>) args[1]);
                        yield session;
                    }
                    case "withInvigilators" ->
                    {
                        invigilated.set((List<Long>) args[1]);
                        yield session;
                    }
                    case "seatingList", "findByDay" -> List.of();
                    default -> null;
                }));
        inject("assessmentService", proxy(AssessmentService.class,
                (proxy, method, args) -> List.of()));
        inject("roomService", proxy(RoomService.class,
                (proxy, method, args) -> List.of()));
        inject("peopleService", proxy(PeopleService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" ->
                    {
                        long id = (long) args[0];
                        yield Optional.of(new Person(id, "e" + id + "@test.local",
                                "Nom" + id, "Pre" + id, true));
                    }
                    case "listStudents" -> List.of(
                            new StudentProfile(9200002L, "UA-TEST-001"),
                            new StudentProfile(9200003L, "UA-TEST-002"));
                    case "listTeachers" ->
                            List.of(new TeacherProfile(9200001L, "Professor"));
                    default -> null;
                }));
        inject("eligibilityService", proxy(EligibilityService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "check" -> new EligibilityService.Eligibility(eligible,
                            eligible ? List.of()
                                    : List.of(EligibilityReason.NO_ACTIVE_PROGRAM_ENROLLMENT));
                    case "eligibleStudents" -> eligible ? List.of(9200002L) : List.of();
                    default -> List.of();
                }));
        inject("authorizationService", proxy(AuthorizationService.class,
                (proxy, method, args) -> method.getName().equals("isPermitted")));
    }

    @Test
    void eligibleCandidateIsLinked() throws Exception
    {
        params.put("action", "linkCandidates");
        params.put("sessionId", SESSION_ID.toString());
        multiParams.put("candidateId", new String[] {"9200002"});

        servlet.doPost(request(), response());

        assertEquals(List.of(9200002L), linked.get());
        assertEquals("/app/exam-sessions", redirect.get());
    }

    @Test
    void ineligibleCandidateIsRejectedWithReason() throws Exception
    {
        eligible = false;
        params.put("action", "linkCandidates");
        params.put("sessionId", SESSION_ID.toString());
        multiParams.put("candidateId", new String[] {"9200002"});

        servlet.doPost(request(), response());

        assertNull(linked.get());
        assertTrue(forwarded.get().contains("exam-sessions"));
        ExamSessionsView view = (ExamSessionsView) attributes.get("page");
        String message = view.getCandidatesErrors().get("candidates");
        assertTrue(message.contains("9200002"));
        assertTrue(message.contains("no active program enrollment"));
    }

    @Test
    void nonTeacherInvigilatorIsRejected() throws Exception
    {
        params.put("action", "assignInvigilators");
        params.put("sessionId", SESSION_ID.toString());
        multiParams.put("invigilatorId", new String[] {"9200002"});

        servlet.doPost(request(), response());

        assertNull(invigilated.get());
        ExamSessionsView view = (ExamSessionsView) attributes.get("page");
        assertTrue(view.getInvigilatorErrors().get("invigilators").contains("9200002"));
    }

    @Test
    void teacherInvigilatorIsAccepted() throws Exception
    {
        params.put("action", "assignInvigilators");
        params.put("sessionId", SESSION_ID.toString());
        multiParams.put("invigilatorId", new String[] {"9200001"});

        servlet.doPost(request(), response());

        assertEquals(List.of(9200001L), invigilated.get());
        assertEquals("/app/exam-sessions", redirect.get());
    }

    @Test
    void studentListNarrowsToTheSessionEligibleStudents() throws Exception
    {
        params.put("candidateSession", SESSION_ID.toString());

        servlet.doGet(request(), response());

        assertTrue(forwarded.get().contains("exam-sessions"));
        ExamSessionsView view = (ExamSessionsView) attributes.get("page");
        assertEquals(1, view.getStudentOptions().size());
        assertTrue(view.getStudentOptions().get(0).getLabel().contains("9200002"));
        assertEquals(1, view.getTeacherOptions().size());
        assertTrue(view.getTeacherOptions().get(0).getLabel().contains("9200001"));
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                handler);
    }

    private void inject(String field, Object value) throws Exception
    {
        java.lang.reflect.Field target =
                ExamSessionsServlet.class.getDeclaredField(field);
        target.setAccessible(true);
        target.set(servlet, value);
    }

    private HttpServletRequest request()
    {
        UserAccount account =
                new UserAccount("u-admin", "admin", "Admin", "hash", true, Set.of());
        SessionUser user = SessionUser.from(account);
        Map<String, Object> sessionAttributes = new HashMap<>();
        sessionAttributes.put(SessionUser.SESSION_ATTRIBUTE, user);

        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[] {HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> sessionAttributes.get((String) args[0]);
                    case "setAttribute" ->
                    {
                        sessionAttributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> sessionAttributes.remove((String) args[0]);
                    default -> null;
                });

        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[] {RequestDispatcher.class},
                (proxy, method, args) -> null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[] {HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get((String) args[0]);
                    case "getParameterValues" -> multiParams.get((String) args[0]);
                    case "getSession" -> session;
                    case "setAttribute" ->
                    {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getAttribute" -> attributes.get((String) args[0]);
                    case "getContextPath" -> "";
                    case "getRequestDispatcher" ->
                    {
                        forwarded.set((String) args[0]);
                        yield dispatcher;
                    }
                    case "setCharacterEncoding" -> null;
                    default -> null;
                });
    }

    private HttpServletResponse response()
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[] {HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "sendRedirect" ->
                    {
                        redirect.set((String) args[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
