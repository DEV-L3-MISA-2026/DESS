package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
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

import com.dess.assessment.application.ExamSessionService;
import com.dess.platform.web.view.ExaminationsView;
import com.dess.platform.web.view.SessionRow;
import com.dess.platform.web.view.TimetableRoomGroup;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * Exam timetable for one day, grouped by room.
 *
 * <p>Read-only for now. Sessions are created by the exam scheduling
 * flow; this page shows one day at a time and states which day it is.
 * The day's sessions come from a single query.</p>
 */
@WebServlet("/app/examinations")
public class ExaminationsServlet extends HttpServlet
{
    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private RoomService roomService;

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
        showPage(request, response);
    }

    private void showPage(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        LocalDate day = parseDay(Web.param(request, "day"));

        Map<UUID, String> roomLabels = roomService.findAll().stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));

        Map<String, List<SessionRow>> byRoom = examSessionService.findByDay(day).stream()
                .map(session -> new SessionRow(
                        Web.moment(session.startsAt()),
                        Web.moment(session.endsAt()),
                        roomLabels.getOrDefault(session.roomId(),
                                Messages.get("examinations.unknownRoom")),
                        session.candidatePersonIds().size(),
                        session.invigilatorPersonIds().size()))
                .collect(Collectors.groupingBy(SessionRow::getRoom,
                        LinkedHashMap::new, Collectors.toList()));

        List<TimetableRoomGroup> groups = byRoom.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new TimetableRoomGroup(entry.getKey(), entry.getValue()))
                .toList();

        ExaminationsView view = new ExaminationsView(day, groups);

        Views.render(request, response, view);
    }

    private LocalDate parseDay(String value)
    {
        if (value == null || value.isBlank())
        {
            return LocalDate.now(ZoneOffset.UTC);
        }
        try
        {
            return LocalDate.parse(value);
        }
        catch (DateTimeParseException exception)
        {
            return LocalDate.now(ZoneOffset.UTC);
        }
    }
}
