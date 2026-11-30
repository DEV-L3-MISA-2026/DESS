package com.dess.platform.web;

import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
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

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultDeliveryStatus;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.DeliveryRow;
import com.dess.platform.web.view.PublicationRow;
import com.dess.platform.web.view.ResultRow;
import com.dess.platform.web.view.ResultsView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * Results by assessment.
 *
 * <p>The page lists each exam session with the number of results recorded for
 * its assessment. Result entry and correction exist in the application layer,
 * but this page has no entry form yet, so it never invents a mark or claims that
 * a session has been validated. Publishing a result set is done here: it records
 * one delivery per candidate, and the delivery history stays readable, including
 * failed attempts. Nothing is sent before publication; the notification channel
 * itself is post-MVP, so publishing records deliveries without sending them.</p>
 */
@WebServlet("/app/results")
public class ResultsServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/results";
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private ResultService resultService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);
        showPage(request, response);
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

        if ("publish".equals(action))
        {
            publishResults(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
    }

    private void publishResults(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String rawId = Web.param(request, "assessmentId");

        UUID assessmentId;
        try
        {
            assessmentId = UUID.fromString(rawId);
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", "Enter a valid assessment id.");
            response.sendRedirect(request.getContextPath() + LIST_PATH);
            return;
        }

        String publishedBy = Web.currentUser(request).getUsername();

        try
        {
            resultService.publishResults(assessmentId, publishedBy);
            Web.flash(request, "success",
                    "Results were published for "
                            + AssessmentPresentation.label(assessmentId,
                                    AssessmentPresentation.labels(assessmentService.list()))
                            + ".");
        }
        catch (IllegalArgumentException | AssessmentNotFoundException exception)
        {
            Web.flash(request, "error", exception.getMessage());
        }

        response.sendRedirect(request.getContextPath() + LIST_PATH);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        List<ExamSession> allSessions = examSessionService.findAll();

        Map<UUID, String> roomLabels = roomService.findAll().stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));

        // Results belong to an assessment, not to a session. Count once per
        // assessment so two sessions of the same assessment share the number.
        Map<UUID, Integer> recordedByAssessment = new HashMap<>();
        for (ExamSession session : allSessions)
        {
            recordedByAssessment.computeIfAbsent(session.assessmentId(),
                    assessmentId -> resultService.listByAssessment(assessmentId).size());
        }

        List<ResultRow> sessions = allSessions.stream()
                .map(session -> {
                    ResultProgress progress = ResultProgress.of(
                            session.candidatePersonIds().size(),
                            recordedByAssessment.get(session.assessmentId()));
                    return new ResultRow(
                            DATE_TIME.format(session.startsAt()
                                    .withOffsetSameInstant(ZoneOffset.UTC)),
                            DATE_TIME.format(session.endsAt()
                                    .withOffsetSameInstant(ZoneOffset.UTC)),
                            roomLabels.getOrDefault(session.roomId(), "Unknown room"),
                            session.candidatePersonIds().size(),
                            Badge.of(progress.tone(), progress.label()));
                })
                .toList();

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());

        List<PublicationRow> publications = new ArrayList<>();
        for (UUID assessmentId : distinctAssessmentIds(allSessions))
        {
            publications.add(publicationRow(assessmentId, assessmentLabels));
        }

        ResultsView view = new ResultsView(sessions, publications, canWrite(request));

        Views.render(request, response, view);
    }

    private static List<UUID> distinctAssessmentIds(List<ExamSession> sessions)
    {
        List<UUID> ids = new ArrayList<>();
        for (ExamSession session : sessions)
        {
            if (!ids.contains(session.assessmentId()))
            {
                ids.add(session.assessmentId());
            }
        }
        return ids;
    }

    private PublicationRow publicationRow(UUID assessmentId, Map<UUID, String> assessmentLabels)
    {
        ResultPublication publication = resultService.publicationFor(assessmentId).orElse(null);
        List<ResultDelivery> deliveries = resultService.deliveriesFor(assessmentId);

        Badge badge = publication == null
                ? Badge.of("off", "Not published")
                : Badge.of("ok", "Published on "
                        + DATE_TIME.format(publication.publishedAt()
                                .withOffsetSameInstant(ZoneOffset.UTC))
                        + " UTC by " + publication.publishedBy());

        long sent = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.SENT).count();
        long failed = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.FAILED).count();
        long pending = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.PENDING).count();

        List<DeliveryRow> rows = deliveries.stream()
                .map(delivery -> new DeliveryRow(delivery.studentPersonId(),
                        deliveryLabel(delivery.status()),
                        delivery.attemptedAt() == null ? ""
                                : DATE_TIME.format(delivery.attemptedAt()
                                        .withOffsetSameInstant(ZoneOffset.UTC)),
                        delivery.failureReason() == null ? "" : delivery.failureReason()))
                .toList();

        return new PublicationRow(assessmentId.toString(),
                AssessmentPresentation.label(assessmentId, assessmentLabels),
                publication != null, badge, rows,
                sent + " sent, " + failed + " failed, " + pending + " pending");
    }

    private static String deliveryLabel(ResultDeliveryStatus status)
    {
        return switch (status)
        {
            case PENDING -> "Pending";
            case SENT -> "Sent";
            case FAILED -> "Failed";
        };
    }

    private boolean canWrite(HttpServletRequest request)
    {
        var user = Web.currentUser(request);

        return user != null && authorizationService.isPermitted(user.toAccount(),
                RoleCatalog.ACADEMIC_WRITE);
    }
}
