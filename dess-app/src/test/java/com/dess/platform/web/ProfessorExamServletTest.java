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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.Course;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.ProfessorExamsView;
import com.dess.platform.web.view.ProfessorMessageView;
import com.dess.platform.web.view.ProfessorSessionView;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfessorExamServletTest
{
    private static final long PROF_ID = 10L;
    private static final long OTHER_PROF_ID = 11L;
    private static final long STUDENT_ID = 1L;
    private static final long STUDENT_TWO_ID = 2L;
    private static final String PROF_EMAIL = "prof@example.com";

    private ProfessorExamServlet servlet;
    private ExamSession pastSession;
    private ExamSession nextSession;
    private ExamSession laterSession;
    private ExamSession otherProfSession;
    private ExamSession sharedSameProfSession;
    private Assessment assessment;

    @AfterEach
    void clearLocale()
    {
        Messages.clear();
    }

    @BeforeEach
    void setUp() throws Exception
    {
        Messages.use(java.util.Locale.ENGLISH);
        servlet = new ProfessorExamServlet();

        Room room = Room.create("R101", "Room 101", 30);
        Course course = Course.create("CS101", "Algorithms");
        assessment = Assessment.create(course.id(), "Algorithms exam",
                AssessmentType.EXAM, new BigDecimal("20.00"), 60);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        pastSession = ExamSession.create(assessment.id(), room.id(),
                        now.minusDays(2), now.minusDays(2).plusHours(2), "admin")
                .withCandidates(List.of(STUDENT_ID))
                .withInvigilators(List.of(PROF_ID));
        nextSession = ExamSession.create(assessment.id(), room.id(),
                        now.plusDays(1), now.plusDays(1).plusHours(2), "admin")
                .withCandidates(List.of(STUDENT_ID, STUDENT_TWO_ID))
                .withInvigilators(List.of(PROF_ID, OTHER_PROF_ID));
        laterSession = ExamSession.create(assessment.id(), room.id(),
                        now.plusDays(3), now.plusDays(3).plusHours(2), "admin")
                .withCandidates(List.of(STUDENT_ID))
                .withInvigilators(List.of(PROF_ID));
        otherProfSession = ExamSession.create(assessment.id(), room.id(),
                        now.plusDays(1), now.plusDays(1).plusHours(2), "admin")
                .withCandidates(List.of(STUDENT_ID))
                .withInvigilators(List.of(OTHER_PROF_ID));
        sharedSameProfSession = ExamSession.create(assessment.id(), room.id(),
                        now.plusDays(1), now.plusDays(1).plusHours(2), "admin")
                .withCandidates(List.of(STUDENT_TWO_ID))
                .withInvigilators(List.of(PROF_ID));

        installServices(room, course);
    }

    @Test
    void homeListsOnlyOwnInvigilationSessionsNextFirst() throws Exception
    {
        PageResult response = get(professor(), null, Map.of());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/professor/index.jsp", response.forward);
        ProfessorExamsView view = (ProfessorExamsView) response.page;
        assertEquals(4, view.getSessions().size());
        assertTrue(view.getSessions().stream().anyMatch(row ->
                row.getSessionId().equals(nextSession.id().toString())));
        assertTrue(view.getSessions().stream().anyMatch(row ->
                row.getSessionId().equals(sharedSameProfSession.id().toString())));
        assertEquals(laterSession.id().toString(), view.getSessions().get(2).getSessionId());
        assertEquals(pastSession.id().toString(), view.getSessions().get(3).getSessionId());
        assertEquals("Algorithms exam", view.getSessions().get(0).getAssessment());
        assertEquals("CS101 - Algorithms", view.getSessions().get(0).getCourse());
        assertEquals("R101 - Room 101", view.getSessions().get(0).getRoom());
        assertEquals(2, view.getSessions().stream()
                .filter(row -> row.getSessionId().equals(nextSession.id().toString()))
                .findFirst().orElseThrow().getCandidateCount());
        assertEquals("Confirmed", view.getSessions().get(0).getStatus().getLabel());
        assertEquals("Results not published yet",
                view.getSessions().get(0).getPublication().getLabel());
        assertTrue(view.getSessions().stream()
                .noneMatch(row -> row.getSessionId().equals(otherProfSession.id().toString())));
    }

    @Test
    void detailShowsCandidatesSeatsPlanInvigilatorsAndPublication() throws Exception
    {
        PageResult response = get(professor(), "/session",
                Map.of("sessionId", nextSession.id().toString()));

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/professor/session.jsp", response.forward);
        ProfessorSessionView view = (ProfessorSessionView) response.page;
        assertEquals("Algorithms exam", view.getAssessment());
        assertEquals(2, view.getCandidates().size());
        assertEquals("Seat 5", view.getCandidates().stream()
                .filter(row -> row.getName().contains("Aina"))
                .findFirst().orElseThrow().getSeat());
        assertEquals("Seat not assigned yet", view.getCandidates().stream()
                .filter(row -> row.getName().contains("Miora"))
                .findFirst().orElseThrow().getSeat());
        assertEquals(2, view.getInvigilators().size());
        assertEquals("Results not published yet", view.getPublication().getLabel());
        assertEquals(2, view.getSeats().size());
        assertEquals(3, view.getCandidateCount());
        assertTrue(view.isMultiSession());
        assertTrue(!view.getRows().isEmpty());
        assertEquals(200, get(professor(), "/session",
                Map.of("sessionId", sharedSameProfSession.id().toString())).status);
    }

    @Test
    void publishedStateIsShownReadOnly() throws Exception
    {
        setField(servlet, "resultService", proxy(ResultService.class,
                (proxy, method, args) -> "publicationFor".equals(method.getName())
                        ? Optional.of(ResultPublication.publish(assessment.id(), "admin"))
                        : null));

        PageResult response = get(professor(), "/session",
                Map.of("sessionId", nextSession.id().toString()));

        ProfessorSessionView view = (ProfessorSessionView) response.page;
        assertEquals("Results published", view.getPublication().getLabel());
        assertTrue(view.getPublicationNote().contains("Published on"));
    }

    @Test
    void anotherProfessorsSessionIsRefusedByUrl() throws Exception
    {
        PageResult response = get(professor(), "/session",
                Map.of("sessionId", otherProfSession.id().toString()));

        assertEquals(403, response.status);
        assertNull(response.forward);
    }

    @Test
    void unknownAndInvalidSessionsAreRefused() throws Exception
    {
        assertEquals(404, get(professor(), "/session",
                Map.of("sessionId", UUID.randomUUID().toString())).status);
        assertEquals(400, get(professor(), "/session",
                Map.of("sessionId", "not-a-uuid")).status);
        assertEquals(404, get(professor(), "/unknown", Map.of()).status);
    }

    @Test
    void professorWithoutLinkedProfileSeesAClearMessage() throws Exception
    {
        PageResult response = get(user("unknown@example.com", RoleCatalog.professor()),
                null, Map.of());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/professor/message.jsp", response.forward);
        ProfessorMessageView view = (ProfessorMessageView) response.page;
        assertEquals("Professor profile unavailable", view.getState().getTitle());
        assertTrue(view.getState().getMessage().contains("No professor profile"));
    }

    @Test
    void nonProfessorIsForbiddenAndAnonymousIsUnauthorized() throws Exception
    {
        assertEquals(403, get(user("student@example.com", RoleCatalog.student()),
                null, Map.of()).status);
        assertEquals(401, get(null, null, Map.of()).status);
    }

    private void installServices(Room room, Course course) throws Exception
    {
        Map<Long, Person> people = Map.of(
                PROF_ID, new Person(PROF_ID, PROF_EMAIL, "Rabe", "Jean", true),
                OTHER_PROF_ID, new Person(OTHER_PROF_ID, "other@example.com",
                        "Rasoa", "Paul", true),
                STUDENT_ID, new Person(STUDENT_ID, "aina@example.com", "Rabe", "Aina", true),
                STUDENT_TWO_ID, new Person(STUDENT_TWO_ID, "miora@example.com",
                        "Rasoa", "Miora", true));
        setField(servlet, "peopleService", proxy(PeopleService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findByEmail" -> people.values().stream()
                            .filter(person -> person.email().equalsIgnoreCase((String) args[0]))
                            .findFirst();
                    case "findById" -> Optional.ofNullable(people.get((Long) args[0]));
                    case "teacherExists" -> (Long) args[0] == PROF_ID
                            || (Long) args[0] == OTHER_PROF_ID;
                    default -> null;
                }));
        setField(servlet, "examSessionService", proxy(ExamSessionService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findAll" -> List.of(pastSession, laterSession, otherProfSession,
                            nextSession, sharedSameProfSession);
                    case "findById" -> List.of(pastSession, nextSession, laterSession,
                                    otherProfSession, sharedSameProfSession).stream()
                            .filter(session -> session.id().equals(args[0]))
                            .findFirst();
                    // The next session shares its room with the other
                    // professor's session: the plan is common to both.
                    case "sharedRoomSessions" -> nextSession.id().equals(args[0])
                            ? List.of(nextSession, otherProfSession)
                            : List.of(pastSession, nextSession, laterSession,
                                    otherProfSession, sharedSameProfSession).stream()
                                    .filter(session -> session.id().equals(args[0]))
                                    .toList();
                    case "sharedSeatingList" -> nextSession.id().equals(args[0])
                            ? List.of(new SeatAssignment(nextSession.id(), STUDENT_ID, 5),
                                    new SeatAssignment(otherProfSession.id(), STUDENT_ID, 6))
                            : List.of();
                    case "seatingList" -> nextSession.id().equals(args[0])
                            ? List.of(new SeatAssignment(nextSession.id(), STUDENT_ID, 5))
                            : List.of();
                    default -> null;
                }));
        setField(servlet, "assessmentService", proxy(AssessmentService.class,
                (proxy, method, args) -> "list".equals(method.getName())
                        ? List.of(assessment) : null));
        setField(servlet, "resultService", proxy(ResultService.class,
                (proxy, method, args) -> "publicationFor".equals(method.getName())
                        ? Optional.empty() : null));
        setField(servlet, "roomService", proxy(RoomService.class,
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findAll" -> List.of(room);
                    case "findById" -> Optional.of(room);
                    default -> null;
                }));
        setField(servlet, "courseService", proxy(CourseService.class,
                (proxy, method, args) -> "list".equals(method.getName())
                        ? List.of(course) : null));
        setField(servlet, "groupEnrollmentService", proxy(GroupEnrollmentService.class,
                (proxy, method, args) -> "listByStudent".equals(method.getName())
                        ? List.of() : null));
        setField(servlet, "studentGroupService", new StudentGroupService(
                new StudentGroupRepository()
                {
                    @Override
                    public Optional<com.dess.academic.domain.StudentGroup> findById(UUID id)
                    {
                        return Optional.empty();
                    }
                }));
    }

    private PageResult get(SessionUser user, String pathInfo, Map<String, String> params)
            throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();
        servlet.doGet(request(user, pathInfo, params, attributes, forward), response.proxy());
        PageResult result = new PageResult();
        result.status = response.status;
        result.forward = forward.get();
        result.page = attributes.get("page");
        return result;
    }

    private HttpServletRequest request(SessionUser user, String pathInfo,
                                       Map<String, String> params,
                                       Map<String, Object> attributes,
                                       AtomicReference<String> forward)
    {
        HttpSession session = user == null ? null : (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE.equals(args[0])
                            ? user : null;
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
                    case "getPathInfo" -> pathInfo;
                    case "getContextPath" -> "/dess-app";
                    case "getParameter" -> params.get(args[0]);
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

    private static SessionUser professor()
    {
        return user(PROF_EMAIL, RoleCatalog.professor());
    }

    private static SessionUser user(String username, com.dess.security.domain.Role role)
    {
        return SessionUser.from(new UserAccount("u-" + username, username,
                "Signed in", "hash", true, Set.of(role)));
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(),
                new Class<?>[]{type}, handler);
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class FakeResponse
    {
        private int status = 200;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus", "sendError" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class PageResult
    {
        private int status;
        private String forward;
        private Object page;
    }
}
