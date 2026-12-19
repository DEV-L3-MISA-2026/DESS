package com.dess.platform.web;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.StudentGroupService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.ExamDetailView;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/** Exam summary and its sessions. Read-only around Fabien's definitions. */
@WebServlet("/app/exam-sessions/exam")
public class ExamDetailServlet extends HttpServlet
{
    @Inject private AssessmentService assessmentService;
    @Inject private ExamSessionService examSessionService;
    @Inject private RoomService roomService;
    @Inject private PeopleService peopleService;
    @Inject private CourseService courseService;
    @Inject private StudentGroupService studentGroupService;
    @Inject private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_READ))
        {
            return;
        }
        Web.exposeFlash(request);
        UUID assessmentId;
        try
        {
            assessmentId = UUID.fromString(Web.param(request, "assessmentId"));
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("error.assessmentNotFound"));
            return;
        }
        Assessment assessment = assessmentService.list().stream()
                .filter(a -> a.id().equals(assessmentId)).findFirst().orElse(null);
        if (assessment == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("error.assessmentNotFound"));
            return;
        }
        Map<UUID, String> roomLabels = roomService.findAll().stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));
        List<ManagedSessionRow> sessions = examSessionService.findAll().stream()
                .filter(session -> session.assessmentId().equals(assessmentId))
                .sorted(Comparator.comparing(session -> session.startsAt()))
                .map(session -> new ManagedSessionRow(session.id().toString(),
                        assessment.title(), Web.moment(session.startsAt()),
                        Web.moment(session.endsAt()),
                        roomLabels.getOrDefault(session.roomId(),
                                Messages.get("examSessions.unknownRoom")),
                        session.candidatePersonIds().size(),
                        session.invigilatorPersonIds().stream().map(this::personName)
                                .collect(Collectors.joining(", ")),
                        session.createdBy() + " · " + Web.moment(session.createdAt()),
                        session.isCancelled() ? Messages.get("examSessions.cancelledBy",
                                session.cancelledBy(), Web.moment(session.cancelledAt())) : "",
                        session.isCancelled(), assessmentId.toString(), courseLabel(assessment)))
                .toList();
        String groupLabel = assessment.studentGroupId() == null || studentGroupService == null
                ? "" : studentGroupService.findById(assessment.studentGroupId())
                        .map(group -> group.code() + " - " + group.name()).orElse("");
        ExamDetailView view = new ExamDetailView(assessmentId.toString(), assessment.title(),
                courseLabel(assessment), groupLabel,
                AssessmentPresentation.typeLabel(assessment.type()),
                Messages.get("examSessions.minutes", assessment.durationMinutes()),
                assessment.maximumScore().toPlainString(), assessment.active(), sessions,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE));
        Views.render(request, response, view);
    }

    private String courseLabel(Assessment assessment)
    {
        if (courseService == null)
        {
            return "";
        }
        return courseService.list().stream()
                .filter(course -> course.id().equals(assessment.courseId()))
                .map(course -> course.code() + " - " + course.title())
                .findFirst().orElse("");
    }

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }
}
