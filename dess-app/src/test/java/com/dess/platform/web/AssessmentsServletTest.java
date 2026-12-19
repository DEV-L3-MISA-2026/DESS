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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.domain.Course;
import com.dess.academic.exception.CourseNotFoundException;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.UpdateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.platform.web.view.AssessmentsView;
import com.dess.platform.web.view.PeriodRow;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

class AssessmentsServletTest
{
    private AssessmentsServlet servlet;
    private FakeAssessmentService assessmentService;
    private FakeCourseService courseService;
    private Course course;
    private StudentGroup studentGroup;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new AssessmentsServlet();
        assessmentService = new FakeAssessmentService();
        course = Course.create("CS101", "Algorithms");
        courseService = new FakeCourseService(List.of(course));

        studentGroup = new StudentGroup("L3-A", "Licence 3 A", "unit-1", 1L);
        assessmentService.knownGroupId = studentGroup.id();
        setField(servlet, "assessmentService", assessmentService);
        setField(servlet, "courseService", courseService);
        setField(servlet, "studentGroupService", new StudentGroupService(
                new StudentGroupRepository()
                {
                    @Override
                    public java.util.List<StudentGroup> findAll()
                    {
                        return List.of(studentGroup);
                    }

                    @Override
                    public Optional<StudentGroup> findById(UUID id)
                    {
                        return studentGroup.id().equals(id)
                                ? Optional.of(studentGroup) : Optional.empty();
                    }
                }));
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void teacherSeesCreateActionsAndDialog() throws Exception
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
        assertTrue(view.getChrome().writable());
        assertTrue(view.isCanWrite());
        assertFalse(view.isCreateDialogOpen());
        assertEquals(Boolean.TRUE, attributes.get("canWrite"));
    }

    @Test
    void studentSeesTheListWithoutTheCreateButtonOrDialog() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(student(), Map.of(), attributes, new HashMap<>(), forward),
                response.proxy());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/assessments/index.jsp", forward.get());
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertFalse(view.getChrome().writable());
        assertFalse(view.isCanWrite());
        assertFalse(view.isCreateDialogOpen());
        assertEquals(Boolean.FALSE, attributes.get("canWrite"));
    }

    @Test
    void teacherCanCreateAnAssessment() throws Exception
    {
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(teacher(), validForm(), new HashMap<>(), new HashMap<>(),
                forward), response.proxy());

        assertEquals(200, response.status);
        assertEquals(1, assessmentService.createCalls);
    }

    @Test
    void studentCannotCreateAnAssessment() throws Exception
    {
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(student(), validForm(), new HashMap<>(), new HashMap<>(),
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
        assertTrue(view.isCreateDialogOpen());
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
        assertEquals("Algorithms", view.getAssessments().get(0).getCourse());
        assertEquals("Exam", view.getAssessments().get(0).getType());
        assertEquals("20.00", view.getAssessments().get(0).getMaximumScore());
        assertEquals("90 min", view.getAssessments().get(0).getDuration());
        assertEquals("Active", view.getAssessments().get(0).getStatus().getLabel());
    }

    @Test
    void listFiltersByTypeAndCourseFromTheUrl() throws Exception
    {
        seedAssessment("Final exam", AssessmentType.EXAM);
        seedAssessment("Quiz", AssessmentType.TEST);

        AssessmentsView byType = getView(Map.of("type", "TEST"));
        assertEquals(1, byType.getAssessments().size());
        assertEquals("Quiz", byType.getAssessments().get(0).getTitle());
        assertTrue(byType.isFiltersActive());

        AssessmentsView byCourse = getView(Map.of("course", course.id().toString()));
        assertEquals(2, byCourse.getAssessments().size());
        assertTrue(byCourse.isFiltersActive());

        AssessmentsView both = getView(Map.of("type", "EXAM",
                "course", course.id().toString()));
        assertEquals(1, both.getAssessments().size());
        assertEquals("Final exam", both.getAssessments().get(0).getTitle());
    }

    @Test
    void unknownFilterValuesMatchNothing() throws Exception
    {
        seedAssessment("Final exam", AssessmentType.EXAM);

        assertEquals(0, getView(Map.of("type", "BANANA")).getAssessments().size());
        assertEquals(0, getView(Map.of("course", "not-a-uuid")).getAssessments().size());
        assertEquals(0, getView(Map.of("course", UUID.randomUUID().toString()))
                .getAssessments().size());
    }

    @Test
    void teacherCanUpdateDeactivateOrReactivate() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        for (String action : List.of("updateAssessment", "deactivateAssessment",
                "reactivateAssessment"))
        {
            Map<String, String> form = validForm();
            form.put("action", action);
            form.put("assessmentId", id.toString());
            FakeResponse response = new FakeResponse();

            servlet.doPost(request(teacher(), form, new HashMap<>(), new HashMap<>(),
                    new AtomicReference<>()), response.proxy());

            assertEquals(200, response.status, action);
        }
        assertEquals(1, assessmentService.updateCalls);
        assertEquals(1, assessmentService.deactivateCalls);
        assertEquals(1, assessmentService.reactivateCalls);
    }

    @Test
    void studentCannotUpdateDeactivateOrReactivate() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        for (String action : List.of("updateAssessment", "deactivateAssessment",
                "reactivateAssessment"))
        {
            Map<String, String> form = validForm();
            form.put("action", action);
            form.put("assessmentId", id.toString());
            FakeResponse response = new FakeResponse();

            servlet.doPost(request(student(), form, new HashMap<>(), new HashMap<>(),
                    new AtomicReference<>()), response.proxy());

            assertEquals(403, response.status, action);
        }
        assertEquals(0, assessmentService.updateCalls);
        assertEquals(0, assessmentService.deactivateCalls);
        assertEquals(0, assessmentService.reactivateCalls);
    }

    @Test
    void validEditUpdatesAndKeepsTheFilters() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        Map<String, String> form = validForm();
        form.put("action", "updateAssessment");
        form.put("assessmentId", id.toString());
        form.put("title", "Final exam, corrected");
        form.put("maximumScore", "25.00");
        form.put("returnType", "EXAM");
        form.put("returnCourse", course.id().toString());
        Map<String, Object> session = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, new HashMap<>(), session,
                new AtomicReference<>()), response.proxy());

        assertEquals(1, assessmentService.updateCalls);
        assertEquals("/dess/app/assessments?type=EXAM&course=" + course.id(),
                response.redirect);
        assertEquals("success", session.get("flashKind"));
        AssessmentsView view = getView(Map.of());
        assertEquals("Final exam, corrected", view.getAssessments().get(0).getTitle());
        assertEquals("25.00", view.getAssessments().get(0).getMaximumScore());
        assertEquals(id.toString(), view.getAssessments().get(0).getId());
    }

    @Test
    void invalidEditReturns400AndReopensTheEditDialog() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        Map<String, String> form = validForm();
        form.put("action", "updateAssessment");
        form.put("assessmentId", id.toString());
        form.put("maximumScore", "not-a-number");
        form.put("returnType", "EXAM");
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, attributes, new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        assertEquals(400, response.status);
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertTrue(view.isEditDialogOpen());
        assertFalse(view.isCreateDialogOpen());
        assertEquals(id.toString(), view.getEditForm().get("assessmentId"));
        assertEquals("not-a-number", view.getEditForm().get("maximumScore"));
        assertTrue(view.getEditErrors().containsKey("editMaximumScore"));
        assertEquals("EXAM", view.getFilterType());
        assertEquals(0, assessmentService.updateCalls);
    }

    @Test
    void editBelowExistingResultShowsTheMaximumScoreError() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        assessmentService.updateFailure = new InvalidAssessmentException(
                "The maximum score cannot be lower than the highest existing "
                        + "result (18.50).");
        Map<String, String> form = validForm();
        form.put("action", "updateAssessment");
        form.put("assessmentId", id.toString());
        form.put("maximumScore", "18.00");
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, attributes, new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        assertEquals(400, response.status);
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertTrue(view.isEditDialogOpen());
        assertEquals(Messages.get("assessments.maximumScoreBelowResult"),
                view.getEditErrors().get("editMaximumScore"));
    }

    @Test
    void deactivateAndReactivateRedirectKeepingTheFilters() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);

        Map<String, String> deactivate = new HashMap<>();
        deactivate.put("action", "deactivateAssessment");
        deactivate.put("assessmentId", id.toString());
        deactivate.put("returnType", "EXAM");
        FakeResponse deactivated = new FakeResponse();
        servlet.doPost(request(admin(), deactivate, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), deactivated.proxy());

        assertEquals(1, assessmentService.deactivateCalls);
        assertEquals("/dess/app/assessments?type=EXAM", deactivated.redirect);
        assertEquals("Inactive",
                getView(Map.of()).getAssessments().get(0).getStatus().getLabel());
        assertFalse(getView(Map.of()).getAssessments().get(0).isActive());

        Map<String, String> reactivate = new HashMap<>();
        reactivate.put("action", "reactivateAssessment");
        reactivate.put("assessmentId", id.toString());
        FakeResponse reactivated = new FakeResponse();
        servlet.doPost(request(admin(), reactivate, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), reactivated.proxy());

        assertEquals(1, assessmentService.reactivateCalls);
        assertEquals("/dess/app/assessments", reactivated.redirect);
        assertTrue(getView(Map.of()).getAssessments().get(0).isActive());
    }

    @Test
    void retakeIsCreatedAndListedUnderItsOriginal() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        assessmentService.originalsWithSession.add(id);
        Map<String, Object> session = new HashMap<>();

        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), retakeForm(id, "Retake - Final exam", "20", "90"),
                new HashMap<>(), session, new AtomicReference<>()), response.proxy());

        assertEquals("/dess/app/assessments", response.redirect);
        assertEquals("success", session.get("flashKind"));
        assertEquals(Messages.get("assessments.retakeCreated", "Retake - Final exam"),
                session.get("flashMessage"));
        var rows = getView(Map.of()).getAssessments();
        var retake = rows.stream().filter(row -> row.isRetake()).findFirst().orElseThrow();
        assertEquals("Final exam", retake.getRetakeOfTitle());
        assertEquals(1, rows.stream().filter(row -> row.isRetake()).count());
    }

    @Test
    void retakeWithoutNormalSessionIsExplained() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        Map<String, Object> session = new HashMap<>();

        servlet.doPost(request(admin(), retakeForm(id, "Retake - Final exam", "20", "90"),
                new HashMap<>(), session, new AtomicReference<>()), new FakeResponse().proxy());

        assertEquals("error", session.get("flashKind"));
        assertEquals(Messages.get("assessments.retakeNeedsSession", "Final exam"),
                session.get("flashMessage"));
        assertEquals(1, getView(Map.of()).getAssessments().size());
    }

    @Test
    void retakeWithInvalidFieldsIsRefusedBeforeTheService() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        assessmentService.originalsWithSession.add(id);
        Map<String, Object> session = new HashMap<>();

        servlet.doPost(request(admin(), retakeForm(id, " ", "0", "-5"),
                new HashMap<>(), session, new AtomicReference<>()), new FakeResponse().proxy());

        assertEquals(Messages.get("assessments.retakeFieldsMissing"), session.get("flashMessage"));
        assertEquals(1, getView(Map.of()).getAssessments().size());
    }

    @Test
    void studentCannotCreateARetake() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        assessmentService.originalsWithSession.add(id);
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(retakeStudent(), retakeForm(id, "Retake", "20", "90"),
                new HashMap<>(), new HashMap<>(), new AtomicReference<>()), response.proxy());

        assertEquals(403, response.status);
        assertEquals(1, getView(Map.of()).getAssessments().size());
    }

    private static SessionUser retakeStudent()
    {
        return SessionUser.from(new UserAccount("u-retake-student", "student", "Student",
                "hash", true, Set.of(RoleCatalog.student())));
    }

    private static Map<String, String> retakeForm(UUID originalId, String title, String score,
                                                  String minutes)
    {
        Map<String, String> form = new HashMap<>();
        form.put("action", "createRetake");
        form.put("assessmentId", originalId.toString());
        form.put("title", title);
        form.put("maximumScore", score);
        form.put("durationMinutes", minutes);
        return form;
    }

    @Test
    void unknownAssessmentIdReturns404() throws Exception
    {
        Map<String, String> form = validForm();
        form.put("action", "deactivateAssessment");
        form.put("assessmentId", UUID.randomUUID().toString());
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), form, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        assertEquals(404, response.status);
    }

    @Test
    void noManageExamSessionsHeaderAction() throws Exception
    {
        AssessmentsView view = getView(Map.of());

        assertEquals("", view.getChrome().headerActionLabel());
        assertEquals("", view.getChrome().headerActionHref());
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

    @Test
    void createWithClassGroupShowsItInTheListAndFiltersByIt() throws Exception
    {
        Map<String, String> form = validForm();
        form.put("studentGroupId", studentGroup.id().toString());
        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), form, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), response.proxy());
        assertEquals("/dess/app/assessments", response.redirect);

        AssessmentsView view = getView(Map.of());
        assertEquals("Licence 3 A",
                view.getAssessments().get(0).getStudentGroup());
        assertEquals(studentGroup.id().toString(),
                view.getAssessments().get(0).getStudentGroupId());
        assertEquals(1, view.getGroupOptions().size());
        assertEquals(1, getView(Map.of("group", studentGroup.id().toString()))
                .getAssessments().size());
        assertEquals(0, getView(Map.of("group", UUID.randomUUID().toString()))
                .getAssessments().size());
    }

    @Test
    void groupChoicesShowTheirPeriodSoSameNamedGroupsStayApart() throws Exception
    {
        setField(servlet, "periodService", java.lang.reflect.Proxy.newProxyInstance(
                PeriodService.class.getClassLoader(), new Class<?>[]{PeriodService.class},
                (proxy, method, args) -> "listAll".equals(method.getName())
                        ? List.of(new AcademicPeriod(1L, "2026-2027", 1, PeriodType.SEMESTER))
                        : null));

        AssessmentsView view = getView(Map.of());

        String period = "2026-2027 " + PeriodRow.termLabel(PeriodType.SEMESTER, 1, null);
        assertEquals("Licence 3 A \u00b7 " + period, view.getGroupOptions().get(0).getLabel());
        assertEquals("Licence 3 A \u00b7 " + period, view.getGroupFilterOptions().get(0).getLabel());
    }

    @Test
    void createWithoutClassGroupStillWorks() throws Exception
    {
        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), validForm(), new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), response.proxy());
        assertEquals("/dess/app/assessments", response.redirect);
        assertEquals("No group",
                getView(Map.of()).getAssessments().get(0).getStudentGroup());
    }

    @Test
    void unknownClassGroupReturns400WithTheFieldError() throws Exception
    {
        Map<String, String> form = validForm();
        form.put("studentGroupId", UUID.randomUUID().toString());
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), form, attributes, new HashMap<>(),
                new AtomicReference<>()), response.proxy());
        assertEquals(400, response.status);
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        assertTrue(view.isCreateDialogOpen());
        assertEquals(form.get("studentGroupId"), view.getForm().get("studentGroupId"));
        assertTrue(view.getErrors().containsKey("studentGroupId"));

        Map<String, String> malformed = validForm();
        malformed.put("studentGroupId", "not-a-uuid");
        Map<String, Object> malformedAttributes = new HashMap<>();
        FakeResponse malformedResponse = new FakeResponse();
        servlet.doPost(request(admin(), malformed, malformedAttributes,
                new HashMap<>(), new AtomicReference<>()),
                malformedResponse.proxy());
        assertEquals(400, malformedResponse.status);
        AssessmentsView malformedView =
                (AssessmentsView) malformedAttributes.get("page");
        assertTrue(malformedView.getErrors().containsKey("studentGroupId"));
    }

    @Test
    void editCanSetAndClearTheClassGroup() throws Exception
    {
        UUID id = seedAssessment("Final exam", AssessmentType.EXAM);
        Map<String, String> form = validForm();
        form.put("action", "updateAssessment");
        form.put("assessmentId", id.toString());
        form.put("studentGroupId", studentGroup.id().toString());
        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), form, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), response.proxy());
        assertEquals("/dess/app/assessments", response.redirect);
        assertEquals("Licence 3 A",
                getView(Map.of()).getAssessments().get(0).getStudentGroup());

        form.put("studentGroupId", "");
        FakeResponse cleared = new FakeResponse();
        servlet.doPost(request(admin(), form, new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), cleared.proxy());
        assertEquals("No group",
                getView(Map.of()).getAssessments().get(0).getStudentGroup());
    }

    private UUID seedAssessment(String title, AssessmentType type)
    {
        return assessmentService.create(new CreateAssessmentCommand(course.id(), title,
                type, new BigDecimal("20.00"), 90)).id();
    }

    private AssessmentsView getView(Map<String, String> params) throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(admin(), params, attributes, new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        assertEquals(200, response.status);
        AssessmentsView view = (AssessmentsView) attributes.get("page");
        assertNotNull(view);
        return view;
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

    private static SessionUser student()
    {
        return SessionUser.from(new UserAccount("u-student", "student", "Student", "hash",
                true, Set.of(RoleCatalog.student())));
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
        private int updateCalls;
        private int deactivateCalls;
        private int reactivateCalls;
        private RuntimeException updateFailure;
        private UUID knownGroupId;
        private final java.util.Set<UUID> originalsWithSession = new java.util.HashSet<>();

        @Override
        public Assessment create(CreateAssessmentCommand command)
        {
            createCalls++;
            if (command.studentGroupId() != null
                    && !command.studentGroupId().equals(knownGroupId))
            {
                throw new InvalidAssessmentException(
                        "student group not found: " + command.studentGroupId());
            }
            Assessment assessment = Assessment.create(command.courseId(),
                    command.studentGroupId(), command.title(), command.type(),
                    command.maximumScore(), command.durationMinutes());
            assessments.put(assessment.id(), assessment);
            return assessment;
        }

        @Override
        public Assessment createRetake(com.dess.assessment.application.CreateRetakeCommand command)
        {
            Assessment original = get(command.originalId());
            if (!originalsWithSession.contains(original.id()))
            {
                throw new com.dess.assessment.exception.RetakeWithoutNormalSessionException(
                        "no normal session");
            }
            Assessment retake = Assessment.createRetake(original, command.title(),
                    command.type(), command.maximumScore(), command.durationMinutes());
            assessments.put(retake.id(), retake);
            return retake;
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
        public Assessment update(UpdateAssessmentCommand command)
        {
            updateCalls++;
            if (command.studentGroupId() != null
                    && !command.studentGroupId().equals(knownGroupId))
            {
                throw new InvalidAssessmentException(
                        "student group not found: " + command.studentGroupId());
            }
            if (updateFailure != null)
            {
                throw updateFailure;
            }
            Assessment existing = assessments.get(command.id());
            if (existing == null)
            {
                throw new AssessmentNotFoundException(
                        "assessment not found: " + command.id());
            }
            Assessment updated = existing.updated(command.courseId(),
                    command.studentGroupId(), command.title(), command.type(),
                    command.maximumScore(), command.durationMinutes());
            assessments.put(updated.id(), updated);
            return updated;
        }

        @Override
        public Assessment deactivate(UUID id)
        {
            deactivateCalls++;
            Assessment existing = assessments.get(id);
            if (existing == null)
            {
                throw new AssessmentNotFoundException("assessment not found: " + id);
            }
            Assessment deactivated = existing.deactivated();
            assessments.put(id, deactivated);
            return deactivated;
        }

        @Override
        public Assessment reactivate(UUID id)
        {
            reactivateCalls++;
            Assessment existing = assessments.get(id);
            if (existing == null)
            {
                throw new AssessmentNotFoundException("assessment not found: " + id);
            }
            Assessment reactivated = existing.reactivated();
            assessments.put(id, reactivated);
            return reactivated;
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
