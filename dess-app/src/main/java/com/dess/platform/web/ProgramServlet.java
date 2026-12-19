package com.dess.platform.web;

import com.dess.academic.application.AddProgramVersionModuleCommand;
import com.dess.academic.application.CoursePrerequisiteService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.ProgramVersionCurriculumService;
import com.dess.academic.application.ProgramVersionModuleView;
import com.dess.academic.application.SetProgramVersionCreditRangeCommand;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.PeriodNotFoundException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.ProgramDetailView;
import com.dess.platform.web.view.ProgramEnrollmentRow;
import com.dess.platform.web.view.ProgramModuleRow;
import com.dess.platform.web.view.ProgramVersionRow;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Program detail page: versions, their status and the students enrolled in a
 * version.
 *
 * <p>All writes go through the academic application services. The page never
 * activates a version or creates an enrollment itself.</p>
 */
@WebServlet("/app/academic/programs")
public class ProgramServlet extends HttpServlet
{
    /** DOM id of the period choice in the version form. */
    static final String VERSION_PERIOD_FIELD = "versionPeriod";

    private static final String LIST_PATH = "/app/academic";

    @Inject
    private ProgramService programService;

    @Inject
    private ProgramEnrollmentService enrollmentService;

    @Inject
    private ProgramVersionCurriculumService curriculumService;

    @Inject
    private CourseService courseService;

    @Inject
    private CoursePrerequisiteService prerequisiteService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private PeriodService periodService;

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
        long programId;
        Long versionId;
        try
        {
            programId = programId(request);
            versionId = optionalVersionId(request);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        render(request, response, programId, versionId,
                Web.form(), Map.of(), Web.form(), Map.of(),
                Web.form(), Map.of(), Web.form(), Map.of(),
                HttpServletResponse.SC_OK);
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

        long programId;
        try
        {
            programId = programId(request);
            switch (Web.param(request, "action"))
            {
                case "createVersion" -> createVersion(request, response, programId);
                case "activateVersion" -> changeVersionStatus(request, response, programId, "activateVersion");
                case "deactivateVersion" -> changeVersionStatus(request, response, programId, "deactivateVersion");
                case "archiveVersion" -> changeVersionStatus(request, response, programId, "archiveVersion");
                case "unarchiveVersion" -> changeVersionStatus(request, response, programId, "unarchiveVersion");
                case "setCreditRange" -> setCreditRange(request, response, programId);
                case "addModule" -> addModule(request, response, programId);
                case "removeModule" -> removeModule(request, response, programId);
                case "enroll" -> enroll(request, response, programId);
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        Messages.get("error.unknownAction"));
            }
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    private void createVersion(HttpServletRequest request, HttpServletResponse response,
                               long programId) throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "periodId");
        Map<String, String> errors = Web.errors();
        String action = "createVersion";

        if (form.get("code").isBlank())
        {
            errors.put("versionCode", Messages.get("academic.enterVersionCode"));
        }
<        // PPL-5: the version is created for an existing period chosen from the list.
        Long periodId = parseLongQuietly(form.get("periodId"));
        if (periodId == null || periodId <= 0)
        {
            errors.put(VERSION_PERIOD_FIELD, Messages.get("academic.chooseVersionPeriod"));
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, programId, null, action, form, errors);
            return;
        }

        try
        {
            // A period has no dates: the version takes effect on the day it is created, so
            // program enrollments keep a start date to be checked against.
            ProgramVersion version = programService.createVersion(
                    new CreateProgramVersionCommand(programId, form.get("code"),
                            LocalDate.now(), null, periodId));
            Web.flash(request, "success",
                    Messages.get("academic.versionCreated", version.code()));
            Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                    + "&versionId=" + version.id());
        }
        catch (PeriodNotFoundException exception)
        {
            errors.put(VERSION_PERIOD_FIELD, Messages.get("academic.versionPeriodMissing"));
            renderError(request, response, programId, null, action, form, errors);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, programId, null, action, form, errors);
        }
    }

    private void changeVersionStatus(HttpServletRequest request, HttpServletResponse response,
                                     long programId, String action)
            throws ServletException, IOException
    {
        long versionId = requiredVersionId(request);

        try
        {
            ProgramVersion version = switch (action)
            {
                case "activateVersion" -> programService.activateVersion(versionId);
                case "deactivateVersion" -> programService.deactivateVersion(versionId);
                case "archiveVersion" -> programService.archiveVersion(versionId);
                case "unarchiveVersion" -> programService.unarchiveVersion(versionId);
                default -> throw new IllegalArgumentException("Unknown version status action");
            };

            String messageKey = switch (action)
            {
                case "activateVersion" -> "academic.versionActivated";
                case "deactivateVersion" -> "academic.versionDeactivated";
                case "archiveVersion" -> "academic.versionArchived";
                default -> "academic.versionUnarchived";
            };
            Web.flash(request, "success", Messages.get(messageKey, version.code()));
        }
        catch (AcademicException | IllegalStateException | IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                + "&versionId=" + versionId);
    }

    private void enroll(HttpServletRequest request, HttpServletResponse response,
                        long programId) throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "versionId", "studentId",
                "startDate", "endDate");
        Map<String, String> errors = Web.errors();
        long versionId = requiredVersionId(request);
        String action = "enroll";

        Long studentId = parseStudentId(form.get("studentId"), errors);
        LocalDate startDate = parseDate(form.get("startDate"), "startDate",
                errors, "academic.enterEnrollmentStart");
        LocalDate endDate = parseDate(form.get("endDate"), "endDate",
                errors, "academic.invalidEnrollmentEnd");
        if (startDate != null && endDate != null && endDate.isBefore(startDate))
        {
            errors.put("endDate", Messages.get("academic.enrollmentEndBeforeStart"));
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, programId, versionId, action, form, errors);
            return;
        }

        try
        {
            ProgramEnrollment enrollment = enrollmentService.enroll(
                    new EnrollStudentCommand(studentId, versionId, startDate, endDate));
            Web.flash(request, "success", Messages.get("academic.programStudentEnrolled",
                    studentName(enrollment.studentId())));
            Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                    + "&versionId=" + versionId);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, programId, versionId, action, form, errors);
        }
    }

    private void setCreditRange(HttpServletRequest request, HttpServletResponse response,
                                long programId) throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "versionId", "minCredits", "maxCredits");
        Map<String, String> errors = Web.errors();
        long versionId = requiredVersionId(request);
        String action = "setCreditRange";

        Integer minCredits = parseCredits(form.get("minCredits"), "minCredits",
                errors, "academic.enterMinCredits", true);
        Integer maxCredits = parseCredits(form.get("maxCredits"), "maxCredits",
                errors, "academic.invalidMaxCredits", false);
        if (minCredits != null && maxCredits != null && maxCredits < minCredits)
        {
            errors.put("maxCredits", Messages.get("academic.maxBelowMin"));
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, programId, versionId, action, form, errors);
            return;
        }

        try
        {
            curriculumService.setCreditRange(new SetProgramVersionCreditRangeCommand(
                    versionId, minCredits, maxCredits));
            Web.flash(request, "success", Messages.get("academic.creditRangeSaved"));
            Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                    + "&versionId=" + versionId);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, programId, versionId, action, form, errors);
        }
    }

    private void addModule(HttpServletRequest request, HttpServletResponse response,
                           long programId) throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "versionId", "courseId", "credits");
        Map<String, String> errors = Web.errors();
        long versionId = requiredVersionId(request);
        String action = "addModule";

        UUID courseId = parseCourseId(form.get("courseId"), errors);
        Integer credits = parseCredits(form.get("credits"), "credits",
                errors, "academic.enterModuleCredits", true);

        if (!errors.isEmpty())
        {
            renderError(request, response, programId, versionId, action, form, errors);
            return;
        }

        try
        {
            ProgramVersionModuleView module = curriculumService.addModule(
                    new AddProgramVersionModuleCommand(versionId, courseId, credits));
            Web.flash(request, "success",
                    Messages.get("academic.moduleAdded", module.courseTitle()));
            Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                    + "&versionId=" + versionId);
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, programId, versionId, action, form, errors);
        }
    }

    private void removeModule(HttpServletRequest request, HttpServletResponse response,
                              long programId) throws ServletException, IOException
    {
        long versionId = requiredVersionId(request);
        Map<String, String> errors = Web.errors();
        UUID courseId = parseCourseId(Web.param(request, "courseId"), errors);
        if (courseId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try
        {
            curriculumService.removeModule(versionId, courseId);
            Web.flash(request, "success", Messages.get("academic.moduleRemoved"));
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                + "&versionId=" + versionId);
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             long programId, Long versionId, String action,
                             Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        Map<String, String> versionForm = "createVersion".equals(action) ? form : Web.form();
        Map<String, String> versionErrors = "createVersion".equals(action) ? errors : Map.of();
        Map<String, String> creditForm = "setCreditRange".equals(action) ? form : Web.form();
        Map<String, String> creditErrors = "setCreditRange".equals(action) ? errors : Map.of();
        Map<String, String> moduleForm = "addModule".equals(action) ? form : Web.form();
        Map<String, String> moduleErrors = "addModule".equals(action) ? errors : Map.of();
        Map<String, String> enrollForm = "enroll".equals(action) ? form : Web.form();
        Map<String, String> enrollErrors = "enroll".equals(action) ? errors : Map.of();

        if ("enroll".equals(action) || "setCreditRange".equals(action)
                || "addModule".equals(action))
        {
            Long parsed = versionId;
            if (parsed == null)
            {
                parsed = parseLongQuietly(form.get("versionId"));
            }
            versionId = parsed;
        }

        render(request, response, programId, versionId,
                versionForm, versionErrors, creditForm, creditErrors,
                moduleForm, moduleErrors, enrollForm, enrollErrors,
                HttpServletResponse.SC_BAD_REQUEST);
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
                        long programId, Long versionId,
                        Map<String, String> versionForm, Map<String, String> versionErrors,
                        Map<String, String> creditForm, Map<String, String> creditErrors,
                        Map<String, String> moduleForm, Map<String, String> moduleErrors,
                        Map<String, String> enrollForm, Map<String, String> enrollErrors,
                        int status) throws ServletException, IOException
    {
        AcademicProgram program = programService.listAll().stream()
                .filter(candidate -> candidate.id() != null && candidate.id() == programId)
                .findFirst()
                .orElse(null);
        if (program == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        List<ProgramVersion> versions = programService.listVersions(programId).stream()
                .sorted(Comparator.comparing(ProgramVersion::code).reversed())
                .toList();
        Long selectedId = versionId;
        if (selectedId == null && !versions.isEmpty())
        {
            selectedId = versions.get(0).id();
        }
        final Long openVersionId = selectedId;
        ProgramVersion selectedVersion = openVersionId == null ? null
                : versions.stream().filter(version -> version.id().equals(openVersionId))
                        .findFirst().orElse(null);
        if (openVersionId != null && selectedVersion == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Map<Long, String> periodLabels = periodLabels();
        List<ProgramVersionRow> versionRows = versions.stream()
                .map(version -> new ProgramVersionRow(version.id(), version.code(),
                        version.status().name(), version.minCredits(), version.maxCredits(),
                        openVersionId != null && version.id().equals(openVersionId),
                        version.academicPeriodId() == null ? null
                                : periodLabels.get(version.academicPeriodId())))
                .toList();

        ProgramVersionRow selectedRow = versionRows.stream()
                .filter(ProgramVersionRow::isSelected).findFirst().orElse(null);
        List<ProgramVersionModuleView> storedModules = selectedVersion == null ? List.of()
                : curriculumService.listModules(selectedVersion.id());
        long totalCredits = selectedVersion == null ? 0
                : curriculumService.totalCredits(selectedVersion.id());
        List<ProgramModuleRow> moduleRows = storedModules.stream()
                .map(module -> new ProgramModuleRow(module.courseId(), module.courseCode(),
                        module.courseTitle(), module.credits(),
                        prerequisites(module.courseId())))
                .toList();
        Set<UUID> attached = new HashSet<>();
        for (ProgramVersionModuleView module : storedModules)
        {
            attached.add(module.courseId());
        }
        List<Option> courseOptions = courseService.list().stream()
                .filter(Course::active)
                .filter(course -> !attached.contains(course.id()))
                // The course code is generated by the server: name the course by its title (R1).
                .map(course -> Option.of(course.id().toString(), course.title()))
                .sorted(Comparator.comparing(Option::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<ProgramEnrollment> storedEnrollments = selectedVersion == null ? List.of()
                : enrollmentService.listByProgramVersion(selectedVersion.id());
        Map<Long, StudentProfile> profiles = new HashMap<>();
        for (StudentProfile profile : peopleService.listStudentsIncludingInactive())
        {
            profiles.putIfAbsent(profile.personId(), profile);
        }
        List<ProgramEnrollmentRow> enrollmentRows = storedEnrollments.stream()
                .map(enrollment -> {
                    Person person = peopleService.findById(enrollment.studentId()).orElse(null);
                    String name = person == null ? "—"
                            : person.lastName() + " " + person.firstName();
                    StudentProfile profile = profiles.get(enrollment.studentId());
                    String registration = profile == null ? "—" : profile.registrationNumber();
                    return new ProgramEnrollmentRow(enrollment.id(), name, registration,
                            enrollment.startDate(), enrollment.endDate(),
                            enrollment.status().name());
                })
                .toList();

        List<Option> studentOptions = peopleService.listStudents().stream()
                .map(profile -> {
                    Person person = peopleService.findById(profile.personId()).orElse(null);
                    String name = person == null ? String.valueOf(profile.personId())
                            : person.lastName() + " " + person.firstName();
                    return Option.of(String.valueOf(profile.personId()),
                            name + " — " + profile.registrationNumber());
                })
                .sorted(Comparator.comparing(Option::getLabel))
                .toList();

        ProgramDetailView view = new ProgramDetailView(programId, program.code(),
                program.name(), program.status() == AcademicProgramStatus.ACTIVE,
                versionRows, selectedRow, moduleRows, totalCredits,
                enrollmentRows, studentOptions, courseOptions,
                periodOptions(periodLabels, versionForm.get("periodId")),
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                versionForm, versionErrors, creditForm, creditErrors,
                moduleForm, moduleErrors, enrollForm, enrollErrors);

        response.setStatus(status);
        Views.render(request, response, view);
    }

    /** @return "2026-2027 · S1" style labels by period id, sorted as the periods are */
    private Map<Long, String> periodLabels()
    {
        Map<Long, String> labels = new LinkedHashMap<>();
        if (periodService == null)
        {
            return labels;
        }
        periodService.listAll().stream()
                .sorted(Comparator.comparing(AcademicPeriod::academicYear)
                        .thenComparing(AcademicPeriod::term))
                .forEach(period -> labels.put(period.id(), period.academicYear() + " · "
                        + PeriodRow.termLabel(period.type(), period.term(), period.label())));
        return labels;
    }

    private static List<Option> periodOptions(Map<Long, String> labels, String selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.choosePeriod"),
                selected == null || selected.isBlank()));
        labels.forEach((id, label) -> options.add(
                Option.of(String.valueOf(id), label, String.valueOf(id).equals(selected))));
        return options;
    }

    private long programId(HttpServletRequest request)
    {
        Long programId = parseLongQuietly(Web.param(request, "programId"));
        if (programId == null || programId <= 0)
        {
            throw new IllegalArgumentException("programId is required");
        }
        return programId;
    }

    private Long optionalVersionId(HttpServletRequest request)
    {
        String value = Web.param(request, "versionId");
        if (value.isBlank())
        {
            return null;
        }
        Long versionId = parseLongQuietly(value);
        if (versionId == null || versionId <= 0)
        {
            throw new IllegalArgumentException("versionId must be positive");
        }
        return versionId;
    }

    private long requiredVersionId(HttpServletRequest request)
    {
        Long versionId = parseLongQuietly(Web.param(request, "versionId"));
        if (versionId == null || versionId <= 0)
        {
            throw new IllegalArgumentException("versionId is required");
        }
        return versionId;
    }

    private Long parseStudentId(String value, Map<String, String> errors)
    {
        Long studentId = parseLongQuietly(value);
        if (studentId == null || studentId <= 0)
        {
            errors.put("studentId", Messages.get("academic.chooseStudent"));
            return null;
        }
        return studentId;
    }

    private LocalDate parseDate(String value, String field, Map<String, String> errors,
                                String messageKey)
    {
        if (value == null || value.isBlank())
        {
            if ("effectiveTo".equals(field) || "endDate".equals(field))
            {
                return null;
            }
            errors.put(field, Messages.get(messageKey));
            return null;
        }
        try
        {
            return LocalDate.parse(value);
        }
        catch (DateTimeParseException exception)
        {
            errors.put(field, Messages.get(messageKey));
            return null;
        }
    }

    private UUID parseCourseId(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("courseId", Messages.get("academic.chooseCourse"));
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("courseId", Messages.get("academic.chooseCourse"));
            return null;
        }
    }

    private Integer parseCredits(String value, String field, Map<String, String> errors,
                                 String messageKey, boolean required)
    {
        if (value == null || value.isBlank())
        {
            if (required)
            {
                errors.put(field, Messages.get(messageKey));
            }
            return null;
        }
        try
        {
            int credits = Integer.parseInt(value);
            if (credits < 0 || (required && credits == 0))
            {
                errors.put(field, Messages.get(messageKey));
                return null;
            }
            return credits;
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get(messageKey));
            return null;
        }
    }

    private Long parseLongQuietly(String value)
    {
        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            return null;
        }
    }

    private List<String> prerequisites(UUID courseId)
    {
        return prerequisiteService.listForCourse(courseId).stream()
                .map(prerequisite -> Messages.get("academic.prerequisiteWithGrade",
                        prerequisite.requiredCourseTitle(),
                        formatGrade(prerequisite.minimumGrade())))
                .toList();
    }

    private static String formatGrade(BigDecimal grade)
    {
        return grade.stripTrailingZeros().toPlainString();
    }

    private String studentName(long studentId)
    {
        Optional<Person> person = peopleService.findById(studentId);
        return person.map(value -> value.lastName() + " " + value.firstName())
                .orElse(String.valueOf(studentId));
    }
}
