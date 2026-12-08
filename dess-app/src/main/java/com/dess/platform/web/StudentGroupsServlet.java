package com.dess.platform.web;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.EnrollmentNotFoundException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.platform.web.view.GroupMemberRow;
import com.dess.platform.web.view.GroupRow;
import com.dess.platform.web.view.GroupsView;
import com.dess.platform.web.view.GroupMembersView;
import com.dess.platform.web.view.PageView;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Student groups and group membership page.
 *
 * <p>Lists student groups with creation and enrollment. Teachers may read only.</p>
 */
@WebServlet("/app/academic/groups")
public class StudentGroupsServlet extends HttpServlet
{
    @Inject
    private StudentGroupService groupService;

    @Inject
    private GroupEnrollmentService enrollmentService;

    @Inject
    private PeriodService periodService;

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
        String action = Web.param(request, "action");

        if ("members".equals(action))
        {
            renderMembers(request, response);
        }
        else
        {
            renderGroups(request, response);
        }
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
            case "createGroup" -> createGroup(request, response);
            case "enroll" -> enroll(request, response);
            case "leave" -> leave(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Unknown action.");
        }
    }

    private void renderGroups(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        List<GroupRow> groups = loadGroups();
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        GroupsView view = new GroupsView(
                groups,
                canWrite,
                Web.form(), Web.errors(),
                Web.form(), Web.errors(),
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    private void renderMembers(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID groupId = Web.parseUuid(Web.param(request, "groupId"), "group",
                Web.errors(), "groupId");
        long periodId;
        try
        {
            periodId = Long.parseLong(Web.param(request, "periodId"));
        }
        catch (NumberFormatException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid period.");
            return;
        }

        if (groupId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing group id.");
            return;
        }

        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        List<GroupMemberRow> members = enrollmentService.listByGroupAndPeriod(groupId, periodId)
                .stream()
                .map(enrollment -> new GroupMemberRow(
                        enrollment.id(), enrollment.studentId(),
                        enrollment.enrolledAt(), enrollment.leftAt(),
                        enrollment.isCurrent()))
                .toList();

        GroupMembersView view = new GroupMembersView(
                groupId, periodId, members, canWrite,
                Web.form(), Web.errors(),
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    private void createGroup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "code", "name", "owningUnitId", "periodId");
        Map<String, String> errors = Web.errors();

        long periodId;
        try
        {
            periodId = Long.parseLong(form.get("periodId"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("periodId", "Choose a period.");
            renderError(request, response, "group", form, errors);
            return;
        }

        try
        {
            StudentGroup group = groupService.create(
                    form.get("code"), form.get("name"), form.get("owningUnitId"), periodId);
            Web.flash(request, "success", "Group " + group.code() + " was created.");
            Web.redirect(request, response, "/app/academic/groups");
        }
        catch (DuplicateStudentGroupException exception)
        {
            errors.put("groupCode", "This group code already exists in this period.");
            renderError(request, response, "group", form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            if (form.get("code").isBlank())
            {
                errors.put("groupCode", "Enter a group code.");
            }
            if (form.get("name").isBlank())
            {
                errors.put("groupName", "Enter a group name.");
            }
            if (form.get("owningUnitId").isBlank())
            {
                errors.put("owningUnitId", "Enter an owning unit id.");
            }
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderError(request, response, "group", form, errors);
        }
    }

    private void enroll(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "studentId", "groupId", "periodId");
        Map<String, String> errors = Web.errors();

        long studentId;
        long periodId;
        UUID groupId;
        try
        {
            studentId = Long.parseLong(form.get("studentId"));
            periodId = Long.parseLong(form.get("periodId"));
            groupId = UUID.fromString(form.get("groupId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", "Invalid student id, group id or period.");
            renderError(request, response, "enroll", form, errors);
            return;
        }

        try
        {
            enrollmentService.enroll(studentId, groupId, periodId);
            Web.flash(request, "success", "Student enrolled in the group.");
            Web.redirect(request, response, "/app/academic/groups?action=members&groupId="
                    + groupId + "&periodId=" + periodId);
        }
        catch (InvalidEnrollmentException | DuplicateEnrollmentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, "enroll", form, errors);
        }
    }

    private void leave(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "enrollmentId", "groupId", "periodId");
        Map<String, String> errors = Web.errors();

        UUID enrollmentId;
        UUID groupId;
        long periodId;
        try
        {
            enrollmentId = UUID.fromString(form.get("enrollmentId"));
            groupId = UUID.fromString(form.get("groupId"));
            periodId = Long.parseLong(form.get("periodId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", "Invalid enrollment id, group id or period.");
            renderError(request, response, "leave", form, errors);
            return;
        }

        try
        {
            enrollmentService.leave(enrollmentId);
            Web.flash(request, "success", "Student left the group.");
        }
        catch (Exception exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, "leave", form, errors);
            return;
        }
        Web.redirect(request, response, "/app/academic/groups?action=members&groupId="
                + groupId + "&periodId=" + periodId);
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             String formName, Map<String, String> form,
                             Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        Map<String, String> empty = Map.of();
        Map<String, String> groupForm = "group".equals(formName) ? form : empty;
        Map<String, String> groupErrors = "group".equals(formName) ? errors : empty;
        Map<String, String> enrollForm = "enroll".equals(formName) ? form : empty;
        Map<String, String> enrollErrors = "enroll".equals(formName) ? errors : empty;
        Map<String, String> leaveForm = "leave".equals(formName) ? form : empty;
        Map<String, String> leaveErrors = "leave".equals(formName) ? errors : empty;

        List<GroupRow> groups = loadGroups();
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        GroupsView view = new GroupsView(
                groups, canWrite,
                groupForm, groupErrors,
                enrollForm, enrollErrors,
                leaveForm, leaveErrors
        );

        Views.render(request, response, view);
    }

    private List<GroupRow> loadGroups()
    {
        List<GroupRow> rows = new ArrayList<>();
        for (AcademicPeriod period : periodService.listAll())
        {
            for (StudentGroup group : groupService.listByPeriod(period.id()))
            {
                rows.add(new GroupRow(
                        group.id(),
                        group.code(),
                        group.name(),
                        group.owningUnitId(),
                        group.academicPeriodId(),
                        group.active()
                ));
            }
        }
        return rows;
    }
}
