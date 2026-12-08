package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.spi.StudentGroupLookup;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingSession;
import com.dess.academic.exception.AcademicException;
import com.dess.academic.exception.DuplicateTeachingAssignmentException;
import com.dess.academic.exception.TeachingAssignmentNotFoundException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.platform.web.view.CourseOfferingDetailView;
import com.dess.platform.web.view.CourseOfferingRow;
import com.dess.platform.web.view.GroupAssignmentRow;
import com.dess.platform.web.view.OfferingsView;
import com.dess.platform.web.view.PageView;
import com.dess.platform.web.view.TeacherAssignmentRow;
import com.dess.platform.web.view.TeachingSessionRow;
import com.dess.platform.web.view.Views;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.TeacherProfile;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Course offerings page: list offerings and create new ones.
 *
 * <p>Teachers may read only.</p>
 */
@WebServlet("/app/academic/offerings")
public class CourseOfferingsServlet extends HttpServlet
{
    @Inject
    private CourseOfferingService offeringService;

    @Inject
    private CourseService courseService;

    @Inject
    private PeriodService periodService;

    @Inject
    private TeachingSessionService sessionService;

    @Inject
    private RoomService roomService;

    @Inject
    private TeachingAssignmentService teachingAssignmentService;

    @Inject
    private StudentGroupLookup groupLookup;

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
        String action = Web.param(request, "action");

        if ("detail".equals(action))
        {
            renderDetail(request, response);
        }
        else
        {
            renderList(request, response);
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
            case "createOffering" -> createOffering(request, response);
            case "assignTeacher" -> assignTeacher(request, response);
            case "removeTeacher" -> removeTeacher(request, response);
            case "assignGroup" -> assignGroup(request, response);
            case "removeGroup" -> removeGroup(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Unknown action.");
        }
    }

    private void renderList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        List<CourseOfferingRow> offerings = loadOfferings();
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        OfferingsView view = new OfferingsView(
                offerings, canWrite,
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    private void renderDetail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        if (offeringId == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing offering id.");
            return;
        }

        CourseOffering offering = offeringService.findById(offeringId)
                .orElseGet(() -> {
                    try
                    {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND,
                                "Offering not found.");
                    }
                    catch (IOException exception)
                    {
                        throw new RuntimeException(exception);
                    }
                    return null;
                });
        if (offering == null)
        {
            return;
        }

        Course course = courseService.get(offering.courseId());

        List<GroupAssignmentRow> groups = offering.groupIds().stream()
                .map(groupId -> groupLookup.findById(groupId)
                        .map(group -> new GroupAssignmentRow(
                                group.id(), group.code(), group.name(),
                                group.owningUnitId()))
                        .orElseGet(() -> new GroupAssignmentRow(
                                groupId, groupId.toString(), "Unknown group", "")))
                .toList();

        Map<UUID, String> roomLabels = new HashMap<>();
        List<TeachingSessionRow> sessions = sessionService.findByOffering(offeringId)
                .stream()
                .map(session -> {
                    String roomLabel = roomLabels.computeIfAbsent(session.roomId(),
                            this::resolveRoomLabel);
                    return new TeachingSessionRow(
                            session.id(), session.startsAt(), session.endsAt(),
                            session.roomId(), roomLabel,
                            session.isCancelled(), session.cancelledBy());
                })
                .toList();

        List<TeacherAssignmentRow> teachers = teachingAssignmentService.findByOffering(offeringId)
                .stream()
                .sorted((a, b) -> Long.compare(a.teacherPersonId(), b.teacherPersonId()))
                .map(assignment -> {
                    Person person = peopleService.findById(assignment.teacherPersonId())
                            .orElseThrow();
                    TeacherProfile profile = peopleService.listTeachersIncludingInactive().stream()
                            .filter(p -> p.personId() == assignment.teacherPersonId())
                            .findFirst()
                            .orElseThrow();
                    return new TeacherAssignmentRow(
                            assignment.teacherPersonId(),
                            person.firstName() + " " + person.lastName(),
                            person.email(),
                            profile.academicRank(),
                            assignment.assignedAt().toString());
                })
                .toList();

        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        CourseOfferingDetailView view = new CourseOfferingDetailView(
                offering.id(), course.code(), course.title(), offering.academicPeriodId(),
                groups, teachers, sessions, canWrite,
                Web.form(), Web.errors(),
                Web.form(), Web.errors(),
                Web.form(), Web.errors()
        );

        Views.render(request, response, view);
    }

    private void createOffering(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "courseId", "periodId", "groupIds");
        Map<String, String> errors = Web.errors();

        UUID courseId;
        long periodId;
        List<UUID> groupIds = new ArrayList<>();

        try
        {
            courseId = UUID.fromString(form.get("courseId"));
            periodId = Long.parseLong(form.get("periodId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", "Invalid course id or period.");
            renderError(request, response, form, errors);
            return;
        }

        String[] groupIdArray = form.get("groupIds").split(",");
        for (String gid : groupIdArray)
        {
            gid = gid.trim();
            if (!gid.isBlank())
            {
                try
                {
                    groupIds.add(UUID.fromString(gid));
                }
                catch (IllegalArgumentException exception)
                {
                    errors.put("groupIds", "Invalid group id: " + gid);
                    renderError(request, response, form, errors);
                    return;
                }
            }
        }

        if (groupIds.isEmpty())
        {
            errors.put("groupIds", "At least one group is required.");
            renderError(request, response, form, errors);
            return;
        }

        try
        {
            CourseOffering offering = offeringService.create(
                    new com.dess.academic.application.CreateCourseOfferingCommand(
                            courseId, periodId, groupIds));
            Web.flash(request, "success", "Course offering was created.");
            Web.redirect(request, response, "/app/academic/offerings?action=detail&offeringId="
                    + offering.id());
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, form, errors);
        }
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        List<CourseOfferingRow> offerings = loadOfferings();
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ACADEMIC_WRITE);

        OfferingsView view = new OfferingsView(
                offerings, canWrite, form, errors
        );

        Views.render(request, response, view);
    }

    private List<CourseOfferingRow> loadOfferings()
    {
        List<CourseOfferingRow> rows = new ArrayList<>();
        Map<UUID, Course> courseCache = new HashMap<>();
        for (AcademicPeriod period : periodService.listAll())
        {
            for (CourseOffering offering : offeringService.findByPeriod(period.id()))
            {
                Course course = courseCache.computeIfAbsent(offering.courseId(),
                        courseService::get);
                int sessionCount = sessionService.findByOffering(offering.id()).size();
                rows.add(new CourseOfferingRow(
                        offering.id(),
                        course.code(),
                        course.title(),
                        offering.academicPeriodId(),
                        offering.groupIds().size(),
                        sessionCount
                ));
            }
        }
        return rows;
    }

    private String resolveRoomLabel(UUID roomId)
    {
        return roomService.findById(roomId)
                .map(room -> room.code() + " - " + room.name())
                .orElseGet(roomId::toString);
    }

    private void assignTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("offeringId", offeringId == null ? "" : offeringId.toString());
        form.put("teacherPersonId", Web.param(request, "teacherPersonId"));
        Map<String, String> errors = new LinkedHashMap<>();

        if (offeringId == null)
        {
            errors.put("offeringId", "Enter the offering id.");
            renderTeacherError(request, response, offeringId, form, errors);
            return;
        }

        long teacherPersonId;
        try
        {
            teacherPersonId = Long.parseLong(Web.param(request, "teacherPersonId"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("teacherPersonId", "Enter a valid teacher id.");
            renderTeacherError(request, response, offeringId, form, errors);
            return;
        }

        try
        {
            teachingAssignmentService.assign(offeringId, teacherPersonId);
            Web.flash(request, "success", "Teacher assigned to the offering.");
            Web.redirect(request, response, "/app/academic/offerings?action=detail&offeringId="
                    + offeringId);
        }
        catch (DuplicateTeachingAssignmentException exception)
        {
            errors.put("teacherPersonId", exception.getMessage());
            renderTeacherError(request, response, offeringId, form, errors);
        }
        catch (AcademicException exception)
        {
            errors.put("form", exception.getMessage());
            renderTeacherError(request, response, offeringId, form, errors);
        }
    }

    private void removeTeacher(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("offeringId", offeringId == null ? "" : offeringId.toString());
        form.put("teacherPersonId", Web.param(request, "teacherPersonId"));
        Map<String, String> errors = new LinkedHashMap<>();

        if (offeringId == null)
        {
            errors.put("offeringId", "Enter the offering id.");
            renderTeacherError(request, response, offeringId, form, errors);
            return;
        }

        long teacherPersonId;
        try
        {
            teacherPersonId = Long.parseLong(Web.param(request, "teacherPersonId"));
        }
        catch (NumberFormatException exception)
        {
            errors.put("teacherPersonId", "Enter a valid teacher id.");
            renderTeacherError(request, response, offeringId, form, errors);
            return;
        }

        try
        {
            teachingAssignmentService.remove(offeringId, teacherPersonId);
            Web.flash(request, "success", "Teacher removed from the offering.");
            Web.redirect(request, response, "/app/academic/offerings?action=detail&offeringId="
                    + offeringId);
        }
        catch (TeachingAssignmentNotFoundException exception)
        {
            errors.put("teacherPersonId", exception.getMessage());
            renderTeacherError(request, response, offeringId, form, errors);
        }
        catch (AcademicException exception)
        {
            errors.put("form", exception.getMessage());
            renderTeacherError(request, response, offeringId, form, errors);
        }
    }

    private void renderTeacherError(HttpServletRequest request, HttpServletResponse response,
                                    UUID offeringId, Map<String, String> form,
                                    Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        try
        {
            CourseOffering offering = offeringService.findById(offeringId)
                    .orElseThrow(() -> new ServletException("Offering not found: " + offeringId));
            Course course = courseService.get(offering.courseId());

            List<GroupAssignmentRow> groups = offering.groupIds().stream()
                    .map(groupId -> groupLookup.findById(groupId)
                            .map(group -> new GroupAssignmentRow(
                                    group.id(), group.code(), group.name(),
                                    group.owningUnitId()))
                            .orElseGet(() -> new GroupAssignmentRow(
                                    groupId, groupId.toString(), "Unknown group", "")))
                    .toList();

            Map<UUID, String> roomLabels = new HashMap<>();
            List<TeachingSessionRow> sessions = sessionService.findByOffering(offeringId)
                    .stream()
                    .map(session -> {
                        String roomLabel = roomLabels.computeIfAbsent(session.roomId(),
                                this::resolveRoomLabel);
                        return new TeachingSessionRow(
                                session.id(), session.startsAt(), session.endsAt(),
                                session.roomId(), roomLabel,
                                session.isCancelled(), session.cancelledBy());
                    })
                    .toList();

            List<TeacherAssignmentRow> teachers = teachingAssignmentService.findByOffering(offeringId)
                    .stream()
                    .sorted((a, b) -> Long.compare(a.teacherPersonId(), b.teacherPersonId()))
                    .map(assignment -> {
                        Person person = peopleService.findById(assignment.teacherPersonId())
                                .orElseThrow();
                        TeacherProfile profile = peopleService.listTeachersIncludingInactive().stream()
                                .filter(p -> p.personId() == assignment.teacherPersonId())
                                .findFirst()
                                .orElseThrow();
                        return new TeacherAssignmentRow(
                                assignment.teacherPersonId(),
                                person.firstName() + " " + person.lastName(),
                                person.email(),
                                profile.academicRank(),
                                assignment.assignedAt().toString());
                    })
                    .toList();

            boolean canWrite = Web.canWrite(request, authorizationService,
                    RoleCatalog.ACADEMIC_WRITE);

            CourseOfferingDetailView view = new CourseOfferingDetailView(
                    offering.id(), course.code(), course.title(), offering.academicPeriodId(),
                    groups, teachers, sessions, canWrite,
                    Web.form(), Web.errors(),
                    form, errors,
                    Web.form(), Web.errors()
            );

            Views.render(request, response, view);
        }
        catch (ServletException exception)
        {
            throw exception;
        }
        catch (Exception exception)
        {
            throw new ServletException(exception);
        }
    }

    private void assignGroup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("offeringId", offeringId == null ? "" : offeringId.toString());
        form.put("groupId", Web.param(request, "groupId"));
        Map<String, String> errors = new LinkedHashMap<>();

        if (offeringId == null)
        {
            errors.put("offeringId", "Enter the offering id.");
            renderGroupError(request, response, offeringId, form, errors);
            return;
        }

        UUID groupId;
        try
        {
            groupId = UUID.fromString(Web.param(request, "groupId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("groupId", "Enter a valid group id.");
            renderGroupError(request, response, offeringId, form, errors);
            return;
        }

        try
        {
            StudentGroup group = groupLookup.findById(groupId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "group not found: " + groupId));
            offeringService.addGroup(offeringId, group);
            Web.flash(request, "success", "Group " + group.code() + " assigned to the offering.");
            Web.redirect(request, response, "/app/academic/offerings?action=detail&offeringId="
                    + offeringId);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("groupId", exception.getMessage());
            renderGroupError(request, response, offeringId, form, errors);
        }
    }

    private void removeGroup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        UUID offeringId = Web.parseUuid(Web.param(request, "offeringId"), "offering",
                Web.errors(), "offeringId");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("offeringId", offeringId == null ? "" : offeringId.toString());
        form.put("groupId", Web.param(request, "groupId"));
        Map<String, String> errors = new LinkedHashMap<>();

        if (offeringId == null)
        {
            errors.put("offeringId", "Enter the offering id.");
            renderGroupError(request, response, offeringId, form, errors);
            return;
        }

        UUID groupId;
        try
        {
            groupId = UUID.fromString(Web.param(request, "groupId"));
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("groupId", "Enter a valid group id.");
            renderGroupError(request, response, offeringId, form, errors);
            return;
        }

        try
        {
            offeringService.removeGroup(offeringId, groupId);
            Web.flash(request, "success", "Group removed from the offering.");
            Web.redirect(request, response, "/app/academic/offerings?action=detail&offeringId="
                    + offeringId);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("groupId", exception.getMessage());
            renderGroupError(request, response, offeringId, form, errors);
        }
    }

    private void renderGroupError(HttpServletRequest request, HttpServletResponse response,
                                  UUID offeringId, Map<String, String> form,
                                  Map<String, String> errors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

        try
        {
            CourseOffering offering = offeringService.findById(offeringId)
                    .orElseThrow(() -> new ServletException("Offering not found: " + offeringId));
            Course course = courseService.get(offering.courseId());

            List<GroupAssignmentRow> groups = offering.groupIds().stream()
                    .map(groupId -> groupLookup.findById(groupId)
                            .map(group -> new GroupAssignmentRow(
                                    group.id(), group.code(), group.name(),
                                    group.owningUnitId()))
                            .orElseGet(() -> new GroupAssignmentRow(
                                    groupId, groupId.toString(), "Unknown group", "")))
                    .toList();

            Map<UUID, String> roomLabels = new HashMap<>();
            List<TeachingSessionRow> sessions = sessionService.findByOffering(offeringId)
                    .stream()
                    .map(session -> {
                        String roomLabel = roomLabels.computeIfAbsent(session.roomId(),
                                this::resolveRoomLabel);
                        return new TeachingSessionRow(
                                session.id(), session.startsAt(), session.endsAt(),
                                session.roomId(), roomLabel,
                                session.isCancelled(), session.cancelledBy());
                    })
                    .toList();

            List<TeacherAssignmentRow> teachers = teachingAssignmentService.findByOffering(offeringId)
                    .stream()
                    .sorted((a, b) -> Long.compare(a.teacherPersonId(), b.teacherPersonId()))
                    .map(assignment -> {
                        Person person = peopleService.findById(assignment.teacherPersonId())
                                .orElseThrow();
                        TeacherProfile profile = peopleService.listTeachersIncludingInactive().stream()
                                .filter(p -> p.personId() == assignment.teacherPersonId())
                                .findFirst()
                                .orElseThrow();
                        return new TeacherAssignmentRow(
                                assignment.teacherPersonId(),
                                person.firstName() + " " + person.lastName(),
                                person.email(),
                                profile.academicRank(),
                                assignment.assignedAt().toString());
                    })
                    .toList();

            boolean canWrite = Web.canWrite(request, authorizationService,
                    RoleCatalog.ACADEMIC_WRITE);

            CourseOfferingDetailView view = new CourseOfferingDetailView(
                    offering.id(), course.code(), course.title(), offering.academicPeriodId(),
                    groups, teachers, sessions, canWrite,
                    Web.form(), Web.errors(),
                    Web.form(), Web.errors(),
                    form, errors
            );

            Views.render(request, response, view);
        }
        catch (ServletException exception)
        {
            throw exception;
        }
        catch (Exception exception)
        {
            throw new ServletException(exception);
        }
    }
}
