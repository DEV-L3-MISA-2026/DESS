package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.ExamDetailView;
import com.dess.platform.web.view.PendingSessionRequestsView;
import com.dess.platform.web.view.RequestedSessionDetailView;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

/**
 * Approval and disapproval live in the requested session detail, reached
 * from the dedicated pending requests page or the assessment detail. The
 * requests page only lists cards and cannot decide anything.
 */
class RequestedSessionDetailTest
{
    private final Course course = Course.create("INF101", "Java");
    private final Assessment assessment = Assessment.create(course.id(),
            "Examen Java", AssessmentType.EXAM, new BigDecimal("20.00"), 60);
    private final Room room = Room.create("A1", "Salle A1", 40);
    private final OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC)
            .plusDays(3).withMinute(0).withSecond(0).withNano(0);
    private final ExamSessionRequest pendingIn = request(start);
    private final ExamSessionRequest pendingOut = request(start.plusDays(1));
    private final List<Object[]> decisions = new ArrayList<>();

    private ExamSessionRequest request(OffsetDateTime startsAt)
    {
        return new ExamSessionRequest(UUID.randomUUID(), 10L, UUID.randomUUID(),
                assessment.id(), room.id(), startsAt, startsAt.plusHours(1),
                List.of(101L), List.of(10L), ExamSessionRequestStatus.PENDING,
                startsAt.minusDays(1), null, null, null, null);
    }

    private ExamSessionRequestService requestService()
    {
        return proxy(ExamSessionRequestService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findAll" -> List.of(pendingIn, pendingOut);
                    case "findById" -> Optional.of(pendingIn);
                    case "inScope" -> "info".equals(args[1])
                            && pendingIn.id().equals(
                                    ((ExamSessionRequest) args[0]).id());
                    case "approve" -> {
                        decisions.add(new Object[] {"approve", args[0], args[1],
                                args[5], args[6]});
                        yield pendingIn;
                    }
                    case "reject" -> {
                        decisions.add(new Object[] {"reject", args[0], args[1],
                                args[2], args[3]});
                        yield pendingIn;
                    }
                    default -> null;
                });
    }

    private PeopleService peopleService()
    {
        return proxy(PeopleService.class, (proxy, method, args) ->
                switch (method.getName())
                {
                    case "findById" -> Optional.of(new Person((Long) args[0],
                            "person" + args[0] + "@dess.local", "Rabe", "Jean",
                            true));
                    case "listTeachers" -> List.of(new TeacherProfile(10L,
                            "Enseignant"));
                    default -> null;
                });
    }

    private AssessmentService assessmentService()
    {
        return proxy(AssessmentService.class, (proxy, method, args) ->
                switch (method.getName())
                {
                    case "get" -> assessment;
                    case "list" -> List.of(assessment);
                    default -> null;
                });
    }

    private CourseService courseService()
    {
        return proxy(CourseService.class, (proxy, method, args) ->
                "list".equals(method.getName()) ? List.of(course) : null);
    }

    private RoomService roomService()
    {
        return proxy(RoomService.class, (proxy, method, args) ->
                switch (method.getName())
                {
                    case "findById" -> Optional.of(room);
                    case "findAll" -> List.of(room);
                    default -> null;
                });
    }

    private AssessmentHierarchyService hierarchyService()
    {
        AssessmentHierarchyService.Path path = new AssessmentHierarchyService.Path(
                UUID.randomUUID(), null, "L3 GL", "Génie logiciel",
                List.of(unit("sciences", "Sciences"),
                        unit("info", "Informatique"),
                        unit("gl", "Génie logiciel")));
        return proxy(AssessmentHierarchyService.class, (proxy, method, args) ->
                "pathsForAssessment".equals(method.getName())
                        || "pathsForCourse".equals(method.getName())
                        ? List.of(path) : null);
    }

    private static OrganizationalUnit unit(String id, String name)
    {
        return new OrganizationalUnit(id, id, name, null, "UNIT", null, Map.of());
    }

    private static SessionUser editor(boolean canWrite)
    {
        return SessionUser.from(new UserAccount("u-editor", "editor", "Editor",
                "hash", true,
                Set.of(RoleCatalog.forModule("assessment", canWrite)), "info"));
    }

    private ExamDetailServlet examDetailServlet() throws Exception
    {
        ExamDetailServlet servlet = new ExamDetailServlet();
        setField(servlet, "assessmentService", assessmentService());
        setField(servlet, "examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> "findAll".equals(method.getName())
                        ? List.of() : null));
        setField(servlet, "roomService", roomService());
        setField(servlet, "peopleService", peopleService());
        setField(servlet, "courseService", courseService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "requestService", requestService());
        setField(servlet, "hierarchyService", hierarchyService());
        return servlet;
    }

    private SessionDetailServlet sessionDetailServlet() throws Exception
    {
        SessionDetailServlet servlet = new SessionDetailServlet();
        setField(servlet, "examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> null));
        setField(servlet, "assessmentService", assessmentService());
        setField(servlet, "roomService", roomService());
        setField(servlet, "bookingService", proxy(BookingService.class,
                (proxy, method, args) -> "findAll".equals(method.getName())
                        ? List.of() : null));
        setField(servlet, "peopleService", peopleService());
        setField(servlet, "courseService", courseService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "requestService", requestService());
        setField(servlet, "hierarchyService", hierarchyService());
        return servlet;
    }

    @Test
    void assessmentDetailListsOnlyPendingRequestsInScope() throws Exception
    {
        Exchange exchange = new Exchange(editor(true));
        exchange.parameters.put("assessmentId",
                new String[] {assessment.id().toString()});
        examDetailServlet().doGet(exchange.request(), exchange.response());
        ExamDetailView view = (ExamDetailView) exchange.attributes.get("page");
        assertTrue(view.isShowRequests());
        assertEquals(1, view.getPendingCount());
        assertEquals(pendingIn.id().toString(),
                view.getPendingRequests().get(0).getId());
        assertTrue(view.getPendingRequests().get(0).isPending());
        assertTrue(view.getPendingRequests().get(0).getHierarchy()
                .contains("Sciences"));
        assertEquals("/WEB-INF/views/exam-sessions/exam-detail.jsp",
                exchange.forward.get());
    }

    @Test
    void assessmentDetailHidesRequestsFromReader() throws Exception
    {
        Exchange exchange = new Exchange(editor(false));
        exchange.parameters.put("assessmentId",
                new String[] {assessment.id().toString()});
        examDetailServlet().doGet(exchange.request(), exchange.response());
        ExamDetailView view = (ExamDetailView) exchange.attributes.get("page");
        assertFalse(view.isShowRequests());
        assertTrue(view.getPendingRequests().isEmpty());
    }

    @Test
    void requestedSessionDetailShowsDecisionData() throws Exception
    {
        Exchange exchange = new Exchange(editor(true));
        exchange.parameters.put("requestId",
                new String[] {pendingIn.id().toString()});
        sessionDetailServlet().doGet(exchange.request(), exchange.response());
        RequestedSessionDetailView view = (RequestedSessionDetailView)
                exchange.attributes.get("page");
        assertEquals(pendingIn.id().toString(), view.getRequest().getId());
        assertTrue(view.getRequest().isPending());
        assertTrue(view.getRequest().getHierarchy().contains("Génie logiciel"));
        assertEquals(1, view.getRequest().getCandidateCount());
        assertEquals(1, view.getInvigilators().size());
        assertTrue(view.isCanWrite());
        assertEquals("/WEB-INF/views/exam-sessions/requested-session-detail.jsp",
                exchange.forward.get());
    }

    @Test
    void approveAndDisapproveStayInRequestedSessionDetail() throws Exception
    {
        SessionDetailServlet servlet = sessionDetailServlet();
        Exchange approve = new Exchange(editor(true));
        approve.parameters.put("requestId",
                new String[] {pendingIn.id().toString()});
        approve.parameters.put("action", new String[] {"approveRequest"});
        approve.parameters.put("roomId", new String[] {room.id().toString()});
        approve.parameters.put("startsAt", new String[] {"2027-02-01T09:00"});
        approve.parameters.put("endsAt", new String[] {"2027-02-01T10:00"});
        approve.parameters.put("invigilatorIds", new String[] {"10"});
        servlet.doPost(approve.request(), approve.response());
        assertEquals("/dess-app/app/exam-sessions/detail?requestId="
                + pendingIn.id(), approve.redirect.get());
        assertEquals("approve", decisions.get(0)[0]);
        assertEquals(pendingIn.id(), decisions.get(0)[1]);
        assertEquals("info", decisions.get(0)[4]);

        Exchange reject = new Exchange(editor(true));
        reject.parameters.put("requestId",
                new String[] {pendingIn.id().toString()});
        reject.parameters.put("action", new String[] {"rejectRequest"});
        reject.parameters.put("reason", new String[] {"Salle indisponible"});
        servlet.doPost(reject.request(), reject.response());
        assertEquals("/dess-app/app/exam-sessions/detail?requestId="
                + pendingIn.id(), reject.redirect.get());
        assertEquals("reject", decisions.get(1)[0]);
        assertEquals("Salle indisponible", decisions.get(1)[2]);
    }

    @Test
    void dedicatedRequestsPageListsOnlyPendingInScopeAndCannotDecide()
            throws Exception
    {
        ExamSessionRequestsServlet servlet = new ExamSessionRequestsServlet();
        setField(servlet, "authorizationService",
                new AuthorizationServiceImpl());
        setField(servlet, "requestService", requestService());
        setField(servlet, "peopleService", peopleService());
        setField(servlet, "assessmentService", assessmentService());
        setField(servlet, "courseService", courseService());
        setField(servlet, "hierarchyService", hierarchyService());
        setField(servlet, "roomService", roomService());

        Exchange withId = new Exchange(editor(true));
        withId.parameters.put("requestId",
                new String[] {pendingIn.id().toString()});
        servlet.doGet(withId.request(), withId.response());
        assertEquals("/dess-app/app/exam-sessions/detail?requestId="
                + pendingIn.id(), withId.redirect.get());

        Exchange page = new Exchange(editor(true));
        servlet.doGet(page.request(), page.response());
        PendingSessionRequestsView view = (PendingSessionRequestsView)
                page.attributes.get("page");
        assertEquals(1, view.getPendingCount());
        assertEquals(pendingIn.id().toString(),
                view.getPendingRequests().get(0).getId());
        assertEquals("/WEB-INF/views/exam-sessions/requests.jsp",
                page.forward.get());

        Exchange post = new Exchange(editor(true));
        post.parameters.put("requestId",
                new String[] {pendingIn.id().toString()});
        post.parameters.put("action", new String[] {"approveRequest"});
        servlet.doPost(post.request(), post.response());
        assertEquals(HttpServletResponse.SC_FORBIDDEN, post.error.get());
        assertTrue(decisions.isEmpty());
    }

    private static final class Exchange
    {
        private final SessionUser user;
        final Map<String, String[]> parameters = new HashMap<>();
        final Map<String, Object> attributes = new HashMap<>();
        final Map<String, Object> sessionAttributes = new HashMap<>();
        final AtomicReference<String> forward = new AtomicReference<>();
        final AtomicReference<String> redirect = new AtomicReference<>();
        final AtomicReference<Integer> error = new AtomicReference<>(0);

        Exchange(SessionUser user)
        {
            this.user = user;
        }

        HttpServletRequest request()
        {
            HttpSession session = proxy(HttpSession.class,
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE
                                .equals(args[0]) ? user
                                : sessionAttributes.get(args[0]);
                        case "setAttribute" -> {
                            sessionAttributes.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "removeAttribute" -> {
                            sessionAttributes.remove(args[0]);
                            yield null;
                        }
                        default -> null;
                    });
            RequestDispatcher dispatcher = proxy(RequestDispatcher.class,
                    (proxy, method, args) -> null);
            return proxy(HttpServletRequest.class,
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "getSession" -> session;
                        case "getContextPath" -> "/dess-app";
                        case "getParameter" -> {
                            String[] values = parameters.get(args[0]);
                            yield values == null || values.length == 0
                                    ? null : values[0];
                        }
                        case "getParameterValues" -> parameters.get(args[0]);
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

        HttpServletResponse response()
        {
            return proxy(HttpServletResponse.class,
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "sendRedirect" -> {
                            redirect.set((String) args[0]);
                            yield null;
                        }
                        case "sendError", "setStatus" -> {
                            error.set((Integer) args[0]);
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[] {type}, handler);
    }

    private static void setField(Object target, String name, Object value)
            throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
