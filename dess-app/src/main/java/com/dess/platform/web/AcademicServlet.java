package com.dess.platform.web;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.DuplicateCourseCodeException;
import com.dess.academic.exception.DuplicatePeriodException;
import com.dess.academic.exception.MissingInstitutionRootException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.exception.NotInitializedException;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Academic catalogue page: periods, programs and courses.
 *
 * <p>Each creation form sits next to its list. A group's program is not a catalogue entry:
 * it is identified by the group, the academic year and the period.</p>
 */
@WebServlet("/app/academic")
public class AcademicServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/academic";

    @Inject
    private PeriodService periodService;

    @Inject
    private HierarchyService hierarchyService;

    @Inject
    private ProgramService programService;

    @Inject
    private CourseService courseService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Renders the academic catalogue page after checking academic:read and exposing flash messages, with empty period, program and course forms.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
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

    /**
     * @brief Dispatches catalogue write actions (create course, period or program; activate or deactivate program) after checking academic:write; unknown actions get 400.
     * @param request HTTP request carrying the action and form fields
     * @param response HTTP response receiving the rendered view, error or redirect
     */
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
            case "activateProgram" -> changeProgramStatus(request, response, true);
            case "deactivateProgram" -> changeProgramStatus(request, response, false);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    /**
     * @brief Creates a course with a generated unique CRS code from its title; flashes success and redirects to the courses section, or re-renders the course form with errors.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void createCourse(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "title");
        Map<String, String> errors = Web.errors();

        if (form.get("title").isBlank())
        {
            errors.put("courseTitle", Messages.get("academic.enterCourseTitle"));
            renderError(request, response, "course", form, errors);
            return;
        }

        Set<String> existingCodes = new HashSet<>();
        for (Course existing : courseService.list())
        {
            existingCodes.add(existing.code());
        }
        String generatedCode = Web.generateCode(form.get("title"), existingCodes, "CRS");

        try
        {
            Course created = courseService.create(
                    new CreateCourseCommand(generatedCode, form.get("title")));
            Web.flash(request, "success",
                    Messages.get("academic.courseAdded", created.title()));
            Web.redirect(request, response, LIST_PATH + "#courses");
        }
        catch (DuplicateCourseCodeException exception)
        {
            errors.put("form", Messages.get("academic.duplicateCourseCode"));
            renderError(request, response, "course", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", Messages.get("error.invalidInput"));
            renderError(request, response, "course", form, errors);
        }
    }

    /**
     * @brief Validates type, term, period count and optional dates, then creates the period; flashes success and redirects to the periods section, or re-renders the period form with errors.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void createPeriod(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "academicYear", "term", "type",
                "periodCount", "label", "startsAt", "endsAt");
        Map<String, String> errors = Web.errors();

        PeriodType type;

        try
        {
            type = PeriodType.fromCode(form.get("type"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("type", Messages.get("academic.choosePeriodType"));
            renderError(request, response, "period", form, errors);
            return;
        }

        int periodCount = type.defaultPeriodCount();

        if (type.hasCustomPeriodCount())
        {
            try
            {
                periodCount = Integer.parseInt(form.get("periodCount"));
            }
            catch (NumberFormatException exception)
            {
                errors.put("periodCount", Messages.get("academic.enterPeriodCount"));
                renderError(request, response, "period", form, errors);
                return;
            }

            if (periodCount < 1 || periodCount > PeriodType.MAX_PERIOD_COUNT)
            {
                errors.put("periodCount", Messages.get("academic.periodCountOutOfRange",
                        PeriodType.MAX_PERIOD_COUNT));
                renderError(request, response, "period", form, errors);
                return;
            }
        }

        int term;

        try
        {
            term = Integer.parseInt(form.get("term"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("term", Messages.get("academic.chooseTerm"));
            renderError(request, response, "period", form, errors);
            return;
        }

        String label = form.get("label");

        java.time.LocalDate startsAt = null;
        java.time.LocalDate endsAt = null;
        if (!form.get("startsAt").isBlank() || !form.get("endsAt").isBlank())
        {
            try
            {
                startsAt = java.time.LocalDate.parse(form.get("startsAt"));
                endsAt = java.time.LocalDate.parse(form.get("endsAt"));
                if (endsAt.isBefore(startsAt))
                {
                    throw new java.time.DateTimeException("end before start");
                }
            }
            catch (RuntimeException exception)
            {
                errors.put("startsAt", Messages.get("academic.periodDatesInvalid"));
                renderError(request, response, "period", form, errors);
                return;
            }
        }

        try
        {
            periodService.create(new CreatePeriodCommand(form.get("academicYear"), term, type,
                    periodCount, label, null, startsAt, endsAt));
            Web.flash(request, "success", Messages.get("academic.periodCreated",
                    form.get("academicYear"), PeriodRow.termLabel(type, term, label)));
            Web.redirect(request, response, LIST_PATH + "#periods");
        }
        catch (MissingInstitutionRootException exception)
        {
            errors.put("form", Messages.get("academic.periodNeedsInstitutionRoot"));
            renderError(request, response, "period", form, errors);
        }
        catch (DuplicatePeriodException exception)
        {
            errors.put("academicYear", Messages.get("academic.duplicatePeriod"));
            renderError(request, response, "period", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            if (!form.get("academicYear").matches("[0-9]{4}-[0-9]{4}"))
            {
                errors.put("academicYear", Messages.get("academic.enterAcademicYear"));
            }
            else if (label != null && label.trim().length() > 100)
            {
                errors.put("label", Messages.get("academic.periodNameTooLong"));
            }
            else if (term < 1 || term > periodCount)
            {
                errors.put("term", Messages.get("academic.termOutOfRange", periodCount));
            }
            else
            {
                errors.put("academicYear", Messages.get("academic.yearNotConsecutive"));
            }
            renderError(request, response, "period", form, errors);
        }
    }

    /**
     * @brief Creates a program linked to the selected periods; flashes success and redirects to the programs section, or re-renders the program form with errors.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void createProgram(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "name");
        Map<String, String> errors = Web.errors();
        List<Long> periodIds = new ArrayList<>();

        String[] selectedPeriods = request.getParameterValues("periodIds");
        if (selectedPeriods == null || selectedPeriods.length == 0)
        {
            errors.put("programPeriods", Messages.get("academic.chooseProgramPeriod"));
        }
        else
        {
            for (String value : selectedPeriods)
            {
                try
                {
                    long periodId = Long.parseLong(value);
                    if (periodId <= 0) throw new NumberFormatException();
                    periodIds.add(periodId);
                }
                catch (NumberFormatException exception)
                {
                    errors.put("programPeriods", Messages.get("academic.chooseProgramPeriod"));
                    break;
                }
            }
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, "program", form, errors);
            return;
        }

        try
        {
            programService.create(new CreateProgramCommand(form.get("code"), form.get("name"), periodIds));
            Web.flash(request, "success",
                    Messages.get("academic.programCreated", form.get("code").toUpperCase()));
            Web.redirect(request, response, LIST_PATH + "#programs");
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

    /**
     * @brief Activates or deactivates the program named by programId, flashes the outcome and redirects to the programs section; sends 400 for a malformed or non-positive identifier.
     * @param request HTTP request carrying programId
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param activate true to activate, false to deactivate
     */
    private void changeProgramStatus(HttpServletRequest request, HttpServletResponse response,
                                     boolean activate)
            throws ServletException, IOException
    {
        long programId;
        try
        {
            programId = Long.parseLong(Web.param(request, "programId"));
            if (programId <= 0) throw new NumberFormatException();
        }
        catch (NumberFormatException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.invalidInput"));
            return;
        }

        try
        {
            if (activate)
            {
                programService.activate(programId);
                Web.flash(request, "success", programStatusMessage("academic.programActivated", "Programme activé"));
            }
            else
            {
                programService.deactivate(programId);
                Web.flash(request, "success", programStatusMessage("academic.programDeactivated", "Programme désactivé"));
            }
        }
        catch (AcademicException | IllegalArgumentException | IllegalStateException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }
        Web.redirect(request, response, LIST_PATH + "#programs");
    }

    /**
     * @brief Returns the localized message for a key, falling back to the given text when the bundle entry is missing.
     * @param key message bundle key
     * @param fallback text returned when the key is missing
     * @return the localized message or the fallback
     */
    private String programStatusMessage(String key, String fallback)
    {
        try
        {
            return Messages.get(key);
        }
        catch (java.util.MissingResourceException exception)
        {
            return fallback;
        }
    }

    /**
     * @brief Builds the period, program and course rows, including owning-unit names, and renders the AcademicView.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param periodForm period form values to redisplay
     * @param periodErrors period form errors to display
     * @param programForm program form values to redisplay
     * @param programErrors program form errors to display
     * @param courseForm course form values to redisplay
     * @param courseErrors course form errors to display
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
                        Map<String, String> periodForm, Map<String, String> periodErrors,
                        Map<String, String> programForm, Map<String, String> programErrors,
                        Map<String, String> courseForm, Map<String, String> courseErrors)
            throws ServletException, IOException
    {
        List<PeriodRow> periods = periodService.listAll().stream()
                .map(period -> new PeriodRow(period.id(), period.academicYear(), period.term(), period.type(),
                        period.periodCount(), period.label(), period.owningUnitId(),
                        owningUnitName(period.owningUnitId())))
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

    /**
     * @brief Returns the institution unit name for an identifier, or null for a blank, unknown or unconfigured unit.
     * @param unitId institution unit identifier, may be blank
     * @return the unit name, or null
     */
    private String owningUnitName(String unitId)
    {
        if (unitId == null || unitId.isBlank())
        {
            return null;
        }

        try
        {
            return hierarchyService.getById(unitId)
                    .map(OrganizationalUnit::name)
                    .orElse(null);
        }
        catch (NotInitializedException exception)
        {
            return null;
        }
    }

    /**
     * @brief Sets status 400 and re-renders the catalogue keeping only the named form's values and errors, the other forms empty.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param formName which form failed: period, program or course
     * @param form submitted values of the failing form
     * @param errors errors of the failing form to display
     */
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
