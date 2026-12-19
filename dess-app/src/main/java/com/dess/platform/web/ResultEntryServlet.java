package com.dess.platform.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.ResultStatus;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.presentation.EligibilityPresentation;
import com.dess.people.application.PeopleService;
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
public class ResultEntryServlet extends HttpServlet
{
    private static final String ENTRY_PATH = "/app/results/entry";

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

        renderPage(request, response, context, Map.of(), Map.of(), null);
    }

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

        ResultEntryBatch.Outcome outcome = ResultEntryBatch.save(resultService,
                context.assessment().id(), context.session().id(),
                context.assessment().maximumScore(), submitted,
                Web.currentUser(request).getUsername());

        if (outcome.errors().isEmpty())
        {
            Web.flash(request, "success", savedMessage(outcome));
            response.sendRedirect(request.getContextPath() + ENTRY_PATH
                    + "?sessionId=" + context.session().id());
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        renderPage(request, response, context, statusValues, scoreValues, outcome);
    }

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

    private void renderPage(HttpServletRequest request, HttpServletResponse response,
                            EntryContext context, Map<Long, String> statusValues,
                            Map<Long, String> scoreValues,
                            ResultEntryBatch.Outcome outcome)
            throws ServletException, IOException
    {
        Map<Long, Result> existing = resultService.listByAssessment(context.assessment().id())
                .stream()
                .collect(Collectors.toMap(Result::studentPersonId, Function.identity()));

        List<ResultEntryRow> rows = new ArrayList<>();
        Map<Long, String> registrations = registrationNumbers();

        for (long studentPersonId : context.session().candidatePersonIds())
        {
            Result existingResult = existing.get(studentPersonId);
            EligibilityService.Eligibility eligibility =
                    eligibilityService.check(context.assessment().id(), studentPersonId);

            String statusValue = statusValues.containsKey(studentPersonId)
                    ? statusValues.get(studentPersonId)
                    : existingResult == null ? "" : existingResult.status().name();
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
                    ? "" : Messages.get("results.entry.existingResult");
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
                outcome == null ? 0 : outcome.errors().size());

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

    private String studentName(long studentPersonId)
    {
        return peopleService.findById(studentPersonId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", studentPersonId));
    }

    private static String eligibilityReason(EligibilityService.Eligibility eligibility,
                                            long studentPersonId)
    {
        String reasons = EligibilityPresentation.reasonMessages(eligibility, studentPersonId);
        return reasons.isEmpty()
                ? Messages.get("results.entry.ineligible")
                : Messages.get("results.entry.notEligible", reasons);
    }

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

    private static String sessionLabel(EntryContext context)
    {
        return Messages.get("results.entry.sessionLabel",
                context.assessment().title(), context.roomLabel(),
                Web.moment(context.session().startsAt()),
                Web.moment(context.session().endsAt()));
    }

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
