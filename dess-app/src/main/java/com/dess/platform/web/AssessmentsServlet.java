package com.dess.platform.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.UpdateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.shared.i18n.Messages;
import com.dess.platform.web.view.AssessmentRow;
import com.dess.platform.web.view.AssessmentsView;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Assessment definitions: list, detail links and essential corrections.
 *
 * <p>An exam is created here by an administrator, or by the assigned
 * professor in My courses. A retake is never a new exam: it is a retake
 * session of the same exam, so the old retake creation action stays
 * refused on the server.</p>
 *
 * <p>Reading needs {@code assessment:read}. Essential corrections keep
 * needing {@code assessment:write}: edit, deactivate and reactivate. An
 * assessment is never deleted: deactivation keeps existing results and
 * stops new ones.</p>
 */
@WebServlet({"/app/assessments", "/app/assessments/create"})
public class AssessmentsServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/assessments";
    private static final BigDecimal MAXIMUM_SCORE = new BigDecimal("9999.99");

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private CourseService courseService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private PeriodService periodService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        if (request.getServletPath() != null
                && request.getServletPath().endsWith("/create"))
        {
            if (!Web.requirePermission(request, response, authorizationService,
                    RoleCatalog.ASSESSMENT_WRITE))
            {
                return;
            }
            showCreateForm(request, response, Web.form(), Map.of());
            return;
        }
        showPage(request, response, Web.form(), Map.of(),
                Web.param(request, "type"), Web.param(request, "course"),
                Web.param(request, "group"));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        String action = Web.param(request, "action");
        if ("createRetake".equals(action))
        {
            // One exam only: a retake is a session, never a duplicate exam.
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("assessments.creationForbidden"));
            return;
        }

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        switch (action)
        {
            case "createAssessment" -> createAssessment(request, response);
            case "updateAssessment" -> updateAssessment(request, response);
            case "deactivateAssessment" -> changeActive(request, response, false);
            case "reactivateAssessment" -> changeActive(request, response, true);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    private void updateAssessment(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "assessmentId", "courseId",
                "studentGroupId", "title", "type", "maximumScore", "durationMinutes");
        Map<String, String> errors = Web.errors();

        UUID assessmentId = parseAssessmentId(form.get("assessmentId"));
        if (assessmentId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("assessments.unknown"));
            return;
        }

        ParsedDefinition parsed = parseDefinition(form, errors, "edit");

        if (!errors.isEmpty())
        {
            renderEditError(request, response, form, errors);
            return;
        }

        try
        {
            Assessment assessment = assessmentService.update(new UpdateAssessmentCommand(
                    assessmentId, parsed.courseId(), parsed.studentGroupId(),
                    form.get("title"), parsed.type(), parsed.maximumScore(),
                    parsed.durationMinutes()));
            Web.flash(request, "success",
                    Messages.get("assessments.updatedMessage", assessment.title()));
            redirectToList(request, response);
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("assessments.notFound"));
        }
        catch (InvalidAssessmentException exception)
        {
            // The service message is an internal reason code, never shown.
            if (hasReason(exception, "assessment hierarchy link required"))
            {
                errors.put("editCourseId",
                        Messages.get("assessments.hierarchyMissing"));
            }
            else if (hasReason(exception, "course not found"))
            {
                errors.put("editCourseId", Messages.get("assessments.courseMissing"));
            }
            else if (hasReason(exception, "student group not found"))
            {
                errors.put("editStudentGroupId", Messages.get("assessments.groupMissing"));
            }
            else if (hasReason(exception, "The maximum score cannot be lower"))
            {
                errors.put("editMaximumScore",
                        Messages.get("assessments.maximumScoreBelowResult"));
            }
            else
            {
                errors.putIfAbsent("form", ErrorMessages.of(exception));
            }
            renderEditError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderEditError(request, response, form, errors);
        }
    }

    private void changeActive(HttpServletRequest request, HttpServletResponse response,
                              boolean reactivate)
            throws ServletException, IOException
    {
        UUID assessmentId = parseAssessmentId(Web.param(request, "assessmentId"));
        if (assessmentId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("assessments.unknown"));
            return;
        }

        try
        {
            Assessment assessment = reactivate
                    ? assessmentService.reactivate(assessmentId)
                    : assessmentService.deactivate(assessmentId);
            Web.flash(request, "success", Messages.get(reactivate
                    ? "assessments.reactivatedMessage"
                    : "assessments.deactivatedMessage", assessment.title()));
            redirectToList(request, response);
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("assessments.notFound"));
        }
    }

    private record ParsedDefinition(UUID courseId, UUID studentGroupId,
                                    AssessmentType type, BigDecimal maximumScore,
                                    Integer durationMinutes)
    {
    }

    /**
     * Validates the correction fields. Each error key is the DOM id of its
     * field in the edit dialog.
     */
    private static ParsedDefinition parseDefinition(Map<String, String> form,
                                                    Map<String, String> errors,
                                                    String prefix)
    {
        UUID courseId = parseCourseId(form.get("courseId"), errors,
                prefix + "CourseId");
        UUID studentGroupId = parseStudentGroupId(form.get("studentGroupId"),
                errors, prefix + "StudentGroupId");
        String title = form.get("title");
        if (title.isBlank())
        {
            errors.put(prefix + "Title", Messages.get("assessments.enterTitle"));
        }
        else if (title.length() > 200)
        {
            errors.put(prefix + "Title",
                    Messages.get("assessments.titleTooLong", 200));
        }
        AssessmentType type = parseType(form.get("type"), errors,
                prefix + "Type");
        BigDecimal maximumScore = parseMaximumScore(form.get("maximumScore"),
                errors, prefix + "MaximumScore");
        Integer durationMinutes = parseDuration(form.get("durationMinutes"),
                errors, prefix + "DurationMinutes");
        return new ParsedDefinition(courseId, studentGroupId, type, maximumScore,
                durationMinutes);
    }

    /** Admin exam creation: one exam per ECUE evaluation, no session here. */
    private void createAssessment(HttpServletRequest request,
                                  HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "courseId",
                "studentGroupId", "title", "type", "maximumScore",
                "durationMinutes");
        Map<String, String> errors = Web.errors();
        ParsedDefinition parsed = parseDefinition(form, errors, "");
        // Field ids of the create form have no prefix, except the title.
        if (errors.containsKey("Title"))
        {
            errors.put("title", errors.remove("Title"));
        }
        if (errors.containsKey("Type"))
        {
            errors.put("type", errors.remove("Type"));
        }
        if (errors.containsKey("MaximumScore"))
        {
            errors.put("maximumScore", errors.remove("MaximumScore"));
        }
        if (errors.containsKey("DurationMinutes"))
        {
            errors.put("durationMinutes", errors.remove("DurationMinutes"));
        }
        if (errors.containsKey("CourseId"))
        {
            errors.put("courseId", errors.remove("CourseId"));
        }
        if (errors.containsKey("StudentGroupId"))
        {
            errors.put("studentGroupId", errors.remove("StudentGroupId"));
        }

        if (!errors.isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showCreateForm(request, response, form, errors);
            return;
        }

        try
        {
            Assessment assessment = assessmentService.create(
                    new CreateAssessmentCommand(parsed.courseId(),
                            parsed.studentGroupId(), form.get("title"),
                            parsed.type(), parsed.maximumScore(),
                            parsed.durationMinutes()));
            Web.flash(request, "success",
                    Messages.get("assessments.createdMessage", assessment.title()));
            Web.redirect(request, response,
                    "/app/exam-sessions/exam?assessmentId=" + assessment.id());
        }
        catch (InvalidAssessmentException | IllegalArgumentException exception)
        {
            if (hasReason(exception, "assessment hierarchy link required"))
            {
                errors.put("courseId", Messages.get("assessments.hierarchyMissing"));
            }
            else if (hasReason(exception, "course not found"))
            {
                errors.put("courseId", Messages.get("assessments.courseMissing"));
            }
            else if (hasReason(exception, "student group not found"))
            {
                errors.put("studentGroupId", Messages.get("assessments.groupMissing"));
            }
            else
            {
                errors.putIfAbsent("form", ErrorMessages.of(exception));
            }
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showCreateForm(request, response, form, errors);
        }
    }

    private void showCreateForm(HttpServletRequest request,
                                HttpServletResponse response,
                                Map<String, String> form,
                                Map<String, String> errors)
            throws ServletException, IOException
    {
        Map<UUID, String> courseLabels = new LinkedHashMap<>();
        for (Course course : courseService.list())
        {
            String label = courseLabel(course);
            if (hierarchyService != null)
            {
                List<AssessmentHierarchyService.Path> paths =
                        hierarchyService.pathsForCourse(course.id(), null);
                if (!paths.isEmpty())
                {
                    label = label + " - " + paths.get(0).label();
                }
            }
            courseLabels.put(course.id(), label);
        }
        Map<UUID, String> groupLabels = new LinkedHashMap<>();
        if (studentGroupService != null)
        {
            Map<Long, String> periodLabels = periodService == null
                    ? Map.of() : CatalogLabels.periodLabels(periodService.listAll());
            for (StudentGroup group : studentGroupService.listAll())
            {
                groupLabels.put(group.id(),
                        CatalogLabels.group(group, periodLabels));
            }
        }
        List<Option> typeOptions = new ArrayList<>();
        for (AssessmentType type : AssessmentType.values())
        {
            typeOptions.add(Option.of(type.name(),
                    AssessmentPresentation.typeLabel(type),
                    type.name().equals(form.get("type"))));
        }
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.setAttribute("typeOptions", typeOptions);
        request.setAttribute("courseLabel", labelFor(courseLabels, form.get("courseId")));
        request.setAttribute("groupLabel",
                labelFor(groupLabels, form.get("studentGroupId")));
        request.getRequestDispatcher("/WEB-INF/views/assessments/create.jsp")
                .forward(request, response);
    }

    /**
     * Checks an internal service reason. The text never reaches the page; the
     * servlet uses it only to attach the error to the right form field.
     */
    private static boolean hasReason(Throwable failure, String reason)
    {
        return failure.getMessage() != null && failure.getMessage().startsWith(reason);
    }

    private static UUID parseAssessmentId(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    private void redirectToList(HttpServletRequest request,
                                HttpServletResponse response) throws IOException
    {
        if ("exam".equals(Web.param(request, "returnTo")))
        {
            Web.redirect(request, response,
                    "/app/exam-sessions/exam?assessmentId="
                            + Web.urlEncode(Web.param(request, "assessmentId")));
            return;
        }
        String filterType = Web.param(request, "returnType");
        String filterCourse = Web.param(request, "returnCourse");
        String filterGroup = Web.param(request, "returnGroup");
        StringBuilder path = new StringBuilder(LIST_PATH);
        String separator = "?";
        if (!filterType.isBlank())
        {
            path.append(separator).append("type=")
                    .append(URLEncoder.encode(filterType, StandardCharsets.UTF_8));
            separator = "&";
        }
        if (!filterCourse.isBlank())
        {
            path.append(separator).append("course=")
                    .append(URLEncoder.encode(filterCourse, StandardCharsets.UTF_8));
            separator = "&";
        }
        if (!filterGroup.isBlank())
        {
            path.append(separator).append("group=")
                    .append(URLEncoder.encode(filterGroup, StandardCharsets.UTF_8));
        }
        Web.redirect(request, response, path.toString());
    }

    private static UUID parseCourseId(String value, Map<String, String> errors,
                                      String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("assessments.chooseCourseError"));
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(field, Messages.get("assessments.chooseCourseFromList"));
            return null;
        }
    }

    /** Empty means no class group; the link is optional. */
    private static UUID parseStudentGroupId(String value, Map<String, String> errors,
                                            String field)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(field, Messages.get("assessments.chooseGroupFromList"));
            return null;
        }
    }

    private static AssessmentType parseType(String value, Map<String, String> errors,
                                            String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("assessments.chooseTypeError"));
            return null;
        }

        try
        {
            return AssessmentType.valueOf(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(field, Messages.get("assessments.chooseTypeError"));
            return null;
        }
    }

    private static BigDecimal parseMaximumScore(String value,
                                                Map<String, String> errors,
                                                String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("assessments.enterMaximumScore"));
            return null;
        }

        BigDecimal score;
        try
        {
            score = new BigDecimal(value);
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("assessments.maximumScoreNumber"));
            return null;
        }

        if (score.compareTo(BigDecimal.ZERO) <= 0)
        {
            errors.put(field, Messages.get("assessments.maximumScorePositive"));
            return null;
        }
        if (score.scale() > 2)
        {
            errors.put(field, Messages.get("assessments.maximumScoreDecimals"));
            return null;
        }
        if (score.compareTo(MAXIMUM_SCORE) > 0)
        {
            errors.put(field, Messages.get("assessments.maximumScoreTooHigh", MAXIMUM_SCORE.toPlainString()));
            return null;
        }

        return score;
    }

    private static Integer parseDuration(String value, Map<String, String> errors,
                                         String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("assessments.enterDuration"));
            return null;
        }

        try
        {
            int minutes = Integer.parseInt(value);
            if (minutes <= 0)
            {
                errors.put(field, Messages.get("assessments.durationPositive"));
                return null;
            }
            return minutes;
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("assessments.durationNumber"));
            return null;
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> editForm,
                          Map<String, String> editErrors,
                          String filterType, String filterCourse, String filterGroup)
            throws ServletException, IOException
    {
        List<Course> courses = courseService.list();
        Map<UUID, String> courseLabels = new LinkedHashMap<>();
        Map<UUID, List<AssessmentHierarchyService.Path>> pathsByCourse =
                new LinkedHashMap<>();

        for (Course course : courses)
        {
            List<AssessmentHierarchyService.Path> paths = hierarchyService == null
                    ? List.of() : hierarchyService.pathsForCourse(course.id(), null);
            pathsByCourse.put(course.id(), paths);
            String label = courseLabel(course);
            if (!paths.isEmpty())
            {
                label = label + " - " + paths.get(0).label();
            }
            courseLabels.put(course.id(), label);
        }

        boolean hasCourses = hierarchyService == null ? !courses.isEmpty()
                : pathsByCourse.values().stream().anyMatch(paths -> !paths.isEmpty());
        String filterCourseLabel = labelFor(courseLabels, filterCourse);
        String selectedEditCourseLabel = labelFor(courseLabels, editForm.get("courseId"));

        List<StudentGroup> groups = studentGroupService == null
                ? List.of() : studentGroupService.listAll();
        Map<Long, String> periodLabels = periodService == null
                ? Map.of() : CatalogLabels.periodLabels(periodService.listAll());
        Map<UUID, String> groupLabels = new LinkedHashMap<>();
        List<Option> editGroupOptions = new ArrayList<>();
        List<Option> groupFilterOptions = new ArrayList<>();
        for (StudentGroup group : groups)
        {
            String label = CatalogLabels.group(group, periodLabels);
            List<AssessmentHierarchyService.Path> groupPaths = pathsByCourse.values()
                    .stream().flatMap(List::stream)
                    .filter(path -> group.id().equals(path.groupId()))
                    .toList();
            if (!groupPaths.isEmpty())
            {
                label = label + " - " + groupPaths.get(0).label();
            }
            groupLabels.put(group.id(), label);
            if (hierarchyService == null || !groupPaths.isEmpty())
            {
                editGroupOptions.add(Option.of(group.id().toString(), label,
                        group.id().toString().equals(editForm.get("studentGroupId"))));
            }
            groupFilterOptions.add(Option.of(group.id().toString(), label,
                    group.id().toString().equals(filterGroup)));
        }

        AssessmentType typeFilter = parseFilterType(filterType);
        UUID courseFilter = parseFilterCourse(filterCourse);
        UUID groupFilter = parseFilterCourse(filterGroup);
        String filterLevel = Web.param(request, "level");
        String filterSemester = Web.param(request, "semester");
        String filterTeachingUnit = Web.param(request, "teachingUnit");
        String filterUnit = Web.param(request, "unit");
        boolean filtersActive = !filterType.isBlank() || !filterCourse.isBlank()
                || !filterGroup.isBlank() || !filterLevel.isBlank()
                || !filterSemester.isBlank() || !filterTeachingUnit.isBlank()
                || !filterUnit.isBlank();
        boolean unknownFilter = (filtersActive && !filterType.isBlank() && typeFilter == null)
                || (filtersActive && !filterCourse.isBlank() && courseFilter == null)
                || (filtersActive && !filterGroup.isBlank()
                        && (groupFilter == null || !groupLabels.containsKey(groupFilter)));

        List<Assessment> all = assessmentService.list();
        Map<UUID, String> titles = all.stream()
                .collect(Collectors.toMap(Assessment::id, Assessment::title,
                        (first, second) -> first));
        Map<UUID, Course> courseById = courses.stream()
                .collect(Collectors.toMap(Course::id, course -> course));
        var teachingUnits = courseService.teachingUnitsById();
        List<AssessmentRow> filtered = all.stream()
                .filter(assessment -> !assessment.isRetake())
                .filter(assessment -> !unknownFilter)
                .filter(assessment -> typeFilter == null || assessment.type() == typeFilter)
                .filter(assessment -> courseFilter == null
                        || assessment.courseId().equals(courseFilter))
                .filter(assessment -> groupFilter == null
                        || groupFilter.equals(assessment.studentGroupId()))
                .filter(assessment -> ExamListFilters.matches(assessment,
                        courseById.get(assessment.courseId()), teachingUnits,
                        hierarchyService == null ? List.of()
                                : hierarchyService.pathsForAssessment(assessment),
                        filterLevel, filterSemester, filterTeachingUnit,
                        filterUnit))
                .map(assessment -> new AssessmentRow(
                        assessment.id().toString(),
                        assessment.title(),
                        assessment.courseId().toString(),
                        courseById.containsKey(assessment.courseId())
                                ? CatalogLabels.course(
                                        courseById.get(assessment.courseId()))
                                : Messages.get("assessments.unknownCourse"),
                        assessment.studentGroupId() == null
                                ? "" : assessment.studentGroupId().toString(),
                        assessment.studentGroupId() == null
                                ? Messages.get("assessments.noGroup")
                                : groupLabels.getOrDefault(
                                        assessment.studentGroupId(), Messages.get("assessments.unknownGroup")),
                        assessment.type().name(),
                        AssessmentPresentation.typeLabel(assessment.type()),
                        assessment.maximumScore().toPlainString(),
                        Integer.toString(assessment.durationMinutes()),
                        Messages.get("assessments.durationValue", assessment.durationMinutes()),
                        assessment.active(),
                        Web.moment(assessment.createdAt()),
                        eligibilityHref(assessment.id(), filterType, filterCourse, filterGroup),
                        assessment.isRetake()
                                ? titles.getOrDefault(assessment.retakeOf(),
                                        Messages.get("assessments.unknown"))
                                : "",
                        courseById.containsKey(assessment.courseId())
                                ? courseById.get(assessment.courseId()).code()
                                : "",
                        hierarchyLabel(assessment),
                        courseById.containsKey(assessment.courseId())
                                && courseById.get(assessment.courseId())
                                        .teachingUnitId() != null
                                && teachingUnits.containsKey(courseById
                                        .get(assessment.courseId()).teachingUnitId())
                                ? teachingUnits.get(courseById
                                        .get(assessment.courseId())
                                        .teachingUnitId()).shortLabel()
                                : ""))
                .sorted(java.util.Comparator
                        .comparing(AssessmentRow::getHierarchyLabel)
                        .thenComparing(AssessmentRow::getTeachingUnit)
                        .thenComparing(AssessmentRow::getTitle,
                                String.CASE_INSENSITIVE_ORDER))
                .toList();
        int pageSize = 12;
        int pageCount = Math.max(1,
                (filtered.size() + pageSize - 1) / pageSize);
        int pageNumber = 1;
        try
        {
            pageNumber = Math.min(pageCount, Math.max(1,
                    Integer.parseInt(Web.param(request, "page"))));
        }
        catch (NumberFormatException ignored)
        {
            pageNumber = 1;
        }
        int from = (pageNumber - 1) * pageSize;
        int to = Math.min(filtered.size(), from + pageSize);
        List<AssessmentRow> assessments = filtered.subList(from, to);

        AssessmentsView view = new AssessmentsView(assessments, hasCourses,
                filterCourseLabel, selectedEditCourseLabel,
                List.of(), List.of(), filterType,
                filterCourse, filterGroup,
                editForm, editErrors,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                filtersActive)
                .withPagination(pageNumber, pageCount, filtered.size())
                .withFilterGroupLabel(groupFilter == null ? ""
                        : groupLabels.getOrDefault(groupFilter, ""))
                .withExtraFilters(filterLevel, filterSemester,
                        filterTeachingUnit,
                        teachingUnits.values().stream()
                                .filter(unit -> unit.id().toString()
                                        .equals(filterTeachingUnit))
                                .map(unit -> unit.label()).findFirst().orElse(""),
                        filterUnit, filterUnit,
                        ExamListFilters.periodLabel(periodService == null
                                ? List.of() : periodService.listAll()));

        Views.render(request, response, view);
    }

    private static String eligibilityHref(UUID assessmentId, String filterType,
                                          String filterCourse, String filterGroup)
    {
        StringBuilder path = new StringBuilder("/app/eligibility?assessment=")
                .append(assessmentId);
        if (!filterType.isBlank())
        {
            path.append("&returnType=")
                    .append(URLEncoder.encode(filterType, StandardCharsets.UTF_8));
        }
        if (!filterCourse.isBlank())
        {
            path.append("&returnCourse=")
                    .append(URLEncoder.encode(filterCourse, StandardCharsets.UTF_8));
        }
        if (!filterGroup.isBlank())
        {
            path.append("&returnGroup=")
                    .append(URLEncoder.encode(filterGroup, StandardCharsets.UTF_8));
        }
        return path.toString();
    }

    private static AssessmentType parseFilterType(String value)
    {
        if (value.isBlank())
        {
            return null;
        }

        try
        {
            return AssessmentType.valueOf(value);
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    private static UUID parseFilterCourse(String value)
    {
        if (value.isBlank())
        {
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    private static String labelFor(Map<UUID, String> labels, String rawId)
    {
        if (rawId == null || rawId.isBlank())
        {
            return "";
        }

        try
        {
            return labels.getOrDefault(UUID.fromString(rawId.trim()), "");
        }
        catch (IllegalArgumentException exception)
        {
            return "";
        }
    }

    private static String courseLabel(Course course)
    {
        return CatalogLabels.course(course);
    }

    /**
     * Group heading of the card list: the hierarchy path once per group,
     * shortened so long trees stay readable.
     */
    private String hierarchyLabel(Assessment assessment)
    {
        if (hierarchyService == null)
        {
            return "";
        }
        List<AssessmentHierarchyService.Path> paths =
                hierarchyService.pathsForAssessment(assessment);
        if (paths.isEmpty())
        {
            return "";
        }
        AssessmentHierarchyService.Path path = paths.get(0);
        List<com.dess.institution.domain.OrganizationalUnit> units =
                new java.util.ArrayList<>(path.units());
        if (units.size() > 3)
        {
            units = units.subList(units.size() - 3, units.size());
        }
        List<String> names = new java.util.ArrayList<>();
        units.forEach(unit -> names.add(unit.name()));
        if (path.groupCode() != null && !path.groupCode().isBlank())
        {
            names.add(path.groupCode());
        }
        return String.join(" / ", names);
    }

    private void renderEditError(HttpServletRequest request,
                                 HttpServletResponse response,
                                 Map<String, String> editForm,
                                 Map<String, String> editErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, editForm, editErrors,
                Web.param(request, "returnType"), Web.param(request, "returnCourse"),
                Web.param(request, "returnGroup"));
    }
}
