package com.dess.platform.web;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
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

import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseService;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.ExamSessionsView;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamSessionsServletTest
{
    @Test
    void hubShowsOnlyPendingRequestsInScopeToAnEditor() throws Exception
    {
        ExamSessionsView view = get(editor(true));

        assertTrue(view.isShowRequests());
        assertEquals(1, view.getPendingCount());
        assertEquals("1 pending request", view.getPendingCountLabel());
        assertEquals("Web exam", view.getPendingRequests().get(0).getAssessment());
        assertTrue(view.getPendingRequests().get(0).isPending());
    }

    @Test
    void hubHidesRequestsFromAReader() throws Exception
    {
        ExamSessionsView view = get(editor(false));

        assertFalse(view.isShowRequests());
        assertTrue(view.getPendingRequests().isEmpty());
    }

    private ExamSessionsView get(SessionUser user) throws Exception
    {
        ExamSessionsServlet servlet = new ExamSessionsServlet();
        Course course = Course.create("WEB101", "Web Development");
        Assessment assessment = Assessment.create(course.id(), "Web exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 90);
        Room room = Room.create("R101", "Room 101", 30);
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2);
        ExamSessionRequest pendingIn = request(assessment, room, start,
                ExamSessionRequestStatus.PENDING, null);
        ExamSessionRequest pendingOut = request(assessment, room,
                start.plusDays(1), ExamSessionRequestStatus.PENDING, null);
        ExamSessionRequest approvedIn = request(assessment, room,
                start.plusDays(2), ExamSessionRequestStatus.APPROVED,
                UUID.randomUUID());

        setField(servlet, "authorizationService",
                new AuthorizationServiceImpl());
        setField(servlet, "requestService",
                proxy(ExamSessionRequestService.class,
                        (proxy, method, args) -> switch (method.getName())
                        {
                            case "findAll" -> List.of(pendingIn, pendingOut,
                                    approvedIn);
                            case "inScope" -> "info".equals(args[1])
                                    && !pendingOut.id().equals(
                                            ((ExamSessionRequest) args[0]).id());
                            default -> null;
                        }));
        setField(servlet, "peopleService", proxy(PeopleService.class,
                (proxy, method, args) -> "findById".equals(method.getName())
                        ? Optional.of(new Person(10L, "prof@example.com",
                                "Rabe", "Jean", true))
                        : null));
        setField(servlet, "assessmentService", proxy(AssessmentService.class,
                (proxy, method, args) -> "get".equals(method.getName())
                        ? assessment : null));
        setField(servlet, "courseService", proxy(CourseService.class,
                (proxy, method, args) -> "list".equals(method.getName())
                        ? List.of(course) : null));
        setField(servlet, "hierarchyService",
                proxy(AssessmentHierarchyService.class,
                        (proxy, method, args) -> "pathsForCourse"
                                .equals(method.getName())
                                || "pathsForAssessment"
                                .equals(method.getName()) ? List.of() : null));
        setField(servlet, "roomService", proxy(RoomService.class,
                (proxy, method, args) -> "findById".equals(method.getName())
                        ? Optional.of(room) : null));

        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        servlet.doGet(request(user, attributes, forward), response());
        assertEquals("/WEB-INF/views/exam-sessions/index.jsp", forward.get());
        return (ExamSessionsView) attributes.get("page");
    }

    private static ExamSessionRequest request(Assessment assessment, Room room,
                                              OffsetDateTime start,
                                              ExamSessionRequestStatus status,
                                              UUID createdSessionId)
    {
        return new ExamSessionRequest(UUID.randomUUID(), 10L, UUID.randomUUID(),
                assessment.id(), room.id(), start, start.plusHours(1),
                List.of(1L), List.of(10L), status, start.minusDays(1),
                status == ExamSessionRequestStatus.PENDING ? null : start,
                status == ExamSessionRequestStatus.PENDING ? null : "admin",
                null, createdSessionId);
    }

    private static SessionUser editor(boolean canWrite)
    {
        return SessionUser.from(new UserAccount(
                "u-editor", "editor", "Editor", "hash", true,
                Set.of(RoleCatalog.forModule("assessment", canWrite)), "info"));
    }

    private static HttpServletRequest request(SessionUser user,
                                              Map<String, Object> attributes,
                                              AtomicReference<String> forward)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE
                            .equals(args[0]) ? user : attributes.get(args[0]);
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> {
                        attributes.remove(args[0]);
                        yield null;
                    }
                    default -> null;
                });
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess-app";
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

    private static HttpServletResponse response()
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> null);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type,
                               java.lang.reflect.InvocationHandler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[]{type}, handler);
    }

    private static void setField(Object target, String name, Object value)
            throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
