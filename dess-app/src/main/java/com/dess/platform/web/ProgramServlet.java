package com.dess.platform.web;

import com.dess.academic.application.CreateProgramVersionCommand;
import com.dess.academic.application.EnrollStudentCommand;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.AcademicProgramStatus;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.exception.AcademicException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ProgramDetailView;
import com.dess.platform.web.view.ProgramEnrollmentRow;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
    private static final String LIST_PATH = "/app/academic";

    @Inject
    private ProgramService programService;

    @Inject
    private ProgramEnrollmentService enrollmentService;

    @Inject
    private PeopleService peopleService;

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
                Web.form(), Map.of(), Web.form(), Map.of(), HttpServletResponse.SC_OK);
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
                case "activateVersion" -> changeVersionStatus(request, response, programId, true);
                case "archiveVersion" -> changeVersionStatus(request, response, programId, false);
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
        Map<String, String> form = Web.form(request, "code", "effectiveFrom", "effectiveTo");
        Map<String, String> errors = Web.errors();
        String action = "createVersion";

        if (form.get("code").isBlank())
        {
            errors.put("versionCode", Messages.get("academic.enterVersionCode"));
        }
        LocalDate effectiveFrom = parseDate(form.get("effectiveFrom"), "effectiveFrom",
                errors, "academic.enterEffectiveFrom");
        LocalDate effectiveTo = parseDate(form.get("effectiveTo"), "effectiveTo",
                errors, "academic.invalidEffectiveTo");

        if (!errors.isEmpty())
        {
            renderError(request, response, programId, null, action, form, errors);
            return;
        }

        try
        {
            ProgramVersion version = programService.createVersion(
                    new CreateProgramVersionCommand(programId, form.get("code"),
                            effectiveFrom, effectiveTo));
            Web.flash(request, "success",
                    Messages.get("academic.versionCreated", version.code()));
            Web.redirect(request, response, LIST_PATH + "/programs?programId=" + programId
                    + "&versionId=" + version.id());
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, programId, null, action, form, errors);
        }
    }

    private void changeVersionStatus(HttpServletRequest request, HttpServletResponse response,
                                     long programId, boolean activate)
            throws ServletException, IOException
    {
        long versionId = requiredVersionId(request);

        try
        {
            if (activate)
            {
                ProgramVersion version = programService.activateVersion(versionId);
                Web.flash(request, "success",
                        Messages.get("academic.versionActivated", version.code()));
            }
            else
            {
                ProgramVersion version = programService.archiveVersion(versionId);
                Web.flash(request, "success",
                        Messages.get("academic.versionArchived", version.code()));
            }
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
            Web.flash(request, "success", Messages.get("academic.studentEnrolled",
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

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             long programId, Long versionId, String action,
                             Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        Map<String, String> versionForm = "createVersion".equals(action) ? form : Web.form();
        Map<String, String> versionErrors = "createVersion".equals(action) ? errors : Map.of();
        Map<String, String> enrollForm = "enroll".equals(action) ? form : Web.form();
        Map<String, String> enrollErrors = "enroll".equals(action) ? errors : Map.of();

        if ("enroll".equals(action))
        {
            Long parsed = versionId;
            if (parsed == null)
            {
                parsed = parseLongQuietly(form.get("versionId"));
            }
            versionId = parsed;
        }

        render(request, response, programId, versionId,
                versionForm, versionErrors, enrollForm, enrollErrors,
                HttpServletResponse.SC_BAD_REQUEST);
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
                        long programId, Long versionId,
                        Map<String, String> versionForm, Map<String, String> versionErrors,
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
                .sorted(Comparator.comparing(ProgramVersion::effectiveFrom).reversed()
                        .thenComparing(ProgramVersion::code))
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

        List<ProgramVersionRow> versionRows = versions.stream()
                .map(version -> new ProgramVersionRow(version.id(), version.code(),
                        version.effectiveFrom(), version.effectiveTo(),
                        version.status().name(), version.minCredits(), version.maxCredits(),
                        openVersionId != null && version.id().equals(openVersionId)))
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
                versionRows, versionRows.stream()
                        .filter(ProgramVersionRow::isSelected).findFirst().orElse(null),
                enrollmentRows, studentOptions,
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                versionForm, versionErrors, enrollForm, enrollErrors);

        response.setStatus(status);
        Views.render(request, response, view);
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

    private String studentName(long studentId)
    {
        Optional<Person> person = peopleService.findById(studentId);
        return person.map(value -> value.lastName() + " " + value.firstName())
                .orElse(String.valueOf(studentId));
    }
}
