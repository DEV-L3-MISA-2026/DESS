package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionStatus;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.SessionCandidatesView;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

class SessionCandidatesServletTest
{
    private static final UUID SESSION_ID =
            UUID.fromString("d266c2db-4161-4198-8566-28af47569a2f");

    private SessionCandidatesServlet servlet;
    private Map<String, String> params;
    private Map<String, Object> attributes;
    private AtomicReference<String> forwarded;
    private AtomicInteger errorStatus;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new SessionCandidatesServlet();
        params = new HashMap<>();
        attributes = new HashMap<>();
        forwarded = new AtomicReference<>();
        errorStatus = new AtomicInteger(200);

        ExamSession session = new ExamSession(SESSION_ID,
                UUID.fromString("00000000-0000-4000-8000-00000000e050"),
                UUID.fromString("00000000-0000-4000-8000-00000000e04a"),
                OffsetDateTime.parse("2026-12-10T09:00Z"),
                OffsetDateTime.parse("2026-12-10T11:00Z"),
                List.of(9200002L), List.of(), OffsetDateTime.now(ZoneOffset.UTC), "admin",
                ExamSessionStatus.ACTIVE, null, null);

        inject("examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" -> Optional.of(session);
                    case "findAll" -> List.of(session);
                    default -> null;
                }));
        inject("assessmentService", proxy(AssessmentService.class,
                (proxy, method, args) -> List.of()));
        inject("roomService", proxy(RoomService.class,
                (proxy, method, args) -> Optional.empty()));
        inject("peopleService", proxy(PeopleService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listStudents" ->
                            List.of(new StudentProfile(9200002L, "UA-TEST-001"));
                    case "findById" -> Optional.of(
                            new Person(9200002L, "miora@test.local", "Ranaivo", "Miora", true));
                    default -> null;
                }));
        inject("eligibilityService", proxy(EligibilityService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "eligibleStudents" -> List.of(9200002L);
                    default -> List.of();
                }));
        inject("authorizationService", proxy(AuthorizationService.class,
                (proxy, method, args) -> true));
    }

    @Test
    void eligibleStudentsShowRegistrationNumberNotInternalId() throws Exception
    {
        params.put("sessionId", SESSION_ID.toString());

        servlet.doGet(request(), response());

        assertTrue(forwarded.get().contains("session-candidates"));
        SessionCandidatesView view = (SessionCandidatesView) attributes.get("page");
        assertEquals(1, view.getGroup().getCandidates().size());
        // The registration number is shown, never the internal person number.
        assertEquals("Miora Ranaivo (UA-TEST-001)",
                view.getGroup().getCandidates().get(0).getLabel());
        assertFalse(view.getGroup().getSessionLabel().contains(SESSION_ID.toString()));
        assertEquals("selected",
                view.getGroup().getCandidates().get(0).getSelectedAttribute());
    }

    @Test
    void missingSessionIdIsRejected() throws Exception
    {
        servlet.doGet(request(), response());

        assertEquals(400, errorStatus.get());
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
                SessionCandidatesServlet.class.getDeclaredField(field);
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
                    case "sendError" ->
                    {
                        errorStatus.set((int) args[0]);
                        yield null;
                    }
                    case "sendRedirect" ->
                    {
                        forwarded.set((String) args[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
