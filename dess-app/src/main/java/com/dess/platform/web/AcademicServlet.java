package com.dess.platform.web;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseCommand;
import com.dess.academic.application.CreatePeriodCommand;
import com.dess.academic.application.CreateProgramCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.CreateProgramWithFirstVersionCommand;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.AddProgramVersionModuleCommand;
import com.dess.academic.application.SetProgramVersionCreditRangeCommand;
import com.dess.academic.application.ProgramVersionCurriculumService;
import com.dess.academic.application.ProgramVersionModuleView;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.DuplicateCourseCodeException;
import com.dess.academic.exception.DuplicatePeriodException;
import com.dess.academic.exception.InvalidProgramVersionCreditsException;
import com.dess.academic.exception.ProgramVersionDeleteException;
import com.dess.academic.exception.ProgramVersionNotEditableException;
import com.dess.platform.web.view.AcademicView;
import com.dess.platform.web.view.CourseRow;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.ProgramRow;
import com.dess.platform.web.view.ProgramVersionRow;
import com.dess.platform.web.view.ProgramVersionModuleRow;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    @Inject
    private ProgramVersionCurriculumService programVersionCurriculumService;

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
            case "createProgramVersion" -> createProgramVersion(request, response);
            case "addProgramVersionModule" -> addProgramVersionModule(request, response);
            case "removeProgramVersionModule" -> removeProgramVersionModule(request, response);
            case "setProgramVersionCredits" -> setProgramVersionCredits(request, response);
            case "activateProgramVersion" -> activateProgramVersion(request, response);
            case "archiveProgramVersion" -> archiveProgramVersion(request, response);
            case "deleteProgramVersion" -> deleteProgramVersion(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Unknown action.");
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
            Web.flash(request, "success", "Course " + form.get("code").toUpperCase()
                    + " was added to the catalogue.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (DuplicateCourseCodeException exception)
        {
            errors.put("courseCode", "This course code is already in use.");
            renderError(request, response, "course", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            if (form.get("code").isBlank())
            {
                errors.put("courseCode", "Enter a course code.");
            }
            if (form.get("title").isBlank())
            {
                errors.put("courseTitle", "Enter a course title.");
            }
            errors.putIfAbsent("form", exception.getMessage());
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
            Web.flash(request, "success", "Academic period " + form.get("academicYear")
                    + " term " + term + " was created.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (NumberFormatException exception)
        {
            errors.put("term", "Choose a term between 1 and 3.");
            renderError(request, response, "period", form, errors);
        }
        catch (DuplicatePeriodException exception)
        {
            errors.put("academicYear", "This period already exists.");
            renderError(request, response, "period", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, "period", form, errors);
        }
    }

    private void createProgram(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "name", "versionCode",
                "effectiveFrom", "effectiveTo", "minCredits", "maxCredits");
        Map<String, String> errors = Web.errors();

        try
        {
            int minCredits = parseInteger(form.get("minCredits"), 0, "minCredits", "Minimum credits", errors);
            Integer maxCredits = parseOptionalInteger(form.get("maxCredits"), "maxCredits", "Maximum credits", errors);
            LocalDate effectiveFrom = parseDate(form.get("effectiveFrom"), "effectiveFrom", "Effective from", errors);
            LocalDate effectiveTo = parseOptionalDate(form.get("effectiveTo"), "effectiveTo", "Effective to", errors);
            if (!errors.isEmpty())
            {
                renderError(request, response, "program", form, errors);
                return;
            }

            programService.createWithFirstVersion(new CreateProgramWithFirstVersionCommand(
                    form.get("code"), form.get("name"), form.get("versionCode"),
                    effectiveFrom, effectiveTo, minCredits, maxCredits));
            Web.flash(request, "success", "Program " + form.get("code").toUpperCase()
                    + " and its first version were created.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            if (form.get("code").isBlank()) errors.put("programCode", "Enter a program code.");
            if (form.get("name").isBlank()) errors.put("programName", "Enter a program name.");
            if (form.get("versionCode").isBlank()) errors.put("versionCode", "Enter a first version code.");
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, "program", form, errors);
        }
    }

    private void createProgramVersion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programId", "versionCode",
                "effectiveFrom", "effectiveTo", "minCredits", "maxCredits");
        Map<String, String> errors = Web.errors();

        try
        {
            long programId = parseLong(form.get("programId"), "programId", "Select a program", errors);
            int minCredits = parseInteger(form.get("minCredits"), 0, "minCredits", "Minimum credits", errors);
            Integer maxCredits = parseOptionalInteger(form.get("maxCredits"), "maxCredits", "Maximum credits", errors);
            LocalDate effectiveFrom = parseDate(form.get("effectiveFrom"), "effectiveFrom", "Effective from", errors);
            LocalDate effectiveTo = parseOptionalDate(form.get("effectiveTo"), "effectiveTo", "Effective to", errors);
            if (!errors.isEmpty())
            {
                renderError(request, response, "programVersion", form, errors);
                return;
            }

            var version = programService.createVersion(new CreateProgramVersionCommand(programId,
                    form.get("versionCode"), effectiveFrom, effectiveTo));
            programVersionCurriculumService.setCreditRange(new SetProgramVersionCreditRangeCommand(
                    version.id(), minCredits, maxCredits));
            Web.flash(request, "success", "Program version " + form.get("versionCode")
                    + " was created.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            if (form.get("versionCode").isBlank())
            {
                errors.put("versionCode", "Enter a version code.");
            }
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, "programVersion", form, errors);
        }
    }

    private void addProgramVersionModule(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId", "courseId", "credits");
        Map<String, String> errors = Web.errors();
        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId", "Select a version", errors);
            UUID courseId = Web.parseUuid(form.get("courseId"), "course", errors, "courseId");
            int credits = parseInteger(form.get("credits"), 1, "credits", "Credits", errors);
            if (!errors.isEmpty()) { renderError(request, response, "programVersionModule", form, errors); return; }
            programVersionCurriculumService.addModule(new AddProgramVersionModuleCommand(versionId, courseId, credits));
            Web.flash(request, "success", "Course was added to the program version.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, "programVersionModule", form, errors);
        }
    }

    private void removeProgramVersionModule(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId", "courseId");
        Map<String, String> errors = Web.errors();
        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId", "Select a version", errors);
            UUID courseId = Web.parseUuid(form.get("courseId"), "course", errors, "courseId");
            if (!errors.isEmpty()) { renderError(request, response, "programVersionModule", form, errors); return; }
            programVersionCurriculumService.removeModule(versionId, courseId);
            Web.flash(request, "success", "Course was removed from the program version.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, "programVersionModule", form, errors);
        }
    }

    private void setProgramVersionCredits(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId", "minCredits", "maxCredits");
        Map<String, String> errors = Web.errors();
        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId", "Select a version", errors);
            int minCredits = parseInteger(form.get("minCredits"), 0, "minCredits", "Minimum credits", errors);
            Integer maxCredits = parseOptionalInteger(form.get("maxCredits"), "maxCredits", "Maximum credits", errors);
            if (!errors.isEmpty()) { renderError(request, response, "programVersionCredits", form, errors); return; }
            programVersionCurriculumService.setCreditRange(new SetProgramVersionCreditRangeCommand(versionId, minCredits, maxCredits));
            Web.flash(request, "success", "Program version credit range was updated.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
            renderError(request, response, "programVersionCredits", form, errors);
        }
    }

    private void activateProgramVersion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId");
        Map<String, String> errors = Web.errors();
        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId", "Select a version", errors);
            if (!errors.isEmpty()) { renderError(request, response, "programVersionActivation", form, errors); return; }
            programService.activateVersion(versionId);
            Web.flash(request, "success", "Program version was activated.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException | IllegalStateException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, "programVersionActivation", form, errors);
        }
    }

    private void archiveProgramVersion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId");
        Map<String, String> errors = Web.errors();

        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId",
                    "Select a version", errors);
            if (!errors.isEmpty())
            {
                renderError(request, response, "programVersionArchiving", form, errors);
                return;
            }
            programService.archiveVersion(versionId);
            Web.flash(request, "success", "Program version was archived.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException | IllegalStateException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, "programVersionArchiving", form, errors);
        }
    }

    private void deleteProgramVersion(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "programVersionId");
        Map<String, String> errors = Web.errors();

        try
        {
            long versionId = parseLong(form.get("programVersionId"), "programVersionId",
                    "Select a version", errors);
            if (!errors.isEmpty())
            {
                renderError(request, response, "programVersionDeletion", form, errors);
                return;
            }
            programService.deleteDraftVersion(versionId);
            Web.flash(request, "success", "Program version was deleted.");
            Web.redirect(request, response, LIST_PATH);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, "programVersionDeletion", form, errors);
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
                .map(program -> {
                    List<ProgramVersionRow> versions = programService.listVersions(program.id()).stream()
                            .map(version -> {
                                List<ProgramVersionModuleRow> modules = programVersionCurriculumService
                                        .listModules(version.id()).stream()
                                        .map(module -> new ProgramVersionModuleRow(module.courseId(),
                                                module.courseCode(), module.courseTitle(), module.credits()))
                                        .toList();
                                java.util.Set<UUID> moduleIds = modules.stream()
                                        .map(ProgramVersionModuleRow::courseId)
                                        .collect(java.util.stream.Collectors.toSet());
                                List<CourseRow> availableCourses = courseService.list().stream()
                                        .filter(course -> !moduleIds.contains(course.id()))
                                        .map(course -> new CourseRow(course.id(), course.code(), course.title(), course.active()))
                                        .toList();
                                return new ProgramVersionRow(
                                        version.id(), version.code(), version.effectiveFrom(), version.effectiveTo(),
                                        version.status().name(), version.minCredits(), version.maxCredits(),
                                        programVersionCurriculumService.totalCredits(version.id()),
                                        modules, availableCourses);
                            })
                            .toList();
                    return new ProgramRow(program.id(), program.code(), program.name(),
                            program.status() == AcademicProgramStatus.ACTIVE, versions);
                })
                .toList();

        List<CourseRow> courses = courseService.list().stream()
                .map(course -> new CourseRow(course.id(), course.code(), course.title(), course.active()))
                .toList();

        AcademicView view = new AcademicView(periods, programs, courses,
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                periodForm, periodErrors,
                programForm, programErrors,
                courseForm, courseErrors,
                Web.form(), Map.of(),
                Web.form(), Map.of(),
                Web.form(), Map.of());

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

    private long parseLong(String value, String key, String message,
                           Map<String, String> errors)
    {
        try
        {
            long parsed = Long.parseLong(value);
            if (parsed <= 0)
            {
                errors.put(key, message);
                return 0L;
            }
            return parsed;
        }
        catch (NumberFormatException exception)
        {
            errors.put(key, message);
            return 0L;
        }
    }

    private int parseInteger(String value, int minimum, String key, String label,
                             Map<String, String> errors)
    {
        try
        {
            int parsed = Integer.parseInt(value);
            if (parsed < minimum)
            {
                errors.put(key, label + " must be at least " + minimum + ".");
                return minimum;
            }
            return parsed;
        }
        catch (NumberFormatException exception)
        {
            errors.put(key, label + " must be a whole number.");
            return minimum;
        }
    }

    private Integer parseOptionalInteger(String value, String key, String label,
                                         Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            int parsed = Integer.parseInt(value);
            if (parsed < 0)
            {
                errors.put(key, label + " must not be negative.");
                return null;
            }
            return parsed;
        }
        catch (NumberFormatException exception)
        {
            errors.put(key, label + " must be a whole number.");
            return null;
        }
    }

    private LocalDate parseDate(String value, String key, String label,
                                Map<String, String> errors)
    {
        try
        {
            return LocalDate.parse(value);
        }
        catch (RuntimeException exception)
        {
            errors.put(key, label + " must use the yyyy-MM-dd format.");
            return null;
        }
    }

    private LocalDate parseOptionalDate(String value, String key, String label,
                                        Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            return LocalDate.parse(value);
        }
        catch (RuntimeException exception)
        {
            errors.put(key, label + " must use the yyyy-MM-dd format.");
            return null;
        }
    }
}
