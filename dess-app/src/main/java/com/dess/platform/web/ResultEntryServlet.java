package com.dess.platform.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateRetakeCommand;
import com.dess.assessment.application.AttendanceService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultBatchService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.application.ResultSheetImportService;
import com.dess.assessment.application.ResultSheetReport;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.ResultBatchFailedException;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ResultEntryRow;
import com.dess.platform.web.view.ResultEntryView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * Bulk result entry for the candidate list of one exam session.
 *
 * <p>The page shows one row per linked candidate. A candidate who is no longer
 * eligible stays visible with the reason and cannot be scored. The whole form
 * is saved in one request, but every row is saved on its own, so a rejected row
 * leaves the other rows in place.</p>
 */
@WebServlet("/app/results/entry")
// The container limit is twice the page limit, so a slightly too large sheet still reaches
// the servlet and gets a readable message.
@MultipartConfig(maxFileSize = 2L * ResultEntryServlet.MAX_SHEET_BYTES,
        maxRequestSize = 2L * ResultEntryServlet.MAX_SHEET_BYTES + 64 * 1024)
public class ResultEntryServlet extends HttpServlet
{
    private static final String ENTRY_PATH = "/app/results/entry";

    static final int MAX_SHEET_BYTES = 1024 * 1024;

    @Inject
    private ResultBatchService resultBatchService;

    @Inject
    private ResultSheetImportService sheetImportService;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private ResultService resultService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private AttendanceService attendanceService;

    @Inject
    private CourseOfferingService courseOfferingService;

    @Inject
    private TeachingAssignmentService teachingAssignmentService;

    /**
     * @brief Renders the result entry page for the responsible professor, downloads the CSV
     *        template when requested, and refuses other users with a forbidden error.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        Web.exposeFlash(request);

        EntryContext context = loadContext(request, response);
        if (context == null)
        {
            return;
        }
        if (!isResponsibleProfessor(request, context))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("results.entry.responsibleOnly"));
            return;
        }
        if ("template".equals(Web.param(request, "action")))
        {
            downloadTemplate(response, context);
            return;
        }

        renderPage(request, response, context, Map.of(), Map.of(), null, null, null);
    }

    /**
     * @brief Saves the submitted result rows in one batch, delegating sheet imports to the
     *        import flow and redirecting with a flash on full success or re-rendering with row
     *        errors otherwise.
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

        EntryContext context = loadContext(request, response);
        if (context == null)
        {
            return;
        }
        if (!isResponsibleProfessor(request, context))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("results.entry.responsibleOnly"));
            return;
        }

        if ("importSheet".equals(Web.param(request, "action")))
        {
            importSheet(request, response, context);
            return;
        }

        Map<Long, String> statusValues = new LinkedHashMap<>();
        Map<Long, String> scoreValues = new LinkedHashMap<>();
        List<ResultEntryBatch.SubmittedRow> submitted = new ArrayList<>();

        for (long studentPersonId : context.session().candidatePersonIds())
        {
            String status = Web.param(request, "status-" + studentPersonId);
            String score = Web.param(request, "score-" + studentPersonId);

            statusValues.put(studentPersonId, status);
            scoreValues.put(studentPersonId, score);
            submitted.add(new ResultEntryBatch.SubmittedRow(studentPersonId, status, score));
        }

        ResultEntryBatch.Outcome outcome = ResultEntryBatch.save(resultBatchService,
                context.assessment().id(), context.session().id(),
                context.assessment().maximumScore(), submitted,
                Web.currentUser(request).getUsername());

        if (outcome.errors().isEmpty())
        {
            createAutomaticRetake(context);
            Web.flash(request, "success", savedMessage(outcome));
            response.sendRedirect(request.getContextPath() + ENTRY_PATH
                    + "?sessionId=" + context.session().id());
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        renderPage(request, response, context, statusValues, scoreValues, outcome, null, null);
    }

    /**
     * Imports the professor's sheet (ASM-2, point 2): the report is shown line by line, and
     * the results are saved only when every line is accepted.
     */
    private void importSheet(HttpServletRequest request, HttpServletResponse response,
                             EntryContext context)
            throws ServletException, IOException
    {
        byte[] content;
        try
        {
            content = readSheet(request);
        }
        catch (IllegalStateException exception)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderPage(request, response, context, Map.of(), Map.of(), null, null,
                    Messages.get("resultSheet.tooLarge"));
            return;
        }
        if (content == null)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderPage(request, response, context, Map.of(), Map.of(), null, null,
                    Messages.get("resultSheet.noFile"));
            return;
        }

        boolean checkOnly = "check".equals(Web.param(request, "mode"));
        try
        {
            ResultSheetReport report = checkOnly
                    ? sheetImportService.check(context.session().id(), content)
                    : sheetImportService.importSheet(context.session().id(), content,
                            Web.currentUser(request).getUsername());
            if (report.valid() && !checkOnly)
            {
                createAutomaticRetake(context);
            }
            response.setStatus(report.valid() ? HttpServletResponse.SC_OK
                    : HttpServletResponse.SC_BAD_REQUEST);
            renderPage(request, response, context, Map.of(), Map.of(), null, report, null);
        }
        catch (ResultBatchFailedException failure)
        {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            renderPage(request, response, context, Map.of(), Map.of(), null, null,
                    Messages.get("resultSheet.failed", studentName(failure.getStudentPersonId())));
        }
    }

    /**
     * @return the uploaded bytes, or null when no file was chosen
     * @throws IllegalStateException when the file is over the page limit
     */
    private static byte[] readSheet(HttpServletRequest request) throws IOException, ServletException
    {
        Part part = request.getPart("sheet");
        if (part == null || part.getSize() == 0)
        {
            return null;
        }
        if (part.getSize() > MAX_SHEET_BYTES)
        {
            throw new IllegalStateException("sheet too large");
        }
        try (InputStream input = part.getInputStream())
        {
            return input.readAllBytes();
        }
    }

    /**
     * Only the professor assigned to the course offering of this assessment
     * may enter, import or correct its grades. An administrator alone, and
     * any other professor, are refused on the server.
     */
    private boolean isResponsibleProfessor(HttpServletRequest request, EntryContext context)
    {
        var user = Web.currentUser(request);
        if (user == null || !user.hasRole(RoleCatalog.PROFESSOR))
        {
            return false;
        }
        Person person;
        try
        {
            person = peopleService.findByEmail(user.getUsername()).orElse(null);
        }
        catch (IllegalArgumentException exception)
        {
            return false;
        }
        if (person == null || !peopleService.teacherExists(person.id()))
        {
            return false;
        }
        return courseOfferingService.findByCourse(context.assessment().courseId()).stream()
                .filter(offering -> context.assessment().studentGroupId() == null
                        || offering.groupIds().contains(context.assessment().studentGroupId()))
                .anyMatch(offering -> teachingAssignmentService.findByOffering(offering.id())
                        .stream()
                        .anyMatch(assignment -> assignment.teacherPersonId() == person.id()));
    }

    /**
     * Once every candidate has a result and at least one did not validate
     * (below half, absent or excused), create the single retake assessment.
     * Its candidates are filtered by eligibility to the non-validated.
     */
    private void createAutomaticRetake(EntryContext context)
    {
        Assessment assessment = context.assessment();
        if (assessment.isRetake())
        {
            return;
        }
        Map<Long, Result> byStudent = resultService.listByAssessment(assessment.id()).stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity()));
        boolean complete = context.session().candidatePersonIds().stream()
                .allMatch(byStudent::containsKey);
        boolean hasNonValidated = context.session().candidatePersonIds().stream()
                .map(byStudent::get)
                .anyMatch(result -> result != null
                        && (result.status() != ResultStatus.SCORED
                                || result.score().multiply(java.math.BigDecimal.valueOf(2))
                                        .compareTo(assessment.maximumScore()) < 0));
        boolean retakeExists = assessmentService.list().stream()
                .anyMatch(other -> assessment.id().equals(other.retakeOf()));
        if (complete && hasNonValidated && !retakeExists)
        {
            try
            {
                assessmentService.createRetake(new CreateRetakeCommand(assessment.id(),
                        "Rattrapage " + assessment.title(), assessment.type(),
                        assessment.maximumScore(), assessment.durationMinutes()));
            }
            catch (IllegalArgumentException refused)
            {
                // Retake is now a session of the same exam: saved grades stay valid.
            }
        }
    }

    /**
     * @brief Writes the candidates of the session as a semicolon CSV template with registration
     *        numbers, names, and any existing marks into the response.
     * @param response HTTP response to write to
     * @param context loaded session, assessment, and room label
     */
    private void downloadTemplate(HttpServletResponse response, EntryContext context)
            throws IOException
    {
        Map<Long, Result> existing = resultService.listByAssessment(context.assessment().id())
                .stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity()));
        Map<Long, String> registrations = registrationNumbers();
        StringBuilder csv = new StringBuilder("matricule;nom;note\n");
        for (long studentPersonId : context.session().candidatePersonIds())
        {
            Result result = existing.get(studentPersonId);
            String note = result == null ? ""
                    : result.status() == ResultStatus.ABSENT ? "ABS"
                    : result.status() == ResultStatus.EXCUSED ? "EXC"
                    : result.score().toPlainString();
            csv.append(registrations.getOrDefault(studentPersonId, "")).append(';')
                    .append(studentName(studentPersonId).replace(';', ',')).append(';')
                    .append(note).append('\n');
        }
        byte[] content = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"notes-modele.csv\"");
        response.setContentLength(content.length);
        response.getOutputStream().write(content);
    }

    /**
     * @brief Loads the exam session, its assessment, and room label from the sessionId
     *        parameter, sending a client error and returning null when the session or
     *        assessment is missing, invalid, cancelled, or unknown.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @return the loaded context, or null after an error was sent
     */
    private EntryContext loadContext(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String rawSessionId = Web.param(request, "sessionId");

        if (rawSessionId.isEmpty())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.missingSession"));
            return null;
        }

        UUID sessionId;
        try
        {
            sessionId = UUID.fromString(rawSessionId);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return null;
        }

        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownSession"));
            return null;
        }
        if (session.isCancelled())
        {
            response.sendError(HttpServletResponse.SC_CONFLICT,
                    Messages.get("results.entry.cancelledSession"));
            return null;
        }

        Assessment assessment;
        try
        {
            assessment = assessmentService.get(session.assessmentId());
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownAssessment"));
            return null;
        }

        String roomLabel = roomService.findById(session.roomId())
                .map(room -> room.code() + " - " + room.name())
                .orElse(Messages.get("results.unknownRoom"));

        return new EntryContext(session, assessment, roomLabel);
    }

    /**
     * @brief Builds one entry row per candidate with eligibility, existing or submitted values,
     *        and batch errors, then renders the result entry view.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @param context loaded session, assessment, and room label
     * @param statusValues submitted status values by student, empty on a fresh page
     * @param scoreValues submitted score values by student, empty on a fresh page
     * @param outcome batch save outcome with per-row errors, or null
     * @param sheetReport sheet import report to show, or null
     * @param sheetError sheet import error text to show, or null
     */
    private void renderPage(HttpServletRequest request, HttpServletResponse response,
                            EntryContext context, Map<Long, String> statusValues,
                            Map<Long, String> scoreValues,
                            ResultEntryBatch.Outcome outcome,
                            ResultSheetReport sheetReport, String sheetError)
            throws ServletException, IOException
    {
        Map<Long, Result> existing = resultService.listByAssessment(context.assessment().id())
                .stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity()));

        List<ResultEntryRow> rows = new ArrayList<>();
        Map<Long, String> registrations = registrationNumbers();
        // Attendance only prefills Absent, to validate. It never
        // writes a score and never touches the result model.
        java.util.Set<Long> absentFromRollCall = attendanceService == null
                ? java.util.Set.of()
                : java.util.Set.copyOf(
                        attendanceService.absentPersonIds(context.session().id()));

        for (long studentPersonId : context.session().candidatePersonIds())
        {
            Result existingResult = existing.get(studentPersonId);
            EligibilityService.Eligibility eligibility =
                    eligibilityService.check(context.assessment().id(), studentPersonId);

            boolean prefillAbsent = existingResult == null
                    && absentFromRollCall.contains(studentPersonId);
            String statusValue = statusValues.containsKey(studentPersonId)
                    ? statusValues.get(studentPersonId)
                    : existingResult == null
                            ? prefillAbsent ? ResultStatus.ABSENT.name() : ""
                            : existingResult.status().name();
            String scoreValue = scoreValues.containsKey(studentPersonId)
                    ? scoreValues.get(studentPersonId)
                    : existingResult == null || existingResult.score() == null
                            ? "" : existingResult.score().toPlainString();

            ResultStatus selectedStatus = parseStatus(statusValue);
            if (existingResult != null && selectedStatus == null)
            {
                selectedStatus = existingResult.status();
            }

            ResultEntryBatch.RowError error = outcome == null
                    ? null : outcome.errors().get(studentPersonId);

            String note = existingResult == null
                    ? prefillAbsent
                            ? Messages.get("attendance.results.prefillAbsent") : ""
                    : Messages.get("results.entry.existingResult");
            if (outcome != null)
            {
                if (outcome.saved().contains(studentPersonId))
                {
                    note = Messages.get("results.entry.savedNote");
                }
                else if (outcome.unchanged().contains(studentPersonId))
                {
                    note = Messages.get("results.entry.unchangedNote");
                }
            }

            rows.add(new ResultEntryRow(studentPersonId, studentName(studentPersonId),
                    eligibility.eligible(),
                    eligibility.eligible() ? ""
                            : eligibilityReason(eligibility, studentPersonId),
                    eligibility.eligible()
                            ? statusOptions(selectedStatus, existingResult == null)
                            : List.of(),
                    scoreValue,
                    error == null ? "" : error.statusMessage(),
                    error == null ? "" : error.scoreMessage(),
                    error == null ? "" : error.message(),
                    note,
                    existingResult == null ? "" : existingResult.id().toString())
                    .withRegistrationNumber(registrations.get(studentPersonId)));
        }

        ResultEntryView view = new ResultEntryView(context.session().id().toString(),
                sessionLabel(context), ResultPresentation.plain(context.assessment().maximumScore()),
                rows,
                outcome == null ? 0 : outcome.saved().size(),
                outcome == null ? 0 : outcome.errors().size())
                .withSheet(sheetReport, sheetError);

        Views.render(request, response, view);
    }

    /** Registration numbers by person id, read once per page. */
    private Map<Long, String> registrationNumbers()
    {
        if (peopleService == null)
        {
            return Map.of();
        }
        return peopleService.listStudentsIncludingInactive().stream()
                .collect(Collectors.toMap(StudentProfile::personId,
                        StudentProfile::registrationNumber, (first, second) -> first));
    }

    /**
     * @brief Returns the full name of a student person, or a localized fallback carrying the
     *        person id when no name is stored.
     * @param studentPersonId student person to name
     * @return the full name, or the fallback text
     */
    private String studentName(long studentPersonId)
    {
        return peopleService.findById(studentPersonId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", studentPersonId));
    }

    /**
     * @brief Returns the localized reason a candidate is not eligible, falling back to a
     *        generic ineligible message when no specific reason exists.
     * @param eligibility eligibility result to explain
     * @param studentPersonId student the reason is about
     * @return the localized ineligibility reason
     */
    private static String eligibilityReason(EligibilityService.Eligibility eligibility,
                                            long studentPersonId)
    {
        String reasons = EligibilityPresentation.reasonMessages(eligibility, studentPersonId);
        return reasons.isEmpty()
                ? Messages.get("results.entry.ineligible")
                : Messages.get("results.entry.notEligible", reasons);
    }

    /**
     * @brief Builds the status options for a row, including a blank not-entered option when
     *        allowed and marking the selected status.
     * @param selected status to mark selected, or null
     * @param allowBlank whether a blank not-entered option is offered
     * @return the selectable status options
     */
    private static List<Option> statusOptions(ResultStatus selected, boolean allowBlank)
    {
        List<Option> options = new ArrayList<>();
        if (allowBlank)
        {
            options.add(Option.of("", Messages.get("results.progress.notEntered"),
                    selected == null));
        }
        options.add(Option.of(ResultStatus.SCORED.name(),
                ResultPresentation.statusLabel(ResultStatus.SCORED),
                selected == ResultStatus.SCORED));
        options.add(Option.of(ResultStatus.ABSENT.name(),
                ResultPresentation.statusLabel(ResultStatus.ABSENT),
                selected == ResultStatus.ABSENT));
        options.add(Option.of(ResultStatus.EXCUSED.name(),
                ResultPresentation.statusLabel(ResultStatus.EXCUSED),
                selected == ResultStatus.EXCUSED));
        return options;
    }

    /**
     * @brief Parses a submitted status name into a ResultStatus, returning null for blank or
     *        unknown values.
     * @param value submitted status text
     * @return the parsed status, or null
     */
    private static ResultStatus parseStatus(String value)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        try
        {
            return ResultStatus.valueOf(value.trim());
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @brief Formats the session label from the assessment title, room, and start and end
     *        moments.
     * @param context loaded session, assessment, and room label
     * @return the formatted session label
     */
    private static String sessionLabel(EntryContext context)
    {
        return Messages.get("results.entry.sessionLabel",
                context.assessment().title(), context.roomLabel(),
                Web.moment(context.session().startsAt()),
                Web.moment(context.session().endsAt()));
    }

    /**
     * @brief Returns the success flash text reporting how many rows were saved, or that nothing
     *        was saved.
     * @param outcome batch save outcome
     * @return the localized saved-count message
     */
    private static String savedMessage(ResultEntryBatch.Outcome outcome)
    {
        int saved = outcome.saved().size();
        return saved == 0
                ? Messages.get("results.entry.nothingSaved")
                : Messages.get("results.entry.savedMessage",
                        Messages.count(saved, "results.entry.result.one",
                                "results.entry.result.many"));
    }

    private record EntryContext(ExamSession session, Assessment assessment, String roomLabel)
    {
    }
}
