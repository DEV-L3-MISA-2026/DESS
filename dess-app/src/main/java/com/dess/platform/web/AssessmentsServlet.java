package com.dess.platform.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.exception.InvalidAssessmentException;
import com.dess.platform.web.view.AssessmentRow;
import com.dess.platform.web.view.AssessmentsView;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Assessment definitions: list and create.
 *
 * <p>The page lists every definition with its course, type, maximum score,
 * duration and status. Creating one validates the form on the server, stores
 * the definition through the application service and then shows it on the
 * list. A failed submission returns HTTP 400 with the entered values and a
 * summary of the field errors.</p>
 *
 * <p>Reading needs {@code assessment:read}; creating needs
 * {@code assessment:write}. Professors and students hold only the read
 * permission, so the write control is hidden and the POST is refused on the
 * server.</p>
 */
@WebServlet("/app/assessments")
public class AssessmentsServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/assessments";
    private static final String UNKNOWN_COURSE = "Unknown course";
    private static final BigDecimal MAXIMUM_SCORE = new BigDecimal("9999.99");

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private CourseService courseService;

    @Inject
    private AuthorizationService authorizationService;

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
        showPage(request, response, Web.form(), Map.of());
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

        if (!"createAssessment".equals(action))
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            return;
        }

        createAssessment(request, response);
    }

    private void createAssessment(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "courseId", "title", "type",
                "maximumScore", "durationMinutes");
        Map<String, String> errors = Web.errors();

        UUID courseId = parseCourseId(form.get("courseId"), errors);
        String title = form.get("title");
        if (title.isBlank())
        {
            errors.put("title", "Enter a title.");
        }
        else if (title.length() > 200)
        {
            errors.put("title", "Use at most 200 characters.");
        }
        AssessmentType type = parseType(form.get("type"), errors);
        BigDecimal maximumScore = parseMaximumScore(form.get("maximumScore"), errors);
        Integer durationMinutes = parseDuration(form.get("durationMinutes"), errors);

        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }

        try
        {
            Assessment assessment = assessmentService.create(new CreateAssessmentCommand(
                    courseId, title, type, maximumScore, durationMinutes));
            Web.flash(request, "success", "Assessment \"" + assessment.title()
                    + "\" was created.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (InvalidAssessmentException exception)
        {
            errors.put("form", "The selected course no longer exists. Choose another course.");
            renderError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage() == null
                    ? "The assessment could not be created."
                    : exception.getMessage());
            renderError(request, response, form, errors);
        }
    }

    private static UUID parseCourseId(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("courseId", "Choose a course.");
            return null;
        }

        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("courseId", "Choose a course from the list.");
            return null;
        }
    }

    private static AssessmentType parseType(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("type", "Choose an assessment type.");
            return null;
        }

        try
        {
            return AssessmentType.valueOf(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("type", "Choose an assessment type.");
            return null;
        }
    }

    private static BigDecimal parseMaximumScore(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("maximumScore", "Enter a maximum score.");
            return null;
        }

        BigDecimal score;
        try
        {
            score = new BigDecimal(value);
        }
        catch (NumberFormatException exception)
        {
            errors.put("maximumScore", "Enter a number such as 20 or 20.5.");
            return null;
        }

        if (score.compareTo(BigDecimal.ZERO) <= 0)
        {
            errors.put("maximumScore", "The maximum score must be greater than zero.");
            return null;
        }
        if (score.scale() > 2)
        {
            errors.put("maximumScore", "Use at most two decimal places.");
            return null;
        }
        if (score.compareTo(MAXIMUM_SCORE) > 0)
        {
            errors.put("maximumScore", "Use a score of at most 9999.99.");
            return null;
        }

        return score;
    }

    private static Integer parseDuration(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("durationMinutes", "Enter a duration in minutes.");
            return null;
        }

        try
        {
            int minutes = Integer.parseInt(value);
            if (minutes <= 0)
            {
                errors.put("durationMinutes", "The duration must be greater than zero.");
                return null;
            }
            return minutes;
        }
        catch (NumberFormatException exception)
        {
            errors.put("durationMinutes", "Enter whole minutes, for example 90.");
            return null;
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        List<Course> courses = courseService.list();
        Map<UUID, String> courseLabels = new LinkedHashMap<>();
        List<Option> courseOptions = new ArrayList<>();

        for (Course course : courses)
        {
            String label = courseLabel(course);
            courseLabels.put(course.id(), label);
            courseOptions.add(Option.of(course.id().toString(), label,
                    course.id().toString().equals(form.get("courseId"))));
        }

        List<AssessmentRow> assessments = assessmentService.list().stream()
                .map(assessment -> new AssessmentRow(
                        assessment.title(),
                        courseLabels.getOrDefault(assessment.courseId(), UNKNOWN_COURSE),
                        AssessmentPresentation.typeLabel(assessment.type()),
                        assessment.maximumScore().toPlainString(),
                        assessment.durationMinutes() + " min",
                        assessment.active(),
                        Web.moment(assessment.createdAt())))
                .toList();

        AssessmentsView view = new AssessmentsView(assessments, courseOptions, form, errors,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE));

        Views.render(request, response, view);
    }

    private static String courseLabel(Course course)
    {
        String label = course.code() + " - " + course.title();

        return course.active() ? label : label + " (inactive)";
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, form, errors);
    }
}
