package com.dess.platform.web;

import java.io.IOException;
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
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.Result;
import com.dess.assessment.exception.AssessmentNotFoundException;
import com.dess.assessment.exception.ResultNotFoundException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.ResultCorrectionRow;
import com.dess.platform.web.view.ResultDetailView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * One stored result and its correction trail.
 *
 * <p>The page is read-only. It shows the value the server stored, who entered it,
 * when it was last changed and every correction in order, so a mark can be
 * explained months later. Entry and correction stay on the session entry page.</p>
 */
@WebServlet("/app/results/detail")
public class ResultDetailServlet extends HttpServlet
{
    @Inject
    private ResultService resultService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET for one result: requires assessment read permission, validates the result id, and renders the stored result with its correction trail read-only.
     * @param request current request, used for the id parameter
     * @param response current response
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

        String rawId = Web.param(request, "id");
        if (rawId.isEmpty())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.detail.missingId"));
            return;
        }

        UUID resultId;
        try
        {
            resultId = UUID.fromString(rawId);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.detail.invalidId"));
            return;
        }

        ResultService.ResultDetail detail;
        try
        {
            detail = resultService.detail(resultId);
        }
        catch (ResultNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.detail.unknownResult"));
            return;
        }

        Result result = detail.result();

        Assessment assessment;
        try
        {
            assessment = assessmentService.get(result.assessmentId());
        }
        catch (AssessmentNotFoundException exception)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownAssessment"));
            return;
        }

        List<ResultCorrectionRow> corrections = detail.corrections().stream()
                .map(correction -> new ResultCorrectionRow(
                        Web.moment(correction.correctedAt()),
                        correction.correctedBy(),
                        ResultPresentation.valueLabel(correction.previousScore(),
                                correction.previousStatus()),
                        ResultPresentation.valueLabel(correction.newScore(),
                                correction.newStatus())))
                .toList();

        ResultDetailView view = new ResultDetailView(
                result.id().toString(),
                assessment.title(),
                studentName(result.studentPersonId()),
                result.studentPersonId(),
                ResultPresentation.statusBadge(result.status()),
                ResultPresentation.scoreLabel(result, assessment.maximumScore()),
                result.enteredBy(),
                Web.moment(result.enteredAt()),
                Web.moment(result.updatedAt()),
                corrections);

        view.withRegistrationNumber(registrationNumbers().get(result.studentPersonId()));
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
     * @brief Resolves a student person id to a trimmed display name, falling back to a person message carrying the id.
     * @param studentPersonId person id of the student
     * @return the display name or the fallback message
     */
    private String studentName(long studentPersonId)
    {
        return peopleService.findById(studentPersonId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isEmpty())
                .orElse(Messages.get("results.entry.person", studentPersonId));
    }
}
