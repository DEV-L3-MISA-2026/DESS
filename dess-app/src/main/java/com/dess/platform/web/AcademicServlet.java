package com.dess.platform.web;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.DuplicateCourseCodeException;
import com.dess.academic.exception.DuplicatePeriodException;
import com.dess.platform.web.view.AcademicView;
import com.dess.platform.web.view.CourseRow;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.ProgramRow;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Academic catalog page: periods, programs and courses.
 *
 * <p>The page separates the three concepts and keeps each creation form next to its
 * list. A course is the catalogue entry; offerings are not implemented yet.</p>
 */
@WebServlet("/app/academic")
public class AcademicServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/academic";

    @Inject
    private PeriodService periodService;

    @Inject
    private ProgramService programService;

    @Inject
    private CourseService courseService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ACADEMIC_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        render(request, response,
                Web.form(), Map.of(),
                Web.form(), Map.of(),
                Web.form(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ACADEMIC_WRITE))
        {
            return;
        }

        String action = Web.param(request, "action");

        switch (action)
        {
            case "createCourse" -> createCourse(request, response);
            case "createPeriod" -> createPeriod(request, response);
            case "createProgram" -> createProgram(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    private void createCourse(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "title");
        Map<String, String> errors = Web.errors();

        try
        {
            courseService.create(new CreateCourseCommand(form.get("code"), form.get("title")));
            Web.flash(request, "success",
                    Messages.get("academic.courseAdded", form.get("code").toUpperCase()));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (DuplicateCourseCodeException exception)
        {
            errors.put("courseCode", Messages.get("academic.duplicateCourseCode"));
            renderError(request, response, "course", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            if (form.get("code").isBlank())
            {
                errors.put("courseCode", Messages.get("academic.enterCourseCode"));
            }
            if (form.get("title").isBlank())
            {
                errors.put("courseTitle", Messages.get("academic.enterCourseTitle"));
            }
            errors.putIfAbsent("form", Messages.get("error.invalidInput"));
            renderError(request, response, "course", form, errors);
        }
    }

    private void createPeriod(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "academicYear", "term");
        Map<String, String> errors = Web.errors();

        try
        {
            int term = Integer.parseInt(form.get("term"));
            periodService.create(new CreatePeriodCommand(form.get("academicYear"), term));
            Web.flash(request, "success", Messages.get("academic.periodCreated",
                    form.get("academicYear"), term));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (NumberFormatException exception)
        {
            errors.put("term", Messages.get("academic.chooseTerm"));
            renderError(request, response, "period", form, errors);
        }
        catch (DuplicatePeriodException exception)
        {
            errors.put("academicYear", Messages.get("academic.duplicatePeriod"));
            renderError(request, response, "period", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("error.invalidInput"));
            renderError(request, response, "period", form, errors);
        }
    }

    private void createProgram(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "name");
        Map<String, String> errors = Web.errors();

        try
        {
            programService.create(new CreateProgramCommand(form.get("code"), form.get("name")));
            Web.flash(request, "success",
                    Messages.get("academic.programCreated", form.get("code").toUpperCase()));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            if (form.get("code").isBlank())
            {
                errors.put("programCode", Messages.get("academic.enterProgramCode"));
            }
            if (form.get("name").isBlank())
            {
                errors.put("programName", Messages.get("academic.enterProgramName"));
            }
            errors.putIfAbsent("form", Messages.get("error.invalidInput"));
            renderError(request, response, "program", form, errors);
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
                        Map<String, String> periodForm, Map<String, String> periodErrors,
                        Map<String, String> programForm, Map<String, String> programErrors,
                        Map<String, String> courseForm, Map<String, String> courseErrors)
            throws ServletException, IOException
    {
        List<PeriodRow> periods = periodService.listAll().stream()
                .map(period -> new PeriodRow(period.academicYear(), period.term()))
                .toList();

        List<ProgramRow> programs = programService.listAll().stream()
                .map(program -> new ProgramRow(program.id(), program.code(), program.name(),
                        program.status() == AcademicProgramStatus.ACTIVE))
                .toList();

        List<CourseRow> courses = courseService.list().stream()
                .map(course -> new CourseRow(course.id(), course.code(), course.title(), course.active()))
                .toList();

        AcademicView view = new AcademicView(periods, programs, courses,
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                periodForm, periodErrors,
                programForm, programErrors,
                courseForm, courseErrors);

        Views.render(request, response, view);
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             String formName, Map<String, String> form,
                             Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        Map<String, String> empty = Map.of();
        Map<String, String> periodForm = "period".equals(formName) ? form : Web.form();
        Map<String, String> periodErrors = "period".equals(formName) ? errors : empty;
        Map<String, String> programForm = "program".equals(formName) ? form : Web.form();
        Map<String, String> programErrors = "program".equals(formName) ? errors : empty;
        Map<String, String> courseForm = "course".equals(formName) ? form : Web.form();
        Map<String, String> courseErrors = "course".equals(formName) ? errors : empty;

        render(request, response,
                periodForm, periodErrors,
                programForm, programErrors,
                courseForm, courseErrors);
    }
}
