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
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.people.application.PeopleService;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ExamDetailView;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * Exam summary and its sessions.
 *
 * <p>Pending professor requests for this assessment appear in the
 * sessions list, in scope, with a link to the requested session detail
 * where the administrator approves or disapproves.</p>
 */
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
    @Inject private ExamSessionRequestService requestService;
    @Inject private AssessmentHierarchyService hierarchyService;

    /**
     * @brief Renders the exam detail page with the assessment's sessions and its pending requests in scope, after the assessment read check.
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
                        .map(group -> group.name()).orElse("");
        boolean canWrite = Web.canWrite(request, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE);
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        List<SessionRequestRow> pending = !canWrite || requestService == null
                ? List.of()
                : requestService.findAll().stream()
                        .filter(item -> item.assessmentId().equals(assessmentId))
                        .filter(item -> item.status()
                                == ExamSessionRequestStatus.PENDING)
                        .filter(item -> requestService.inScope(item, scope))
                        .sorted(Comparator.comparing(item -> item.startsAt()))
                        .map(item -> SessionRequestPresentation.row(item,
                                peopleService, assessmentService, courseService,
                                hierarchyService, roomService))
                        .toList();
        List<Option> typeOptions = java.util.Arrays.stream(
                        com.dess.assessment.domain.AssessmentType.values())
                .map(type -> Option.of(type.name(),
                        AssessmentPresentation.typeLabel(type),
                        type == assessment.type()))
                .toList();
        ExamDetailView view = new ExamDetailView(assessmentId.toString(), assessment.title(),
                courseLabel(assessment), groupLabel,
                AssessmentPresentation.typeLabel(assessment.type()),
                Messages.get("examSessions.minutes", assessment.durationMinutes()),
                assessment.maximumScore().toPlainString(), assessment.active(), sessions,
                canWrite, canWrite, pending)
                .withEdit(assessment.courseId().toString(),
                        assessment.studentGroupId() == null ? ""
                                : assessment.studentGroupId().toString(),
                        assessment.type().name(),
                        Integer.toString(assessment.durationMinutes()),
                        List.of(), typeOptions);
        Views.render(request, response, view);
    }

    /**
     * @brief Returns the label of an assessment's course.
     * @param assessment assessment whose course is labelled
     * @return code and title of the course, or empty when unknown
     */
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

    /**
     * @brief Returns the full name of a person.
     * @param personId id of the person
     * @return the person's name, or a fallback candidate label with the id when unknown
     */
    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", personId));
    }
}
