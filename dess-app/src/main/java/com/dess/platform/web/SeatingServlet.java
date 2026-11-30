package com.dess.platform.web;

import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SeatingRow;
import com.dess.platform.web.view.SeatingView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Seating list of one exam session.
 *
 * <p>Assigning a seat is a write action; reading the list is open to every
 * signed-in user. The list is printable with the browser.</p>
 */
@WebServlet("/app/exam-sessions/seating")
public class SeatingServlet extends HttpServlet
{
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);
        showPage(request, response, Web.form(), Map.of());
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

        if ("assignSeat".equals(action))
        {
            assignSeat(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
    }

    private void assignSeat(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form();
        form.put("sessionId", Web.param(request, "sessionId"));
        form.put("personId", Web.param(request, "personId"));
        form.put("seatNumber", Web.param(request, "seatNumber"));
        Map<String, String> errors = new LinkedHashMap<>();

        UUID sessionId = parseUuid(form.get("sessionId"), "session", errors, "sessionId");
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
            Web.flash(request, "success", "Seat " + seatNumber + " was assigned.");
            response.sendRedirect(request.getContextPath()
                    + "/app/exam-sessions/seating?sessionId=" + sessionId);
        }
        catch (ExamSessionConflictException exception)
        {
            errors.put("form", exception.getMessage());
            renderError(request, response, form, errors);
        }
        catch (IllegalArgumentException exception)
        {
            errors.putIfAbsent("form", exception.getMessage());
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
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown session.");
            return;
        }

        Map<UUID, String> assessmentLabels =
                AssessmentPresentation.labels(assessmentService.list());
        String roomLabel = roomService.findById(session.roomId())
                .map(room -> room.code() + " - " + room.name())
                .orElse("Unknown room");
        String sessionLabel = AssessmentPresentation.label(session.assessmentId(),
                assessmentLabels) + " - " + roomLabel + " - "
                + DATE_TIME.format(session.startsAt().withOffsetSameInstant(ZoneOffset.UTC))
                + " to "
                + DATE_TIME.format(session.endsAt().withOffsetSameInstant(ZoneOffset.UTC))
                + " UTC";

        List<Option> candidates = session.candidatePersonIds().stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        "Candidate " + personId,
                        String.valueOf(personId).equals(seatForm.get("personId"))))
                .toList();

        List<SeatingRow> seats = examSessionService.seatingList(sessionId).stream()
                .map(seat -> new SeatingRow(seat.seatNumber(), seat.personId()))
                .toList();

        SeatingView view = new SeatingView(sessionId.toString(), sessionLabel, candidates,
                seats, canWrite(request), seatForm, seatErrors);

        Views.render(request, response, view);
    }

    private UUID parseSessionId(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String value = Web.param(request, "sessionId");
        if (value == null || value.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing session id.");
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid session id.");
            return null;
        }
    }

    private UUID parseUuid(String value, String label, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, "Enter the " + label + " id.");
            return null;
        }
        try
        {
            return UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            errors.put(field, "Enter a valid " + label + " id.");
            return null;
        }
    }

    private Long parsePersonId(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, "Choose a candidate.");
            return null;
        }
        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, "Choose a candidate.");
            return null;
        }
    }

    private Integer parseSeatNumber(String value, Map<String, String> errors, String field)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, "Enter a seat number.");
            return null;
        }
        try
        {
            int seatNumber = Integer.parseInt(value);
            if (seatNumber <= 0)
            {
                errors.put(field, "Seat number must be positive.");
                return null;
            }
            return seatNumber;
        }
        catch (NumberFormatException exception)
        {
            errors.put(field, "Enter a seat number.");
            return null;
        }
    }

    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> seatForm, Map<String, String> seatErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showPage(request, response, seatForm, seatErrors);
    }

    private boolean canWrite(HttpServletRequest request)
    {
        var user = Web.currentUser(request);

        return user != null && authorizationService.isPermitted(user.toAccount(),
                RoleCatalog.ACADEMIC_WRITE);
    }
}
