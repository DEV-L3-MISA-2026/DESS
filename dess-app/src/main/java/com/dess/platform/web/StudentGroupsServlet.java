package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.CreateCourseOfferingCommand;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingAssignment;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.exception.DuplicateStudentGroupException;
import com.dess.academic.exception.DuplicateStudentGroupNameException;
import com.dess.academic.exception.GroupUnitNotLastEntityException;
import com.dess.academic.exception.InvalidParentGroupException;
import com.dess.academic.exception.InvalidEnrollmentException;
import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.GroupMemberRow;
import com.dess.platform.web.view.GroupOfferTeacherRow;
import com.dess.platform.web.view.GroupOfferingRow;
import com.dess.platform.web.view.GroupOffersView;
import com.dess.platform.web.view.GroupRow;
import com.dess.platform.web.view.GroupsView;
import com.dess.platform.web.view.GroupMembersView;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.PeriodRow;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Student groups and group membership page.
 *
 * <p>Lists student groups with creation and enrollment. Teachers may read only.</p>
 *
 * <p>The {@code offers} action shows the academic view of one group: the
 * courses offered to it and the teachers assigned to each offering.</p>
 */
@WebServlet("/app/academic/groups")
public class StudentGroupsServlet extends HttpServlet
{
    /** DOM id of the student search input on the members page. */
    static final String STUDENT_FIELD_ID = "studentId-input";

    private static final String PATH = "/app/academic/groups";

    @Inject
    private StudentGroupService groupService;

    @Inject
    private GroupEnrollmentService enrollmentService;

    @Inject
    private PeriodService periodService;

    @Inject
    private CourseService courseService;

    @Inject
    private CourseOfferingService offeringService;

    @Inject
    private TeachingAssignmentService assignmentService;

    @Inject
    private TeachingSessionService sessionService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private InstitutionService institutionService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET on the groups page after the academic read check, rendering the groups list, members or offers view by action.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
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
        String action = Web.param(request, "action");

        switch (action)
        {
            case "members" -> renderMembers(request, response);
            case "offers" -> renderOffers(request, response, Web.form(), Web.errors(),
                    Web.form(), Web.errors());
            default -> renderGroups(request, response);
        }
    }

    /**
     * @brief Handles POST on the groups page after the academic write check, dispatching the requested action.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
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
            case "createGroup" -> createGroup(request, response);
            case "enroll" -> enroll(request, response);
            case "leave" -> leave(request, response);
            case "createOffering" -> createOffering(request, response);
            case "assignTeacher" -> assignTeacher(request, response);
            case "removeTeacher" -> removeTeacher(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.unknownAction"));
        }
    }

    /**
     * @brief Renders the groups list view with owning unit, period and parent group options.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderGroups(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        List<GroupRow> groups = loadGroups();
        List<Option> owningUnits = owningUnitOptions(null, true);
        List<Option> periods = periodOptions(periodService.listAll(), 0);
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        request.setAttribute("owningUnits", owningUnits);
        request.setAttribute("periods", periods);

        GroupsView view = new GroupsView(
                groups,
                owningUnits,
                periods,
                parentGroupOptions(null),
                canWrite,
                Web.form(), Web.errors(),
                Web.form(), Web.errors(),
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    /**
     * @brief Renders the members view of one group and period, or a 400 error when an id is missing or invalid.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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

        Map<Long, String> studentLabels = studentLabels();
        List<GroupMemberRow> members = memberRows(groupId, periodId, studentLabels);

        GroupMembersView view = new GroupMembersView(
                groupId, periodId, members, "", canWrite,
                Web.form(), Web.errors(),
                Web.form(), Web.errors()
        );
        blockEnrollmentOfParentGroup(view, groupId);

        Views.render(request, response, view);
    }

    /**
     * Renders the academic view of one group.
     *
     * <p>The selected group fixes the period. The form still posts the period so
     * the page can come back to the same selection after an error, but the group
     * is the source of truth.</p>
     */
    private void renderOffers(HttpServletRequest request, HttpServletResponse response,
                              Map<String, String> offeringForm,
                              Map<String, String> offeringErrors,
                              Map<String, String> assignmentForm,
                              Map<String, String> assignmentErrors)
            throws ServletException, IOException
    {
        UUID groupId = parseOptionalUuid(request, response, "groupId");
        if (groupId == null && !Web.param(request, "groupId").isBlank())
        {
            return;
        }

        long requestedPeriodId = parseOptionalLong(request, response, "periodId");
        if (requestedPeriodId < 0)
        {
            return;
        }

        StudentGroup group = null;

        if (groupId != null)
        {
            group = groupService.findById(groupId).orElse(null);
            if (group == null)
            {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Group not found.");
                return;
            }
        }

        long periodId = group == null ? requestedPeriodId : group.academicPeriodId();
        List<AcademicPeriod> periods = periodService.listAll();
        String periodLabel = periods.stream()
                .filter(period -> period.id() == periodId)
                .findFirst()
                .map(period -> period.academicYear() + " · "
                        + PeriodRow.termLabel(period.type(), period.term(), period.label()))
                .orElse("");

        List<StudentGroup> groups = periodId > 0
                ? groupService.listByPeriod(periodId)
                : groupService.listAll();

        List<Option> periodOptions = periodOptions(periods, periodId);
        List<Option> groupOptions = groupOptions(groups, periods, groupId);
        List<Course> courses = courseService.list();
        List<Option> courseOptions = courseOptions(courses,
                offeringForm.get("courseId"));

        List<GroupOfferingRow> offerings = new ArrayList<>();
        List<Option> offeringOptions = new ArrayList<>();
        Map<Long, TeacherProfile> teacherProfiles = teacherProfiles();
        Map<UUID, Course> courseCache = new HashMap<>();

        if (group != null)
        {
            for (CourseOffering offering : offeringService.findByPeriod(periodId))
            {
                if (!offering.groupIds().contains(group.id()))
                {
                    continue;
                }

                Course course = courseCache.computeIfAbsent(offering.courseId(),
                        courseService::get);
                List<GroupOfferTeacherRow> teachers = assignmentService
                        .findByOffering(offering.id())
                        .stream()
                        .map(assignment -> teacherRow(assignment, teacherProfiles))
                        .toList();
                int sessionCount = sessionService.findByOffering(offering.id()).size();

                offerings.add(new GroupOfferingRow(offering.id(), course.code(),
                        course.title(), teachers, sessionCount));
                if (teachers.isEmpty())
                {
                    offeringOptions.add(Option.of(offering.id().toString(),
                            course.code() + " — " + course.title(),
                            offering.id().toString().equals(assignmentForm.get("offeringId"))));
                }
            }
        }

        String selectedTeacher = offeringForm.get("teacherId") != null
                ? offeringForm.get("teacherId") : assignmentForm.get("teacherId");
        List<Option> teacherOptions = teacherOptions(teacherProfiles, selectedTeacher);

        GroupOffersView view = new GroupOffersView(
                group == null ? null : group.id(),
                group == null ? "" : group.code(),
                group == null ? "" : group.name(),
                periodId, periodLabel, offerings,
                periodOptions, groupOptions, courseOptions, offeringOptions, teacherOptions,
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                offeringForm, offeringErrors, assignmentForm, assignmentErrors);

        Views.render(request, response, view);
    }

    /**
     * @brief Creates a group from the validated form, flashing success and redirecting, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void createGroup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "name", "owningUnitId", "periodId",
                "parentId");
        Map<String, String> errors = Web.errors();

        UUID parentId = null;
        if (!form.get("parentId").isBlank())
        {
            try
            {
                parentId = UUID.fromString(form.get("parentId"));
            }
            catch (IllegalArgumentException exception)
            {
                errors.put("parentId", Messages.get("academic.parentGroupNotFound"));
            }
        }

        if (form.get("name").isBlank())
        {
            errors.put("groupName", Messages.get("academic.enterGroupName"));
        }
        else if (form.get("name").trim().length() > StudentGroup.NAME_MAX_LENGTH)
        {
            errors.put("groupName", Messages.get("academic.groupNameTooLong", StudentGroup.NAME_MAX_LENGTH));
        }
        if (form.get("owningUnitId").isBlank())
        {
            errors.put("owningUnitId", Messages.get("academic.enterOwningUnit"));
        }

        long periodId = 0;
        try
        {
            periodId = Long.parseLong(form.get("periodId"));
            if (periodId <= 0)
            {
                errors.put("periodId", Messages.get("academic.choosePeriod"));
            }
        }
        catch (NumberFormatException exception)
        {
            errors.put("periodId", Messages.get("academic.choosePeriod"));
        }

        if (!errors.isEmpty())
        {
            renderGroupError(request, response, form, errors);
            return;
        }

        String generatedCode = generateGroupCode(form.get("name"), periodId);

        try
        {
            StudentGroup group = groupService.create(
                    generatedCode, form.get("name"), form.get("owningUnitId"), periodId, parentId);
            Web.flash(request, "success", Messages.get("academic.groupCreated", group.name()));
            Web.redirect(request, response, PATH + "#groups");
        }
        catch (DuplicateStudentGroupNameException exception)
        {
            errors.put("groupName", Messages.get("academic.duplicateGroupName"));
            renderGroupError(request, response, form, errors);
        }
        catch (DuplicateStudentGroupException exception)
        {
            errors.put("form", Messages.get("academic.duplicateGroup"));
            renderGroupError(request, response, form, errors);
        }
        catch (GroupUnitNotLastEntityException exception)
        {
            errors.put("owningUnitId", Messages.get("academic.unitNotLastEntity",
                    unitLabel(exception.getUnitId())));
            renderGroupError(request, response, form, errors);
        }
        catch (InvalidParentGroupException exception)
        {
            errors.put("parentId", Messages.get(switch (exception.getReason())
            {
                case NOT_FOUND -> "academic.parentGroupNotFound";
                case OTHER_PERIOD -> "academic.parentGroupOtherPeriod";
                case HAS_MEMBERS -> "academic.parentGroupHasMembers";
            }));
            renderGroupError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderGroupError(request, response, form, errors);
        }
    }

    /**
     * @brief Enrolls a student in a group, flashing success and redirecting to the members view, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void enroll(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "studentId", "groupId", "periodId");
        Map<String, String> errors = Web.errors();

        long periodId;
        UUID groupId;
        try
        {
            periodId = Long.parseLong(form.get("periodId"));
            groupId = UUID.fromString(form.get("groupId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("academic.invalidEnrollment"));
            renderMemberError(request, response, groupIdOrNull(form), periodIdOrZero(form),
                    form, errors);
            return;
        }

        long studentId;
        try
        {
            studentId = Long.parseLong(form.get("studentId"));
        }
        catch (NumberFormatException exception)
        {
            // The key is the DOM id of the search input, so the validation summary links to it.
            errors.put(STUDENT_FIELD_ID, Messages.get("academic.chooseStudent"));
            renderMemberError(request, response, groupId, periodId, form, errors);
            return;
        }

        try
        {
            enrollmentService.enroll(studentId, groupId, periodId);
            Web.flash(request, "success", Messages.get("academic.studentEnrolled"));
            Web.redirect(request, response, PATH + "?action=members&groupId="
                    + groupId + "&periodId=" + periodId + "#members");
        }
        catch (InvalidEnrollmentException | DuplicateEnrollmentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderMemberError(request, response, groupId, periodId, form, errors);
        }
    }

    /**
     * @brief Ends a student's enrollment in a group, flashing success and redirecting to the members view, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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
            errors.put("form", Messages.get("academic.invalidEnrollment"));
            renderMemberError(request, response, groupIdOrNull(form), periodIdOrZero(form),
                    form, errors);
            return;
        }

        try
        {
            enrollmentService.leave(enrollmentId);
            Web.flash(request, "success", Messages.get("academic.studentLeft"));
        }
        catch (Exception exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderMemberError(request, response, groupId, periodId, form, errors);
            return;
        }
        Web.redirect(request, response, PATH + "?action=members&groupId="
                + groupId + "&periodId=" + periodId + "#members");
    }

    /**
     * @brief Creates an offering with a teacher for the group, flashing success and redirecting to the offers view, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void createOffering(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "courseId", "teacherId", "groupId",
                "periodId");
        Map<String, String> errors = Web.errors();

        UUID groupId;
        UUID courseId;
        long teacherId;
        try
        {
            groupId = UUID.fromString(form.get("groupId"));
            courseId = UUID.fromString(form.get("courseId"));
            teacherId = Long.parseLong(form.get("teacherId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("academic.invalidOffering"));
            renderOfferingError(request, response, form, errors);
            return;
        }

        if (teacherId <= 0)
        {
            errors.put("teacherId", Messages.get("academic.chooseTeacher"));
            renderOfferingError(request, response, form, errors);
            return;
        }

        StudentGroup group = groupService.findById(groupId).orElse(null);
        if (group == null)
        {
            errors.put("form", Messages.get("error.groupNotFound"));
            renderOfferingError(request, response, form, errors);
            return;
        }

        try
        {
            CourseOffering offering = offeringService.createWithTeacher(
                    new CreateCourseOfferingCommand(courseId, group.academicPeriodId(),
                            List.of(groupId)), teacherId);
            Course course = courseService.get(offering.courseId());
            Web.flash(request, "success",
                    Messages.get("academic.offeringCreatedWithTeacher", course.code(),
                            group.name(), teacherLabel(teacherId)));
            Web.redirect(request, response, offersPath(group) + "#offers");
        }
        catch (RuntimeException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderOfferingError(request, response, form, errors);
        }
    }

    /**
     * @brief Assigns a teacher to an offering, flashing success and redirecting to the offers view, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void assignTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "offeringId", "teacherId", "groupId");
        Map<String, String> errors = Web.errors();

        UUID offeringId;
        UUID groupId;
        long teacherId;
        try
        {
            offeringId = UUID.fromString(form.get("offeringId"));
            groupId = UUID.fromString(form.get("groupId"));
            teacherId = Long.parseLong(form.get("teacherId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("academic.invalidAssignment"));
            renderAssignmentError(request, response, form, errors);
            return;
        }

        StudentGroup group = groupService.findById(groupId).orElse(null);
        if (group == null)
        {
            errors.put("form", Messages.get("error.groupNotFound"));
            renderAssignmentError(request, response, form, errors);
            return;
        }

        try
        {
            assignmentService.assign(offeringId, teacherId);
            Web.flash(request, "success",
                    Messages.get("academic.teacherAssigned", teacherLabel(teacherId)));
            Web.redirect(request, response, offersPath(group) + "#offers");
        }
        catch (RuntimeException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderAssignmentError(request, response, form, errors);
        }
    }

    /**
     * @brief Removes a teacher from an offering, flashing success and redirecting to the offers view, or re-rendering with errors.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void removeTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "offeringId", "teacherId", "groupId");
        Map<String, String> errors = Web.errors();

        UUID offeringId;
        UUID groupId;
        long teacherId;
        try
        {
            offeringId = UUID.fromString(form.get("offeringId"));
            groupId = UUID.fromString(form.get("groupId"));
            teacherId = Long.parseLong(form.get("teacherId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", Messages.get("academic.invalidAssignment"));
            renderAssignmentError(request, response, form, errors);
            return;
        }

        StudentGroup group = groupService.findById(groupId).orElse(null);
        if (group == null)
        {
            errors.put("form", Messages.get("error.groupNotFound"));
            renderAssignmentError(request, response, form, errors);
            return;
        }

        try
        {
            assignmentService.remove(offeringId, teacherId);
            Web.flash(request, "success",
                    Messages.get("academic.teacherRemoved", teacherLabel(teacherId)));
            Web.redirect(request, response, offersPath(group) + "#offers");
        }
        catch (RuntimeException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderAssignmentError(request, response, form, errors);
        }
    }

    /**
     * @brief Re-renders the groups view with status 400, keeping the submitted form values and errors.
     * @param request current request
     * @param response current response
     * @param form submitted form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderGroupError(HttpServletRequest request, HttpServletResponse response,
                                  Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        List<Option> owningUnits = owningUnitOptions(form.get("owningUnitId"), true);
        List<Option> periods = periodOptions(periodService.listAll(), periodIdOrZero(form));
        request.setAttribute("owningUnits", owningUnits);
        request.setAttribute("periods", periods);

        GroupsView view = new GroupsView(loadGroups(),
                owningUnits,
                periods,
                parentGroupOptions(form.get("parentId")),
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                form, errors, Web.form(), Web.errors(), Web.form(), Web.errors());
        Views.render(request, response, view);
    }

    /**
     * @brief Re-renders the members view with status 400 and the submitted values, or the groups view when group or period is unknown.
     * @param request current request
     * @param response current response
     * @param groupId group whose members are shown
     * @param periodId period of the membership
     * @param form submitted form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderMemberError(HttpServletRequest request, HttpServletResponse response,
                                   UUID groupId, long periodId,
                                   Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        if (groupId == null || periodId <= 0)
        {
            renderGroups(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        Map<Long, String> studentLabels = studentLabels();
        List<GroupMemberRow> members = memberRows(groupId, periodId, studentLabels);

        GroupMembersView view = blockEnrollmentOfParentGroup(new GroupMembersView(groupId,
                periodId, members,
                selectedStudentLabel(form.get("studentId"), studentLabels),
                Web.canWrite(request, authorizationService, RoleCatalog.ACADEMIC_WRITE),
                form, errors, Web.form(), Web.errors()), groupId);
        Views.render(request, response, view);
    }

    /**
     * @brief Re-renders the offers view with status 400, keeping the offering form values and errors.
     * @param request current request
     * @param response current response
     * @param form submitted offering form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderOfferingError(HttpServletRequest request, HttpServletResponse response,
                                     Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        renderOffers(request, response, form, errors, Web.form(), Web.errors());
    }

    /**
     * @brief Re-renders the offers view with status 400, keeping the assignment form values and errors.
     * @param request current request
     * @param response current response
     * @param form submitted assignment form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void renderAssignmentError(HttpServletRequest request, HttpServletResponse response,
                                       Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        renderOffers(request, response, Web.form(), Web.errors(), form, errors);
    }

    /**
     * @brief Loads a row for every group, ordered by period and hierarchy.
     * @return the group rows for all periods
     */
    private List<GroupRow> loadGroups()
    {
        List<GroupRow> rows = new ArrayList<>();
        Map<String, String> unitLabels = new HashMap<>();
        owningUnitOptions(null, false).forEach(option -> unitLabels.put(option.getValue(), option.getLabel()));
        for (AcademicPeriod period : periodService.listAll())
        {
            for (GroupTree.Node node : GroupTree.ordered(groupService.listByPeriod(period.id())))
            {
                StudentGroup group = node.group();
                rows.add(new GroupRow(
                        group.id(),
                        group.code(),
                        group.name(),
                        group.owningUnitId(),
                        unitLabels.get(group.owningUnitId()),
                        group.academicPeriodId(),
                        period.academicYear() + " · "
                                + PeriodRow.termLabel(period.type(), period.term()),
                        group.active(),
                        node.depth(),
                        node.parentName(),
                        node.childCount()
                ));
            }
        }
        return rows;
    }

    /**
     * @brief Collects teacher profiles by person id, inactive teachers included.
     * @return teacher profiles by person id
     */
    private Map<Long, TeacherProfile> teacherProfiles()
    {
        Map<Long, TeacherProfile> profiles = new HashMap<>();

        for (TeacherProfile profile : peopleService.listTeachersIncludingInactive())
        {
            profiles.put(profile.personId(), profile);
        }

        return profiles;
    }

    /**
     * @brief Builds the teacher row of an assignment with the person's name and academic rank.
     * @param assignment teacher assignment to display
     * @param profiles teacher profiles by person id
     * @return the teacher row, named by id when the person is unknown
     */
    private GroupOfferTeacherRow teacherRow(TeachingAssignment assignment,
                                            Map<Long, TeacherProfile> profiles)
    {
        Person person = peopleService.findById(assignment.teacherPersonId()).orElse(null);
        String name = person == null
                ? "#" + assignment.teacherPersonId()
                : person.firstName() + " " + person.lastName();
        TeacherProfile profile = profiles.get(assignment.teacherPersonId());

        return new GroupOfferTeacherRow(assignment.teacherPersonId(), name,
                profile == null ? "" : profile.academicRank());
    }

    /**
     * @brief Returns the display label of a teacher.
     * @param teacherId id of the teacher person
     * @return the teacher's full name, or '#' followed by the id when unknown
     */
    private String teacherLabel(long teacherId)
    {
        return peopleService.findById(teacherId)
                .map(person -> person.firstName() + " " + person.lastName())
                .orElse("#" + teacherId);
    }

    /**
     * @brief Builds the period select options with an empty choice first.
     * @param periods periods to offer
     * @param selected id of the period to mark selected, 0 for none
     * @return the period options, marking the selected period
     */
    private static List<Option> periodOptions(List<AcademicPeriod> periods, long selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.choosePeriod"), selected <= 0));

        for (AcademicPeriod period : periods)
        {
            options.add(Option.of(String.valueOf(period.id()),
                    period.academicYear() + " · "
                            + PeriodRow.termLabel(period.type(), period.term(), period.label()),
                    period.id() == selected));
        }

        return options;
    }

    /**
     * @brief Lists the groups that can hold a new child group, as "A › A2 · 2026-2027 S1".
     * @param selected group id to keep selected after a validation error
     * @return an empty "no parent" choice followed by the active groups in tree order
     */
    private List<Option> parentGroupOptions(String selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.noParentGroup"),
                selected == null || selected.isBlank()));
        for (AcademicPeriod period : periodService.listAll())
        {
            String periodLabel = period.academicYear() + " "
                    + PeriodRow.termLabel(period.type(), period.term(), period.label());
            for (GroupTree.Node node : GroupTree.ordered(groupService.listByPeriod(period.id())))
            {
                if (!node.group().active())
                {
                    continue;
                }
                String id = node.group().id().toString();
                options.add(Option.of(id, node.path() + " · " + periodLabel, id.equals(selected)));
            }
        }
        return options;
    }

    /**
     * Hides the enrollment form of a group that has child groups: a student's class is a leaf
     * group (decision DEC-3).
     */
    private GroupMembersView blockEnrollmentOfParentGroup(GroupMembersView view, UUID groupId)
    {
        if (!groupService.isLeaf(groupId))
        {
            view.blockEnrollment(Messages.get("academic.enrollInLeafGroup"));
        }
        return view;
    }

    /**
     * @return the path of a unit, such as "Faculté / Département", or its id when unknown
     */
    private String unitLabel(String unitId)
    {
        return owningUnitOptions(null, false).stream()
                .filter(option -> option.getValue().equals(unitId))
                .map(Option::getLabel)
                .findFirst()
                .orElse(unitId);
    }

    /**
     * @param lastEntitiesOnly true to offer only units without child, where a new group can
     *                         attach (decision DEC-3)
     */
    private List<Option> owningUnitOptions(String selected, boolean lastEntitiesOnly)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.owningUnit"),
                selected == null || selected.isBlank()));

        if (institutionService == null
                || institutionService.getStatus() != ConfigurationStatus.READY)
        {
            return options;
        }

        InstitutionConfig config = institutionService.getConfig();
        List<Option> unitOptions = config.units().stream()
                .filter(unit -> !lastEntitiesOnly || config.childrenOf(unit.id()).isEmpty())
                .map(unit -> {
                    String path = String.join(" / ", config.pathOf(unit).stream()
                            .map(OrganizationalUnit::name)
                            .toList());
                    String label = path.isBlank() ? unit.name() : path;
                    return Option.of(unit.id(), label, unit.id().equals(selected));
                })
                .sorted(Comparator.comparing(Option::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList();
        options.addAll(unitOptions);
        return options;
    }

    /**
     * @brief Builds the member rows of one group, labelled with the student's name.
     * @param labels student labels by person id, from {@link #studentLabels()}
     * @return the rows in the order the enrollment service returns them
     */
    private List<GroupMemberRow> memberRows(UUID groupId, long periodId, Map<Long, String> labels)
    {
        return enrollmentService.listByGroupAndPeriod(groupId, periodId)
                .stream()
                .map(enrollment -> new GroupMemberRow(
                        enrollment.id(), enrollment.studentId(),
                        labels.get(enrollment.studentId()),
                        enrollment.enrolledAt(), enrollment.leftAt(),
                        enrollment.isCurrent()))
                .toList();
    }

    /**
     * @brief Names every student, inactive ones included, since a former member stays listed.
     * @return "Last First — registration number" by person id; the list stays on the server,
     *         the enrollment form searches students through {@code /api/search/students}
     */
    private Map<Long, String> studentLabels()
    {
        Map<Long, String> labels = new HashMap<>();
        for (StudentProfile profile : peopleService.listStudentsIncludingInactive())
        {
            peopleService.findById(profile.personId()).ifPresent(person -> labels.put(
                    profile.personId(),
                    person.lastName() + " " + person.firstName()
                            + " — " + profile.registrationNumber()));
        }
        return labels;
    }

    /**
     * @param selected the posted student id, possibly blank or malformed
     * @return the label to show again in the search field after a validation error
     */
    private static String selectedStudentLabel(String selected, Map<Long, String> labels)
    {
        if (selected == null || selected.isBlank())
        {
            return "";
        }
        try
        {
            return labels.getOrDefault(Long.parseLong(selected.trim()), "");
        }
        catch (NumberFormatException e)
        {
            return "";
        }
    }

    /**
     * @brief Generates a unique group code from the name within the period.
     * @param name group name the code is derived from
     * @param periodId period the group belongs to
     * @return a GRP-prefixed code unused in the period
     */
    private String generateGroupCode(String name, long periodId)
    {
        Set<String> existingCodes = new HashSet<>();
        for (StudentGroup group : groupService.listByPeriod(periodId))
        {
            existingCodes.add(group.code());
        }
        return Web.generateCode(name, existingCodes, "GRP");
    }

    /**
     * @brief Builds the group select options labelled with their period.
     * @param groups groups to offer
     * @param periods periods used for the labels
     * @param selected id of the group to mark selected, null for none
     * @return the group options, marking the selected group
     */
    private static List<Option> groupOptions(List<StudentGroup> groups,
                                             List<AcademicPeriod> periods, UUID selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.chooseGroup"), selected == null));

        Map<Long, AcademicPeriod> byId = new HashMap<>();
        for (AcademicPeriod period : periods)
        {
            byId.put(period.id(), period);
        }

        for (StudentGroup group : groups)
        {
            AcademicPeriod period = byId.get(group.academicPeriodId());
            String periodLabel = period == null ? ""
                    : " · " + period.academicYear() + " "
                    + PeriodRow.termLabel(period.type(), period.term(), period.label());
            options.add(Option.of(group.id().toString(),
                    group.name() + periodLabel,
                    group.id().equals(selected)));
        }

        return options;
    }

    /**
     * @brief Builds the course select options for active courses.
     * @param courses courses to offer
     * @param selected id of the course to mark selected
     * @return the course options, marking the selected course
     */
    private static List<Option> courseOptions(List<Course> courses, String selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.chooseCourse"),
                selected == null || selected.isBlank()));

        for (Course course : courses)
        {
            if (!course.active())
            {
                continue;
            }
            options.add(Option.of(course.id().toString(),
                    course.code() + " — " + course.title(),
                    course.id().toString().equals(selected)));
        }

        return options;
    }

    /**
     * @brief Builds the teacher select options for active teachers sorted by name.
     * @param profiles teacher profiles by person id
     * @param selected id of the teacher to mark selected
     * @return the teacher options, marking the selected teacher
     */
    private List<Option> teacherOptions(Map<Long, TeacherProfile> profiles, String selected)
    {
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("academic.chooseTeacher"),
                selected == null || selected.isBlank()));
        List<Person> people = new ArrayList<>();

        for (TeacherProfile profile : profiles.values())
        {
            peopleService.findById(profile.personId())
                    .filter(Person::active)
                    .ifPresent(people::add);
        }

        people.sort((left, right) -> (left.lastName() + left.firstName())
                .compareToIgnoreCase(right.lastName() + right.firstName()));

        for (Person person : people)
        {
            TeacherProfile profile = profiles.get(person.id());
            String label = person.firstName() + " " + person.lastName()
                    + (profile == null || profile.academicRank().isBlank()
                    ? "" : " — " + profile.academicRank());
            options.add(Option.of(String.valueOf(person.id()), label,
                    String.valueOf(person.id()).equals(selected)));
        }

        return options;
    }

    /**
     * @brief Returns the offers view path of a group.
     * @param group group whose offers are shown
     * @return the path with the group and its period
     */
    private static String offersPath(StudentGroup group)
    {
        return PATH + "?action=offers&groupId=" + group.id()
                + "&periodId=" + group.academicPeriodId();
    }

    /**
     * @brief Parses an optional UUID request parameter.
     * @param request current request
     * @param response current response
     * @param name name of the request parameter
     * @return the parsed UUID, or null when blank or invalid after a 400 error is sent
     * @throws IOException when the error response cannot be written
     */
    private static UUID parseOptionalUuid(HttpServletRequest request,
                                          HttpServletResponse response, String name)
            throws IOException
    {
        String value = Web.param(request, name);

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
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid id.");
            return null;
        }
    }

    /**
     * @brief Parses an optional long request parameter.
     * @param request current request
     * @param response current response
     * @param name name of the request parameter
     * @return the parsed value, 0 when blank, or -1 after a 400 error is sent when invalid
     * @throws IOException when the error response cannot be written
     */
    private static long parseOptionalLong(HttpServletRequest request,
                                          HttpServletResponse response, String name)
            throws IOException
    {
        String value = Web.param(request, name);

        if (value.isBlank())
        {
            return 0;
        }

        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid period.");
            return -1;
        }
    }

    /**
     * @brief Reads the group id of a submitted form.
     * @param form submitted form values
     * @return the parsed group id, or null when missing or malformed
     */
    private static UUID groupIdOrNull(Map<String, String> form)
    {
        try
        {
            return UUID.fromString(form.get("groupId"));
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @brief Reads the period id of a submitted form.
     * @param form submitted form values
     * @return the parsed period id, or 0 when missing or malformed
     */
    private static long periodIdOrZero(Map<String, String> form)
    {
        try
        {
            return Long.parseLong(form.get("periodId"));
        }
        catch (NumberFormatException exception)
        {
            return 0;
        }
    }
}
