package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.UnitScopeService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.OutsideUnitScopeException;
import com.dess.institution.application.HierarchyService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.application.UpdateStudentCommand;
import com.dess.people.application.UpdateTeacherCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.DuplicateRegistrationNumberException;
import com.dess.people.exception.PeopleException;
import com.dess.people.exception.StudentValidationException;
import com.dess.people.exception.TeacherValidationException;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.PeopleView;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.PersonRow;
import com.dess.platform.web.view.TeacherRow;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.application.InvitationService;
import com.dess.security.application.SendMailService;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.application.PageResult;
import com.dess.shared.i18n.Messages;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Student list and creation form.
 *
 * <p>The table distinguishes the person record from a login account: a student does not
 * get an account here.</p>
 */
@WebServlet("/app/people")
public class PeopleServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/people";
    private static final int PAGE_SIZE = 25;
    /** Largest page the people service returns; a limited account reads its list in such pages. */
    private static final int SCAN_SIZE = 200;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private PeriodService periodService;

    @Inject
    private UnitScopeService unitScopeService;

    @Inject
    private HierarchyService hierarchyService;

    @Inject
    private InvitationService invitationService;

    @Inject
    private SendMailService sendMailService;

    /**
     * @brief Renders the people page after checking people:read and exposing flash messages, with an empty form.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.PEOPLE_READ))
        {
            return;
        }

        Web.exposeFlash(request);
        showPage(request, response, Web.form(), Map.of());
    }

    /**
     * @brief Handles people submissions after checking people:write: forbids out-of-scope actions for limited accounts, then routes teacher and student create, update, activation and enrollment actions, re-rendering with errors or flashing success and redirecting.
     * @param request HTTP request carrying section, action and form fields
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.PEOPLE_WRITE))
        {
            return;
        }

        Map<String, String> form = Web.form(request, "firstName", "lastName", "email",
                "registrationNumber", "academicRank", "groupId");
        String scope = scopeOf(request);
        Map<String, String> errors = Web.errors();

        String section = Web.param(request, "section");
        if ("teachers".equals(section))
        {
            // PPL-4: teachers belong to no unit, so only an account without a limit manages them.
            if (scope != null)
            {
                forbidOutsideScope(response);
                return;
            }
            handleTeacherPost(request, response, form, errors);
            return;
        }

        String action = Web.param(request, "action");
        if (scope != null && !studentActionInScope(request, action, scope))
        {
            forbidOutsideScope(response);
            return;
        }
        if ("enrollGroup".equals(action))
        {
            enrollGroup(request, response);
            return;
        }
        if ("update".equals(action))
        {
            updateStudent(request, response, form);
            return;
        }
        if ("deactivate".equals(action))
        {
            deactivateStudent(request, response);
            return;
        }
        if ("reactivate".equals(action))
        {
            reactivateStudent(request, response);
            return;
        }

        UUID scopedGroup = null;
        if (scope != null)
        {
            scopedGroup = parseGroup(form.get("groupId"));
            if (scopedGroup == null)
            {
                addRequiredErrors(form, errors);
                errors.put("groupId", Messages.get("people.scopeClassRequired"));
                renderWithErrors(request, response, form, errors);
                return;
            }
        }

        try
        {
            CreateStudentCommand command = new CreateStudentCommand(
                    form.get("email"),
                    form.get("lastName"),
                    form.get("firstName"),
                    form.get("registrationNumber"));

            if (scopedGroup == null)
            {
                peopleService.createStudent(command);
            }
            else
            {
                // PPL-4: a limited account creates the student straight into one of its classes.
                unitScopeService.createStudentInGroup(command, scopedGroup, scope);
            }

            invitePersonAccount(request, form.get("email"), RoleCatalog.STUDENT);

            Web.flash(request, "success", Messages.get("people.created",
                    form.get("firstName") + " " + form.get("lastName"),
                    form.get("registrationNumber").trim()));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (OutsideUnitScopeException exception)
        {
            errors.put("groupId", Messages.get("people.scopeClassOutside"));
            renderWithErrors(request, response, form, errors);
        }
        catch (AcademicException exception)
        {
            errors.put("groupId", ErrorMessages.of(exception));
            renderWithErrors(request, response, form, errors);
        }
        catch (DuplicateEmailException exception)
        {
            errors.put("email", Messages.get("people.duplicateEmail"));
            renderWithErrors(request, response, form, errors);
        }
        catch (DuplicateRegistrationNumberException exception)
        {
            errors.put("registrationNumber", Messages.get("people.duplicateRegistration"));
            renderWithErrors(request, response, form, errors);
        }
        catch (StudentValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
            renderWithErrors(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            addRequiredErrors(form, errors);
            errors.putIfAbsent("form", Messages.get("error.invalidInput"));
            renderWithErrors(request, response, form, errors);
        }
        catch (PeopleException exception)
        {
            errors.put("form", Messages.get("error.invalidInput"));
            renderWithErrors(request, response, form, errors);
        }
    }

    /**
     * @brief Renders the paged students section (filtered to the account's unit when limited) or the teachers section, with group labels and enrollment options, through Views.render.
     * @param request HTTP request carrying query, section, includeInactive and page parameters
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param form form values to redisplay after an error
     * @param errors field errors to display
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        String query = Web.param(request, "q");
        String section = Web.param(request, "section");
        if (!"teachers".equals(section)) section = "students";
        boolean includeInactive = "true".equalsIgnoreCase(Web.param(request, "includeInactive"));
        int page = pageNumber(request);

        List<PersonRow> studentRows = List.of();
        List<TeacherRow> teacherRows = List.of();
        Map<Long, String> studentGroups = new HashMap<>();
        List<Option> groupOptions = List.of();
        long totalItems;

        String scope = scopeOf(request);

        if ("teachers".equals(section))
        {
            PageResult<TeacherProfile> result = peopleService.pageTeachers(query,
                    includeInactive, page, PAGE_SIZE);
            teacherRows = result.items().stream()
                    .flatMap(teacher -> peopleService.findById(teacher.personId()).stream()
                            .map(person -> new TeacherRow(teacher.personId(), person.firstName(),
                                    person.lastName(), person.email(), teacher.academicRank(),
                                    person.active())))
                    .toList();
            totalItems = result.totalItems();
        }
        else
        {
            PageResult<StudentProfile> result = scope == null
                    ? peopleService.pageStudents(query, includeInactive, page, PAGE_SIZE)
                    : scopedStudentPage(query, includeInactive, page, scope);
            studentRows = result.items().stream()
                    .flatMap(student -> peopleService.findById(student.personId()).stream()
                            .map(person -> new PersonRow(student.personId(),
                                    (person.firstName() + " " + person.lastName()).trim(),
                                    person.email(), student.registrationNumber(),
                                    person.active())))
                    .toList();
            totalItems = result.totalItems();

            List<StudentGroup> allGroups = studentGroupService.listAll();
            Map<UUID, StudentGroup> groupsById = new HashMap<>();
            allGroups.forEach(group -> groupsById.put(group.id(), group));
            for (StudentProfile student : result.items())
            {
                // The class of a student is the leaf group of the enrollment (DEC-3, PPL-2),
                // shown by name with its parents, never by code (rule R1).
                String classes = groupEnrollmentService.listByStudent(student.personId()).stream()
                        .map(GroupEnrollment::groupId)
                        .map(groupsById::get)
                        .filter(Objects::nonNull)
                        .map(group -> groupPath(group, groupsById))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .collect(Collectors.joining(", "));
                if (!classes.isEmpty())
                {
                    studentGroups.put(student.personId(), classes);
                }
            }
            Map<Long, String> periodLabels = periodLabels();
            Set<UUID> parents = allGroups.stream()
                    .map(StudentGroup::parentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            // Only leaf groups are classes, so only they are offered for enrollment. A limited
            // account (PPL-4) is offered only the classes of its unit.
            groupOptions = allGroups.stream()
                    .filter(StudentGroup::active)
                    .filter(group -> !parents.contains(group.id()))
                    .filter(group -> scope == null
                            || unitScopeService.unitInScope(group.owningUnitId(), scope))
                    .map(group -> Option.of(group.id().toString(),
                            groupLabel(group, groupsById, periodLabels)))
                    .sorted(Comparator.comparing(Option::getLabel, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }

        boolean canWrite = Web.canWrite(request, authorizationService, RoleCatalog.PEOPLE_WRITE)
                && (scope == null || !"teachers".equals(section));
        PeopleView view = new PeopleView(studentRows, teacherRows, query,
                section, includeInactive, canWrite,
                form, errors, studentGroups, groupOptions, page, PAGE_SIZE, totalItems);
        if (scope != null)
        {
            view.limitedTo(unitName(scope));
        }

        Views.render(request, response, view);
    }

    /**
     * @return "2026-2027 · S1" style labels by period id; empty when periods cannot be read
     */
    private Map<Long, String> periodLabels()
    {
        Map<Long, String> labels = new HashMap<>();
        if (periodService == null)
        {
            return labels;
        }
        for (AcademicPeriod period : periodService.listAll())
        {
            labels.put(period.id(), period.academicYear() + " "
                    + PeriodRow.termLabel(period.type(), period.term(), period.label()));
        }
        return labels;
    }

    /**
     * @return the group name, followed by its period so two groups with the same name in
     *         different periods stay apart
     */
    private static String groupLabel(StudentGroup group, Map<UUID, StudentGroup> groupsById,
                                     Map<Long, String> periodLabels)
    {
        String period = periodLabels.get(group.academicPeriodId());
        String path = groupPath(group, groupsById);
        return period == null ? path : path + " · " + period;
    }

    /**
     * @return the group name after its parents, such as "A › A2 › A21"
     */
    static String groupPath(StudentGroup group, Map<UUID, StudentGroup> groupsById)
    {
        List<String> names = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        StudentGroup current = group;
        while (current != null && seen.add(current.id()))
        {
            names.add(0, current.name());
            current = current.parentId() == null ? null : groupsById.get(current.parentId());
        }
        return String.join(" › ", names);
    }

    /**
     * @brief Reads the requested page number, clamped to the range 1 to 100000 and defaulting to 1 when unreadable.
     * @param request HTTP request carrying parameters and session
     * @return the requested page number
     */
    private static int pageNumber(HttpServletRequest request)
    {
        try
        {
            int page = Integer.parseInt(Web.param(request, "p"));
            return page < 1 ? 1 : Math.min(page, 100_000);
        }
        catch (NumberFormatException exception)
        {
            return 1;
        }
    }

    /**
     * @brief Enrolls a student in a group for the group's academic period after checking academic:write; flashes the outcome and redirects to the students section.
     * @param request HTTP request carrying studentId and groupId
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void enrollGroup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ACADEMIC_WRITE))
        {
            return;
        }

        try
        {
            long studentId = Long.parseLong(Web.param(request, "studentId"));
            UUID groupId = UUID.fromString(Web.param(request, "groupId"));
            StudentGroup group = studentGroupService.findById(groupId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "student group not found: " + groupId));

            groupEnrollmentService.enroll(studentId, groupId, group.academicPeriodId());
            Web.flash(request, "success",
                    Messages.get("people.groupEnrolled", group.name()));
        }
        catch (AcademicException | IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH + "?section=students");
    }

    /**
     * @return the unit the signed-in account is limited to (PPL-4), or null for the whole
     *         institution
     */
    private static String scopeOf(HttpServletRequest request)
    {
        SessionUser user = Web.currentUser(request);
        return user == null ? null : user.getScopeUnitId();
    }

    /**
     * A limited account sees only the students of its unit. The database pages the whole
     * list, so the filter runs here on the matching students, read 200 at a time.
     */
    private PageResult<StudentProfile> scopedStudentPage(String query, boolean includeInactive,
                                                         int page, String scope)
    {
        Set<Long> allowed = unitScopeService.studentsInScope(scope);
        List<StudentProfile> matches = new ArrayList<>();
        int chunk = 1;
        PageResult<StudentProfile> result;
        do
        {
            result = peopleService.pageStudents(query, includeInactive, chunk++, SCAN_SIZE);
            result.items().stream()
                    .filter(student -> allowed.contains(student.personId()))
                    .forEach(matches::add);
        }
        while ((long) (chunk - 1) * SCAN_SIZE < result.totalItems());
        return PageResult.of(matches, page, PAGE_SIZE);
    }

    /**
     * Checks that a student action of a limited account stays inside its unit: the student,
     * and for an enrollment the group too. A malformed value is left to the action, which
     * refuses it with its usual message.
     */
    private boolean studentActionInScope(HttpServletRequest request, String action, String scope)
    {
        try
        {
            return switch (action)
            {
                case "enrollGroup" -> unitScopeService.studentInScope(
                        Long.parseLong(Web.param(request, "studentId")), scope)
                        && unitScopeService.groupInScope(
                        UUID.fromString(Web.param(request, "groupId")), scope);
                case "update", "deactivate", "reactivate" -> unitScopeService.studentInScope(
                        Long.parseLong(Web.param(request, "id")), scope);
                default -> true;
            };
        }
        catch (IllegalArgumentException exception)
        {
            return true;
        }
    }

    /**
     * @brief Sends a 403 error telling a limited account that the action is outside its unit.
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private static void forbidOutsideScope(HttpServletResponse response) throws IOException
    {
        response.sendError(HttpServletResponse.SC_FORBIDDEN, Messages.get("people.scopeForbidden"));
    }

    /**
     * @brief Parses a group UUID from trimmed text, returning null for a blank or malformed value.
     * @param value raw group identifier text
     * @return the parsed UUID, or null
     */
    private static UUID parseGroup(String value)
    {
        try
        {
            return value == null || value.isBlank() ? null : UUID.fromString(value.trim());
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @return the unit name, or its identifier when the configuration no longer has it
     */
    private String unitName(String unitId)
    {
        try
        {
            return hierarchyService.getById(unitId).map(unit -> unit.name()).orElse(unitId);
        }
        catch (RuntimeException exception)
        {
            return unitId;
        }
    }

    /**
     * @brief Sets status 400 and re-renders the people page with the submitted form preserved and its errors shown.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param form submitted form values to preserve
     * @param errors field errors to display
     */
    private void renderWithErrors(HttpServletRequest request, HttpServletResponse response,
                                  Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, form, errors);
    }

    /**
     * @brief Adds a required-field error for each blank first name, last name, email and registration number in the form.
     * @param form submitted student form fields
     * @param errors mutable field-error map to fill
     */
    private static void addRequiredErrors(Map<String, String> form, Map<String, String> errors)
    {
        if (form.get("firstName").isBlank())
        {
            errors.put("firstName", Messages.get("people.enterFirstName"));
        }
        if (form.get("lastName").isBlank())
        {
            errors.put("lastName", Messages.get("people.enterLastName"));
        }
        if (form.get("email").isBlank())
        {
            errors.put("email", Messages.get("people.enterEmail"));
        }
        if (form.get("registrationNumber").isBlank())
        {
            errors.put("registrationNumber", Messages.get("people.enterRegistration"));
        }
    }

    /**
     * @brief Updates a student from the form; flashes success and redirects on success, or re-renders the page with field errors on validation or duplicate-email failure.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param form submitted student fields
     */
    private void updateStudent(HttpServletRequest request, HttpServletResponse response,
                               Map<String, String> form)
            throws ServletException, IOException
    {
        Map<String, String> errors = Web.errors();
        long id;
        try
        {
            id = Long.parseLong(Web.param(request, "id"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("form", Messages.get("people.invalidRecord"));
            renderWithErrors(request, response, form, errors);
            return;
        }

        try
        {
            Person person = peopleService.updateStudent(id,
                    new UpdateStudentCommand(form.get("email"), form.get("lastName"),
                            form.get("firstName")));
            Web.flash(request, "success", Messages.get("people.updated",
                    person.firstName() + " " + person.lastName()));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (StudentValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
            renderWithErrors(request, response, form, errors);
        }
        catch (DuplicateEmailException exception)
        {
            errors.put("email", Messages.get("people.duplicateEmail"));
            renderWithErrors(request, response, form, errors);
        }
        catch (PeopleException exception)
        {
            errors.put("form", Messages.get("error.invalidInput"));
            renderWithErrors(request, response, form, errors);
        }
    }

    /**
     * @brief Deactivates the student named by the id parameter; flashes success and redirects, or re-renders the page with an error for a malformed id or service failure.
     * @param request HTTP request carrying the student id
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void deactivateStudent(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        try
        {
            long id = Long.parseLong(Web.param(request, "id"));
            peopleService.deactivateStudent(id);
            Web.flash(request, "success", Messages.get("people.deactivated"));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (NumberFormatException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", Messages.get("people.invalidRecord"));
            renderWithErrors(request, response, Web.form(), errors);
        }
        catch (PeopleException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", Messages.get("error.invalidInput"));
            renderWithErrors(request, response, Web.form(), errors);
        }
    }

    /**
     * @brief Reactivates the student named by the id parameter; flashes success and redirects, or re-renders the page with an error for a malformed id or service failure.
     * @param request HTTP request carrying the student id
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void reactivateStudent(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        try
        {
            long id = Long.parseLong(Web.param(request, "id"));
            peopleService.reactivateStudent(id);
            Web.flash(request, "success", Messages.get("people.reactivated"));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (NumberFormatException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", Messages.get("people.invalidRecord"));
            renderWithErrors(request, response, Web.form(), errors);
        }
        catch (PeopleException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, Web.form(), errors);
        }
    }

    /**
     * @brief Routes a teacher-section submission to update, deactivation or reactivation, or creates the teacher and invites their professor account; flashes success and redirects, or re-renders with errors.
     * @param request HTTP request carrying the action and teacher fields
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param form submitted teacher form fields
     * @param errors mutable field-error map to fill
     */
    private void handleTeacherPost(HttpServletRequest request, HttpServletResponse response,
                                   Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        String action = Web.param(request, "action");
        if ("update".equals(action))
        {
            updateTeacher(request, response, form);
            return;
        }
        if ("deactivate".equals(action))
        {
            deactivateTeacher(request, response);
            return;
        }
        if ("reactivate".equals(action))
        {
            reactivateTeacher(request, response);
            return;
        }

        try
        {
            CreateTeacherCommand command = new CreateTeacherCommand(
                    form.get("email"), form.get("lastName"), form.get("firstName"),
                    form.get("academicRank"));
            peopleService.createTeacher(command);
            invitePersonAccount(request, form.get("email"), RoleCatalog.PROFESSOR);
            Web.flash(request, "success", Messages.get("people.teacherCreated",
                    form.get("firstName") + " " + form.get("lastName")));
            Web.redirect(request, response, LIST_PATH + "?section=teachers");
        }
        catch (DuplicateEmailException exception)
        {
            errors.put("email", Messages.get("people.duplicateEmail"));
            renderWithErrors(request, response, form, errors);
        }
        catch (TeacherValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
            renderWithErrors(request, response, form, errors);
        }
        catch (PeopleException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, form, errors);
        }
    }

    /**
     * @brief Updates a teacher from the form; flashes success and redirects to the teachers section, or re-renders the page with field errors on failure.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param form submitted teacher fields
     */
    private void updateTeacher(HttpServletRequest request, HttpServletResponse response,
                               Map<String, String> form)
            throws ServletException, IOException
    {
        Map<String, String> errors = Web.errors();
        long id;
        try
        {
            id = Long.parseLong(Web.param(request, "id"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("form", Messages.get("people.invalidTeacherRecord"));
            renderWithErrors(request, response, form, errors);
            return;
        }

        try
        {
            Person person = peopleService.updateTeacher(id,
                    new UpdateTeacherCommand(form.get("email"), form.get("lastName"),
                            form.get("firstName"), form.get("academicRank")));
            Web.flash(request, "success", Messages.get("people.teacherUpdated",
                    person.firstName() + " " + person.lastName()));
            Web.redirect(request, response, LIST_PATH + "?section=teachers");
        }
        catch (TeacherValidationException exception)
        {
            errors.putAll(exception.getFieldErrors());
            renderWithErrors(request, response, form, errors);
        }
        catch (DuplicateEmailException exception)
        {
            errors.put("email", Messages.get("people.duplicateEmail"));
            renderWithErrors(request, response, form, errors);
        }
        catch (PeopleException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, form, errors);
        }
    }

    /**
     * @brief Deactivates the teacher named by the id parameter; flashes success and redirects to the teachers section, or re-renders the page with an error.
     * @param request HTTP request carrying the teacher id
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void deactivateTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        try
        {
            long id = Long.parseLong(Web.param(request, "id"));
            peopleService.deactivateTeacher(id);
            Web.flash(request, "success", Messages.get("people.teacherDeactivated"));
            Web.redirect(request, response, LIST_PATH + "?section=teachers");
        }
        catch (NumberFormatException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", Messages.get("people.invalidTeacherRecord"));
            renderWithErrors(request, response, Web.form(), errors);
        }
        catch (PeopleException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, Web.form(), errors);
        }
    }

    /**
     * @brief Reactivates the teacher named by the id parameter; flashes success and redirects to the teachers section, or re-renders the page with an error.
     * @param request HTTP request carrying the teacher id
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void reactivateTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        try
        {
            long id = Long.parseLong(Web.param(request, "id"));
            peopleService.reactivateTeacher(id);
            Web.flash(request, "success", Messages.get("people.teacherReactivated"));
            Web.redirect(request, response, LIST_PATH + "?section=teachers");
        }
        catch (NumberFormatException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", Messages.get("people.invalidTeacherRecord"));
            renderWithErrors(request, response, Web.form(), errors);
        }
        catch (PeopleException exception)
        {
            Map<String, String> errors = Web.errors();
            errors.put("form", ErrorMessages.of(exception));
            renderWithErrors(request, response, Web.form(), errors);
        }
    }

    /**
     * @brief Best-effort invitation of a person's login account: creates the invitation and emails its join link, flashing a warning on failure and doing nothing when the invitation or mail service is unavailable.
     * @param request HTTP request providing the inviting user and join URL basis
     * @param email invited email address
     * @param roleCode role code granted to the new account
     */
    private void invitePersonAccount(HttpServletRequest request, String email, String roleCode)
    {
        if (invitationService == null || sendMailService == null)
        {
            return;
        }

        try
        {
            AccountInvitation invitation = invitationService.invite(
                    email,
                    roleCode,
                    Web.currentUser(request).getUsername());

            String scheme = request.getScheme();
            int port = request.getServerPort();
            boolean defaultPort = ("http".equals(scheme) && port == 80)
                    || ("https".equals(scheme) && port == 443);
            String authority = request.getServerName()
                    + (defaultPort ? "" : ":" + port);
            String link = scheme + "://" + authority
                    + request.getContextPath() + "/join?token=" + invitation.token();

            EmailMessage message = new EmailMessage(
                    invitation.email(),
                    Messages.get("security.inviteMailSubject"),
                    Messages.get("security.inviteMailBody", link));

            if (!sendMailService.sendEmail(message))
            {
                Web.flash(request, "warning", Messages.get("security.mailFailed"));
            }
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "warning", exception.getMessage());
        }
    }
}
