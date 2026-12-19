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
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.CreateRetakeCommand;
import com.dess.assessment.application.UpdateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.assessment.exception.RetakeWithoutNormalSessionException;
import com.dess.shared.i18n.Messages;
import com.dess.platform.web.view.AssessmentRow;
import com.dess.platform.web.view.AssessmentsView;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Assessment definitions: list, create, edit, deactivate, reactivate.
 *
 * <p>The page lists definitions with their course, type, maximum score,
 * duration and status, filtered by the {@code type} and {@code course} URL
 * parameters. Creation and editing happen in dialogs opened from the list;
 * deactivation and reactivation ask for confirmation in a dialog. An
 * assessment is never deleted: deactivation keeps existing results and
 * stops new ones. A failed creation or edit returns HTTP 400 and reopens
 * the dialog with the entered values and a summary of the field errors.
 * Successful actions redirect back to the list, keeping the filters.</p>
 *
 * <p>Reading needs {@code assessment:read}; writing needs
 * {@code assessment:write}. Professors and students hold only the read
 * permission, so the write controls are hidden and the POST is refused on
 * the server.</p>
 */
@WebServlet("/app/assessments")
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
        showPage(request, response, Web.form(), Map.of(), Web.form(), Map.of(),
                Web.param(request, "type"), Web.param(request, "course"),
                Web.param(request, "group"));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        String action = Web.param(request, "action");

        switch (action)
        {
            case "createAssessment" -> createAssessment(request, response);
            case "updateAssessment" -> updateAssessment(request, response);
            case "deactivateAssessment" -> changeActive(request, response, false);
            case "reactivateAssessment" -> changeActive(request, response, true);
            case "createRetake" -> createRetake(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    private void createAssessment(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "courseId", "studentGroupId",
                "title", "type", "maximumScore", "durationMinutes");
        Map<String, String> errors = Web.errors();
        ParsedDefinition parsed = parseDefinition(form, errors, "");

        if (!errors.isEmpty())
        {
            renderCreateError(request, response, form, errors);
            return;
        }

        try
        {
            Assessment assessment = assessmentService.create(new CreateAssessmentCommand(
                    parsed.courseId(), parsed.studentGroupId(), form.get("title"),
                    parsed.type(), parsed.maximumScore(), parsed.durationMinutes()));
            Web.flash(request, "success",
                    Messages.get("assessments.createdMessage", assessment.title()));
            redirectToList(request, response);
        }
        catch (InvalidAssessmentException exception)
        {
            // The service message is an internal reason code, never shown.
            if (hasReason(exception, "assessment hierarchy link required"))
            {
                errors.put("courseId",
                        Messages.get("assessments.hierarchyMissing"));
            }
            else if (hasReason(exception, "student group not found"))
            {
                errors.put("studentGroupId", Messages.get("assessments.groupMissing"));
            }
            else if (hasReason(exception, "course not found"))
            {
                errors.put("form", Messages.get("assessments.courseMissing"));
            }
            else
            {
                errors.putIfAbsent("form", ErrorMessages.of(exception));
            }
            renderCreateError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderCreateError(request, response, form, errors);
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

    /**
     * @brief Creates a retake of the chosen normal assessment (EXM-1, DEC-2).
     *
     * <p>The retake keeps the course, class group and type of the original. The service
     * refuses it until the original had an exam session that was not cancelled.</p>
     */
    private void createRetake(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        UUID originalId = parseAssessmentId(Web.param(request, "assessmentId"));
        if (originalId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("assessments.unknown"));
            return;
        }

        String title = Web.param(request, "title").trim();
        BigDecimal maximumScore = parseScore(Web.param(request, "maximumScore"));
        Integer duration = parseMinutes(Web.param(request, "durationMinutes"));
        if (title.isEmpty() || maximumScore == null || duration == null)
        {
            Web.flash(request, "error", Messages.get("assessments.retakeFieldsMissing"));
            redirectToList(request, response);
            return;
        }

        try
        {
            Assessment original = assessmentService.get(originalId);
            Assessment retake = assessmentService.createRetake(new CreateRetakeCommand(
                    originalId, title, original.type(), maximumScore, duration));
            Web.flash(request, "success",
                    Messages.get("assessments.retakeCreated", retake.title()));
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("assessments.notFound"));
            return;
        }
        catch (RetakeWithoutNormalSessionException exception)
        {
            Web.flash(request, "error", Messages.get("assessments.retakeNeedsSession",
                    assessmentService.get(originalId).title()));
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }
        redirectToList(request, response);
    }

    private static BigDecimal parseScore(String value)
    {
        try
        {
            BigDecimal score = new BigDecimal(value.trim().replace(',', '.'));
            return score.signum() > 0 && score.scale() <= 2 ? score : null;
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }

    private static Integer parseMinutes(String value)
    {
        try
        {
            int minutes = Integer.parseInt(value.trim());
            return minutes > 0 ? minutes : null;
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }

    private record ParsedDefinition(UUID courseId, UUID studentGroupId,
                                    AssessmentType type, BigDecimal maximumScore,
                                    Integer durationMinutes)
    {
    }

    /**
     * Validates the shared definition fields. The prefix names the dialog
     * fields: empty for creation, {@code edit} for the edit dialog, so each
     * error key is the DOM id of its field.
     */
    private static ParsedDefinition parseDefinition(Map<String, String> form,
                                                    Map<String, String> errors,
                                                    String prefix)
    {
        UUID courseId = parseCourseId(form.get("courseId"), errors,
                prefix.isEmpty() ? "courseId" : "editCourseId");
        UUID studentGroupId = parseStudentGroupId(form.get("studentGroupId"), errors,
                prefix.isEmpty() ? "studentGroupId" : "editStudentGroupId");
        String title = form.get("title");
        String titleField = prefix.isEmpty() ? "title" : "editTitle";
        if (title.isBlank())
        {
            errors.put(titleField, Messages.get("assessments.enterTitle"));
        }
        else if (title.length() > 200)
        {
            errors.put(titleField, Messages.get("assessments.titleTooLong", 200));
        }
        AssessmentType type = parseType(form.get("type"), errors,
                prefix.isEmpty() ? "type" : "editType");
        BigDecimal maximumScore = parseMaximumScore(form.get("maximumScore"), errors,
                prefix.isEmpty() ? "maximumScore" : "editMaximumScore");
        Integer durationMinutes = parseDuration(form.get("durationMinutes"), errors,
                prefix.isEmpty() ? "durationMinutes" : "editDurationMinutes");
        return new ParsedDefinition(courseId, studentGroupId, type, maximumScore,
                durationMinutes);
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
                          Map<String, String> form, Map<String, String> errors,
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
        String selectedCourseLabel = labelFor(courseLabels, form.get("courseId"));
        String selectedEditCourseLabel = labelFor(courseLabels, editForm.get("courseId"));

        List<StudentGroup> groups = studentGroupService == null
                ? List.of() : studentGroupService.listAll();
        Map<Long, String> periodLabels = periodService == null
                ? Map.of() : CatalogLabels.periodLabels(periodService.listAll());
        Map<UUID, String> groupLabels = new LinkedHashMap<>();
        List<Option> groupOptions = new ArrayList<>();
        List<Option> groupFilterOptions = new ArrayList<>();
        for (StudentGroup group : groups)
        {
            String label = CatalogLabels.group(group, periodLabels);
            List<AssessmentHierarchyService.Path> groupPaths = pathsByCourse.values()
                    .stream().flatMap(List::stream)
                    .filter(path -> path.group() != null
                            && path.group().id().equals(group.id()))
                    .toList();
            if (!groupPaths.isEmpty())
            {
                label = label + " - " + groupPaths.get(0).label();
            }
            groupLabels.put(group.id(), label);
            if (hierarchyService == null || !groupPaths.isEmpty())
            {
                groupOptions.add(Option.of(group.id().toString(), label,
                        group.id().toString().equals(form.get("studentGroupId"))));
            }
            groupFilterOptions.add(Option.of(group.id().toString(), label,
                    group.id().toString().equals(filterGroup)));
        }

        AssessmentType typeFilter = parseFilterType(filterType);
        UUID courseFilter = parseFilterCourse(filterCourse);
        UUID groupFilter = parseFilterCourse(filterGroup);
        boolean filtersActive = !filterType.isBlank() || !filterCourse.isBlank()
                || !filterGroup.isBlank();
        boolean unknownFilter = (filtersActive && !filterType.isBlank() && typeFilter == null)
                || (filtersActive && !filterCourse.isBlank() && courseFilter == null)
                || (filtersActive && !filterGroup.isBlank()
                        && (groupFilter == null || !groupLabels.containsKey(groupFilter)));

        List<Assessment> all = assessmentService.list();
        Map<UUID, String> titles = all.stream()
                .collect(Collectors.toMap(Assessment::id, Assessment::title,
                        (first, second) -> first));
        List<AssessmentRow> assessments = all.stream()
                .filter(assessment -> !unknownFilter)
                .filter(assessment -> typeFilter == null || assessment.type() == typeFilter)
                .filter(assessment -> courseFilter == null
                        || assessment.courseId().equals(courseFilter))
                .filter(assessment -> groupFilter == null
                        || groupFilter.equals(assessment.studentGroupId()))
                .map(assessment -> new AssessmentRow(
                        assessment.id().toString(),
                        assessment.title(),
                        assessment.courseId().toString(),
                        courseLabels.getOrDefault(assessment.courseId(),
                                Messages.get("assessments.unknownCourse")),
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
                                : ""))
                .toList();

        AssessmentsView view = new AssessmentsView(assessments, hasCourses,
                filterCourseLabel, selectedCourseLabel, selectedEditCourseLabel,
                groupOptions, groupFilterOptions, filterType,
                filterCourse, filterGroup, form, errors,
                editForm, editErrors,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                filtersActive);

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

    private void renderCreateError(HttpServletRequest request,
                                   HttpServletResponse response,
                                   Map<String, String> form,
                                   Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, form, errors, Web.form(), Map.of(),
                Web.param(request, "returnType"), Web.param(request, "returnCourse"),
                Web.param(request, "returnGroup"));
    }

    private void renderEditError(HttpServletRequest request,
                                 HttpServletResponse response,
                                 Map<String, String> editForm,
                                 Map<String, String> editErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, Web.form(), Map.of(), editForm, editErrors,
                Web.param(request, "returnType"), Web.param(request, "returnCourse"),
                Web.param(request, "returnGroup"));
    }
}
