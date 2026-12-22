package com.dess.platform.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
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

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultDelivery;
import com.dess.assessment.domain.ResultDeliveryStatus;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.DeliveryRow;
import com.dess.platform.web.view.PublicationRow;
import com.dess.platform.web.view.ResultRow;
import com.dess.platform.web.view.ResultsView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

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

    @Inject
    private PeopleService peopleService;

    @Inject
    private com.dess.academic.application.CourseService courseService;

    @Inject
    private com.dess.assessment.application.AssessmentHierarchyService hierarchyService;

    /**
     * @brief Exports the results as CSV when export=csv is requested, otherwise exposes the
     *        flash message and renders the results page.
     * @param request current HTTP request
     * @param response HTTP response to write to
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

        if ("csv".equals(Web.param(request, "export")))
        {
            exportCsv(request, response);
            return;
        }

        Web.exposeFlash(request);
        showPage(request, response);
    }

    /**
     * @brief Dispatches the publish action to result publication and rejects any other action
     *        with a bad request error.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        String action = Web.param(request, "action");

        if ("publish".equals(action))
        {
            publishResults(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                Messages.get("error.unknownAction"));
    }

    /**
     * @brief Publishes the results of the requested assessment, flashing a success or error
     *        message and redirecting back to the results list.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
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
            Web.flash(request, "error", Messages.get("validation.id.assessment.invalid"));
            Web.redirect(request, response, LIST_PATH);
            return;
        }

        String publishedBy = Web.currentUser(request).getUsername();

        try
        {
            resultService.publishResults(assessmentId, publishedBy);
            Web.flash(request, "success", Messages.get("results.published",
                    AssessmentPresentation.label(assessmentId,
                            AssessmentPresentation.labels(assessmentService.list()))));
        }
        catch (IllegalArgumentException | AssessmentNotFoundException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * Downloads the results of one assessment as CSV (issue #114): UTF-8 with BOM,
     * ';' separator documented here and in the export link label, one row per
     * recorded result, absent/excused keep their status and an empty score.
     */
    private void exportCsv(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        UUID assessmentId;
        try
        {
            assessmentId = UUID.fromString(Web.param(request, "assessmentId"));
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("validation.id.assessment.invalid"));
            return;
        }
        if (assessmentService.list().stream().noneMatch(a -> a.id().equals(assessmentId)))
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("error.assessmentNotFound"));
            return;
        }

        Map<Long, StudentProfile> byId = peopleService == null ? Map.of()
                : peopleService.listStudentsIncludingInactive().stream()
                        .collect(Collectors.toMap(StudentProfile::personId, s -> s,
                                (first, second) -> first));
        List<Result> rows = new ArrayList<>(resultService.listByAssessment(assessmentId));
        rows.sort(Comparator
                .comparing((Result r) -> {
                    StudentProfile s = byId.get(r.studentPersonId());
                    return s == null ? "" : s.registrationNumber();
                })
                .thenComparing(r -> studentName(r.studentPersonId())));

        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"resultats.csv\"");
        PrintWriter out = response.getWriter();
        out.write('\uFEFF');
        out.write("registration_number;last_name;first_name;status;score\n");
        for (Result row : rows)
        {
            var person = peopleService == null ? null
                    : peopleService.findById(row.studentPersonId()).orElse(null);
            var profile = byId.get(row.studentPersonId());
            out.write(csvEscape(profile == null ? "" : profile.registrationNumber()) + ";"
                    + csvEscape(person == null ? "" : person.lastName()) + ";"
                    + csvEscape(person == null ? "" : person.firstName()) + ";"
                    + row.status().name() + ";"
                    + (row.score() == null ? "" : row.score().toPlainString()) + "\n");
        }
        out.flush();
    }

    /**
     * @brief Escapes a CSV field by quoting it and doubling embedded quotes when it contains a
     *        separator, quote, or line break.
     * @param value field value to escape
     * @return the escaped field, empty for null
     */
    static String csvEscape(String value)
    {
        if (value == null)
        {
            return "";
        }
        if (value.contains(";") || value.contains("\"") || value.contains("\n") || value.contains("\r"))
        {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * @brief Builds the filtered session rows with recorded-result progress and the publication
     *        rows, then renders the results view.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        List<ExamSession> allSessions = examSessionService.findAll().stream()
                .filter(session -> {
                    var assessment = assessmentService.list().stream()
                            .filter(a -> a.id().equals(session.assessmentId()))
                            .findFirst().orElse(null);
                    if (assessment == null)
                    {
                        return Web.param(request, "level").isBlank()
                                && Web.param(request, "semester").isBlank()
                                && Web.param(request, "teachingUnit").isBlank()
                                && Web.param(request, "unit").isBlank()
                                && Web.param(request, "course").isBlank();
                    }
                    if (!Web.param(request, "course").isBlank()
                            && !assessment.courseId().toString()
                                    .equals(Web.param(request, "course")))
                    {
                        return false;
                    }
                    var course = courseService == null ? null
                            : courseService.list().stream()
                                    .filter(c -> c.id().equals(assessment.courseId()))
                                    .findFirst().orElse(null);
                    return ExamListFilters.matches(assessment, course,
                            courseService == null ? java.util.Map.of()
                                    : courseService.teachingUnitsById(),
                            hierarchyService == null ? List.of()
                                    : hierarchyService.pathsForAssessment(assessment),
                            Web.param(request, "level"),
                            Web.param(request, "semester"),
                            Web.param(request, "teachingUnit"),
                            Web.param(request, "unit"));
                })
                .toList();

        Map<UUID, String> roomLabels = roomService.findAll().stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));

        Map<UUID, Integer> recordedByAssessment = allSessions.stream()
                .map(ExamSession::assessmentId)
                .distinct()
                .collect(Collectors.toMap(id -> id,
                        id -> resultService.listByAssessment(id).size()));
        // Session progress counts only results recorded for that session,
        // so an old empty session never shows another session's results.
        Map<UUID, Integer> recordedBySession = allSessions.stream()
                .collect(Collectors.toMap(ExamSession::id, session ->
                        (int) resultService.listByAssessment(session.assessmentId()).stream()
                                .filter(result -> session.id().equals(result.examSessionId())
                                        && session.candidatePersonIds()
                                                .contains(result.studentPersonId()))
                                .count()));

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());

        List<ResultRow> sessions = allSessions.stream()
                .map(session -> {
                    ResultProgress progress = ResultProgress.of(
                            session.candidatePersonIds().size(),
                            recordedBySession.getOrDefault(session.id(), 0));
                    return new ResultRow(
                            AssessmentPresentation.label(session.assessmentId(),
                                    assessmentLabels),
                            Web.moment(session.startsAt()),
                            Web.moment(session.endsAt()),
                            roomLabels.getOrDefault(session.roomId(),
                                    Messages.get("results.unknownRoom")),
                            session.candidatePersonIds().size(),
                            Badge.of(progress.tone(), progress.label()),
                            session.id().toString(),
                            !session.isCancelled());
                })
                .toList();

        List<PublicationRow> publications = distinctAssessmentIds(allSessions).stream()
                .map(assessmentId -> publicationRow(assessmentId, assessmentLabels,
                        recordedByAssessment.getOrDefault(assessmentId, 0),
                        (int) allSessions.stream()
                                .filter(session -> session.assessmentId().equals(assessmentId))
                                .flatMap(session -> session.candidatePersonIds().stream())
                                .distinct().count()))
                .toList();

        ResultsView view = new ResultsView(sessions, publications,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                Web.currentUser(request).hasRole(RoleCatalog.PROFESSOR));

        Views.render(request, response, view);
    }

    /**
     * @brief Returns the distinct assessment ids of the given sessions in encounter order.
     * @param sessions exam sessions to collect ids from
     * @return the distinct assessment ids
     */
    private static List<UUID> distinctAssessmentIds(List<ExamSession> sessions)
    {
        return sessions.stream().map(ExamSession::assessmentId).distinct().toList();
    }

    /**
     * @brief Returns the full name of a student person, or a localized fallback carrying the
     *        person id when no name is stored.
     * @param studentPersonId student person to name
     * @return the full name, or the fallback text
     */
    private String studentName(long studentPersonId)
    {
        String fallback = Messages.get("results.entry.person", studentPersonId);
        if (peopleService == null)
        {
            return fallback;
        }
        return peopleService.findById(studentPersonId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(fallback);
    }

    /**
     * @brief Builds one publication row with its status badge, delivery history rows, and sent,
     *        failed, and pending counts for an assessment.
     * @param assessmentId assessment to build the row for
     * @param assessmentLabels assessment id to display label map
     * @param resultCount results recorded for the assessment
     * @param candidateCount distinct candidates of its sessions
     * @return the publication row for the assessment
     */
    private PublicationRow publicationRow(UUID assessmentId, Map<UUID, String> assessmentLabels,
                                          int resultCount, int candidateCount)
    {
        ResultPublication publication = resultService.publicationFor(assessmentId).orElse(null);
        List<ResultDelivery> deliveries = resultService.deliveriesFor(assessmentId);

        Badge badge = publication == null
                ? Badge.of("off", Messages.get("results.notPublished"))
                : Badge.of("ok", Messages.get("results.publishedBadge",
                        Web.moment(publication.publishedAt()),
                        publication.publishedBy()));

        long sent = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.SENT).count();
        long failed = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.FAILED).count();
        long pending = deliveries.stream()
                .filter(delivery -> delivery.status() == ResultDeliveryStatus.PENDING).count();

        List<DeliveryRow> rows = deliveries.stream()
                .map(delivery -> new DeliveryRow(delivery.studentPersonId(),
                        studentName(delivery.studentPersonId()),
                        deliveryLabel(delivery.status()),
                        delivery.attemptedAt() == null ? ""
                                : Web.moment(delivery.attemptedAt()),
                        delivery.failureReason() == null ? "" : delivery.failureReason()))
                .toList();

        String summary = Messages.get("results.deliverySummary",
                Messages.count((int) sent, "results.sent.one", "results.sent.many"),
                Messages.count((int) failed, "results.failed.one", "results.failed.many"),
                Messages.count((int) pending, "results.pending.one", "results.pending.many"));

        return new PublicationRow(assessmentId.toString(),
                AssessmentPresentation.label(assessmentId, assessmentLabels),
                publication != null, badge, rows, summary, resultCount, candidateCount);
    }

    /**
     * @brief Returns the localized label for a result delivery status.
     * @param status delivery status to label
     * @return the localized status label
     */
    private static String deliveryLabel(ResultDeliveryStatus status)
    {
        return switch (status)
        {
            case PENDING -> Messages.get("results.delivery.pending");
            case SENT -> Messages.get("results.delivery.sent");
            case FAILED -> Messages.get("results.delivery.failed");
        };
    }
}
