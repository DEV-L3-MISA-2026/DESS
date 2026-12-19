package com.dess.platform.web;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.AcademicException;
import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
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
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.application.PageResult;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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
                "registrationNumber", "academicRank");
        Map<String, String> errors = Web.errors();

        String section = Web.param(request, "section");
        if ("teachers".equals(section))
        {
            handleTeacherPost(request, response, form, errors);
            return;
        }

        String action = Web.param(request, "action");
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

        try
        {
            CreateStudentCommand command = new CreateStudentCommand(
                    form.get("email"),
                    form.get("lastName"),
                    form.get("firstName"),
                    form.get("registrationNumber"));

            StudentProfile profile = peopleService.createStudent(command);

            Web.flash(request, "success", Messages.get("people.created",
                    form.get("firstName") + " " + form.get("lastName"),
                    profile.registrationNumber()));
            Web.redirect(request, response, LIST_PATH);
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
            PageResult<StudentProfile> result = peopleService.pageStudents(query,
                    includeInactive, page, PAGE_SIZE);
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
            // Only leaf groups are classes, so only they are offered for enrollment.
            groupOptions = allGroups.stream()
                    .filter(StudentGroup::active)
                    .filter(group -> !parents.contains(group.id()))
                    .map(group -> Option.of(group.id().toString(),
                            groupLabel(group, groupsById, periodLabels)))
                    .sorted(Comparator.comparing(Option::getLabel, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }

        PeopleView view = new PeopleView(studentRows, teacherRows, query,
                section, includeInactive,
                Web.canWrite(request, authorizationService, RoleCatalog.PEOPLE_WRITE),
                form, errors, studentGroups, groupOptions, page, PAGE_SIZE, totalItems);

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

    private void renderWithErrors(HttpServletRequest request, HttpServletResponse response,
                                  Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, form, errors);
    }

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
            TeacherProfile profile = peopleService.createTeacher(command);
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
}
