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
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SeatingRow;
import com.dess.platform.web.view.SeatingView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Seating list of one exam session.
 *
 * <p>Assigning a seat is a write action; reading the list is open to every
 * signed-in user. The list is printable with the browser.</p>
 */
@WebServlet("/app/exam-sessions/seating")
public class SeatingServlet extends HttpServlet
{
    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private AuthorizationService authorizationService;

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
        showPage(request, response, Web.form(), Map.of());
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

        String action = Web.param(request, "action");

        if ("assignSeat".equals(action))
        {
            assignSeat(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                Messages.get("error.unknownAction"));
    }

    private void assignSeat(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId", "personId", "seatNumber");
        Map<String, String> errors = Web.errors();

        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");
        Long personId = parsePersonId(form.get("personId"), errors, "personId");
        Integer seatNumber = parseSeatNumber(form.get("seatNumber"), errors, "seatNumber");

        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors);
            return;
        }

        try
        {
            examSessionService.assignSeat(sessionId, personId, seatNumber);
            Web.flash(request, "success", Messages.get("seating.assigned", seatNumber));
            Web.redirect(request, response,
                    "/app/exam-sessions/seating?sessionId=" + sessionId);
        }
        catch (ExamSessionConflictException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors);
        }
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        UUID sessionId = parseSessionId(request, response);
        if (sessionId == null)
        {
            return;
        }

        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownSession"));
            return;
        }

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());
        String roomLabel = roomService.findById(session.roomId())
                .map(room -> room.code() + " - " + room.name())
                .orElse(Messages.get("seating.unknownRoom"));
        String sessionLabel = Messages.get("results.entry.sessionLabel",
                AssessmentPresentation.label(session.assessmentId(), assessmentLabels),
                roomLabel, Web.moment(session.startsAt()), Web.moment(session.endsAt()));

        Map<Long, String> registrations = registrations();
        List<Option> candidates = session.candidatePersonIds().stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId, registrations),
                        String.valueOf(personId).equals(seatForm.get("personId"))))
                .toList();

        List<SeatingRow> seats = examSessionService.seatingList(sessionId).stream()
                .map(seat -> new SeatingRow(seat.seatNumber(), seat.personId(),
                        personName(seat.personId(), registrations)))
                .toList();

        SeatingView view = new SeatingView(sessionId.toString(), sessionLabel, candidates,
                seats, Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                seatForm, seatErrors);

        Views.render(request, response, view);
    }

    private UUID parseSessionId(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String value = Web.param(request, "sessionId");
        if (value == null || value.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.missingSession"));
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return null;
        }
    }

    private Long parsePersonId(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("seating.chooseCandidateError"));
            return null;
        }
        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("seating.chooseCandidateError"));
            return null;
        }
    }

    private Integer parseSeatNumber(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, Messages.get("seating.enterSeatNumber"));
            return null;
        }
        try
        {
            int seatNumber = Integer.parseInt(value);
            if (seatNumber <= 0)
            {
                errors.put(field, Messages.get("seating.seatPositive"));
                return null;
            }
            return seatNumber;
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, Messages.get("seating.enterSeatNumber"));
            return null;
        }
    }

    /**
     * @return registration number by person, to tell students with the same name apart
     *         without showing the internal person number
     */
    private Map<Long, String> registrations()
    {
        if (peopleService == null)
        {
            return Map.of();
        }
        return peopleService.listStudents().stream()
                .collect(Collectors.toMap(StudentProfile::personId,
                        StudentProfile::registrationNumber, (first, second) -> first));
    }

    private String personName(long personId, Map<Long, String> registrations)
    {
        String registration = registrations.get(personId);
        String fallback = Messages.get("seating.candidate",
                registration == null ? "" : registration).trim();
        if (peopleService == null)
        {
            return fallback;
        }
        String suffix = registration == null ? "" : " (" + registration + ")";
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName() + suffix)
                .orElse(fallback);
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, seatForm, seatErrors);
    }
}
