package com.dess.platform.web;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.Course;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.platform.web.view.AssessmentsView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssessmentsServletTest
{
    private AssessmentsServlet servlet;
    private FakeAssessmentService assessmentService;
    private FakeCourseService courseService;
    private Course course;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new AssessmentsServlet();
        assessmentService = new FakeAssessmentService();
        course = Course.create("CS101", "Algorithms");
        courseService = new FakeCourseService(List.of(course));

        setField(servlet, "assessmentService", assessmentService);
        setField(servlet, "courseService", courseService);
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void teacherSeesTheListWithoutTheCreateForm() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(teacher(), Map.of(), attributes, new HashMap<>(), forward),
                response.proxy());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/assessments/index.jsp", forward.get());
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertFalse(view.getChrome().writable());
        assertFalse(view.isCanWrite());
        assertEquals(Boolean.FALSE, attributes.get("canWrite"));
    }

    @Test
    void teacherCannotCreateAnAssessment() throws Exception
    {
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(teacher(), validForm(), new HashMap<>(), new HashMap<>(),
                forward), response.proxy());

        assertEquals(403, response.status);
        assertEquals(0, assessmentService.createCalls);
        assertNull(response.redirect);
    }

    @Test
    void invalidFormReturns400AndKeepsTheEnteredValues() throws Exception
    {
        Map<String, String> form = validForm();
        form.put("title", "Final exam");
        form.put("maximumScore", "not-a-number");
        form.put("durationMinutes", "0");

        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, attributes, new HashMap<>(), forward),
                response.proxy());

        assertEquals(400, response.status);
        assertEquals("/WEB-INF/views/assessments/index.jsp", forward.get());
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertEquals("Final exam", view.getForm().get("title"));
        assertEquals("not-a-number", view.getForm().get("maximumScore"));
        assertEquals("0", view.getForm().get("durationMinutes"));
        assertTrue(view.getErrors().containsKey("maximumScore"));
        assertTrue(view.getErrors().containsKey("durationMinutes"));
        assertEquals(0, assessmentService.createCalls);
    }

    @Test
    void validFormCreatesAndTheAssessmentStaysVisibleAfterReload() throws Exception
    {
        Map<String, Object> session = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), validForm(), new HashMap<>(), session, forward),
                response.proxy());

        assertEquals(1, assessmentService.createCalls);
        assertEquals("/dess/app/assessments", response.redirect);
        assertEquals("success", session.get("flashKind"));

        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> reloadForward = new AtomicReference<>();
        FakeResponse reload = new FakeResponse();

        servlet.doGet(request(admin(), Map.of(), attributes, session, reloadForward),
                reload.proxy());

        assertEquals(200, reload.status);
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertEquals(1, view.getAssessments().size());
        assertEquals("Final exam", view.getAssessments().get(0).getTitle());
        assertEquals("CS101 - Algorithms", view.getAssessments().get(0).getCourse());
        assertEquals("Exam", view.getAssessments().get(0).getType());
        assertEquals("20.00", view.getAssessments().get(0).getMaximumScore());
        assertEquals("90 min", view.getAssessments().get(0).getDuration());
        assertEquals("Active", view.getAssessments().get(0).getStatus().getLabel());
    }

    @Test
    void unknownActionReturns400() throws Exception
    {
        Map<String, String> form = validForm();
        form.put("action", "delete");

        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        assertEquals(400, response.status);
        assertEquals("Unknown action.", response.error);
        assertEquals(0, assessmentService.createCalls);
    }

    private static Map<String, String> validForm()
    {
        Map<String, String> form = new HashMap<>();
        form.put("action", "createAssessment");
        form.put("title", "Final exam");
        form.put("type", "EXAM");
        form.put("maximumScore", "20.00");
        form.put("durationMinutes", "90");
        return form;
    }

    private HttpServletRequest request(SessionUser user, Map<String, String> params,
                                       Map<String, Object> attributes,
                                       Map<String, Object> sessionAttributes,
                                       AtomicReference<String> forward)
    {
        Map<String, String> values = new HashMap<>(params);
        values.putIfAbsent("courseId", course.id().toString());

        HttpSession session = session(user, sessionAttributes);
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(),
                new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> values.get(args[0]);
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
                    case "setCharacterEncoding" -> null;
                    default -> null;
                });
    }

    private static HttpSession session(SessionUser user, Map<String, Object> attributes)
    {
        attributes.put(SessionUser.SESSION_ATTRIBUTE, user);

        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> attributes.get(args[0]);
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
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator", "hash",
                true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser teacher()
    {
        return SessionUser.from(new UserAccount("u-teacher", "teacher", "Teacher", "hash",
                true, Set.of(RoleCatalog.professor())));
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
        private String redirect;
        private String error;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            redirect = (String) args[0];
                            yield null;
                        }
                        case "sendError" -> {
                            status = (int) args[0];
                            error = args.length > 1 ? (String) args[1] : "";
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class FakeAssessmentService implements AssessmentService
    {
        private final Map<UUID, Assessment> assessments = new LinkedHashMap<>();
        private int createCalls;

        @Override
        public Assessment create(CreateAssessmentCommand command)
        {
            createCalls++;
            Assessment assessment = Assessment.create(command.courseId(), command.title(),
                    command.type(), command.maximumScore(), command.durationMinutes());
            assessments.put(assessment.id(), assessment);
            return assessment;
        }

        @Override
        public Assessment get(UUID id)
        {
            return assessments.get(id);
        }

        @Override
        public List<Assessment> list()
        {
            return List.copyOf(assessments.values());
        }

        @Override
        public List<Assessment> listByCourse(UUID courseId)
        {
            return assessments.values().stream()
                    .filter(assessment -> assessment.courseId().equals(courseId))
                    .toList();
        }

        @Override
        public Assessment deactivate(UUID id)
        {
            throw new UnsupportedOperationException("not used by this test");
        }
    }

    private static final class FakeCourseService implements CourseService
    {
        private final List<Course> courses;

        private FakeCourseService(List<Course> courses)
        {
            this.courses = List.copyOf(courses);
        }

        @Override
        public Course create(CreateCourseCommand command)
        {
            throw new UnsupportedOperationException("not used by this test");
        }

        @Override
        public Course get(UUID id)
        {
            return courses.stream()
                    .filter(course -> course.id().equals(id))
                    .findFirst()
                    .orElseThrow(() -> new CourseNotFoundException("course not found: " + id));
        }

        @Override
        public List<Course> list()
        {
            return courses;
        }
    }
}
