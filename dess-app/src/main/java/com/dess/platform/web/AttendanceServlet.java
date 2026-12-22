package com.dess.platform.web;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.AttendanceService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ActualSeat;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AttendanceHistoryEntry;
import com.dess.assessment.domain.AttendanceRecord;
import com.dess.assessment.domain.AttendanceSessionState;
import com.dess.assessment.domain.AttendanceStatus;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.AttendanceView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * Professor attendance for one session they invigilate: QR scan,
 * short code, manual roll call, live counters, placement mode,
 * real seats, closure and history.
 *
 * <p>Only the invigilator of the session may open it. A scan of a
 * session sharing the room is accepted for its own session and the
 * answer names that exam and level. Manual search, printable list
 * and code entry always stay available when the camera is blocked.</p>
 */
@WebServlet({"/app/professor/attendance", "/app/exam-sessions/attendance"})
public class AttendanceServlet extends HttpServlet
{
    @Inject
    private PeopleService peopleService;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private AttendanceService attendanceService;

    @Inject
    private RoomService roomService;

    @Inject
    private CourseService courseService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private com.dess.assessment.application.AssessmentHierarchyService hierarchyService;

    /**
     * @brief Exposes flash, authorizes the session invigilator or admin, then writes live counters as JSON when format is counters and otherwise renders the attendance view.
     * @param request current request, carrying sessionId and format
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);
        Context context = authorize(request, response);
        if (context == null)
        {
            return;
        }
        if ("counters".equals(Web.param(request, "format")))
        {
            AttendanceService.Counters counters =
                    attendanceService.counters(context.session().id());
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"expected\":" + counters.expected()
                    + ",\"present\":" + counters.present()
                    + ",\"late\":" + counters.late()
                    + ",\"absent\":" + counters.absent()
                    + ",\"notCalled\":" + counters.notCalled()
                    + ",\"copies\":" + counters.copies() + "}");
            return;
        }
        render(request, response, context);
    }

    /**
     * @brief Authorizes the session, dispatches the scan, code, manual, mode, seat, clearSeat or close action, flashes the outcome or error, and redirects back to the attendance page.
     * @param request current request, carrying action and form fields
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");
        Context context = authorize(request, response);
        if (context == null)
        {
            return;
        }
        ExamSession session = context.session();
        String actor = context.user().getUsername();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        String action = Web.param(request, "action");
        try
        {
            switch (action)
            {
                case "scan" -> flashOutcome(request, context,
                        attendanceService.scan(session.id(),
                                Web.param(request, "token"), actor, now));
                case "code" -> flashOutcome(request, context,
                        attendanceService.markByCode(session.id(),
                                Web.param(request, "code"), actor, now));
                case "manual" -> manual(request, context, now);
                case "mode" ->
                {
                    attendanceService.setPlacementMode(session.id(),
                            PlacementMode.valueOf(Web.param(request, "placementMode")),
                            actor);
                    Web.flash(request, "success", Messages.get("attendance.result.mode"));
                }
                case "seat" -> seat(request, context, now);
                case "clearSeat" ->
                {
                    long personId = Long.parseLong(Web.param(request, "personId"));
                    attendanceService.clearActualSeat(session.id(), personId, actor, now);
                    Web.flash(request, "success", Messages.get(
                            "attendance.result.seatCleared", personName(personId)));
                }
                case "close" -> close(request, context, now);
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        }
        catch (IllegalArgumentException exception)
        {
            String message = exception.getMessage() == null ? "" : exception.getMessage();
            if (message.contains("attendance not started"))
            {
                Web.flash(request, "error", Messages.get(
                        "attendance.error.notStarted",
                        Web.moment(session.startsAt())));
            }
            else if (message.contains("reason is required"))
            {
                Web.flash(request, "error", Messages.get("attendance.error.reason"));
            }
            else if (message.contains("seat"))
            {
                Web.flash(request, "error",
                        Messages.get("attendance.error.seat", message));
            }
            else
            {
                Web.flash(request, "error", Messages.get("attendance.result.invalid"));
            }
        }
        if (!response.isCommitted())
        {
            response.sendRedirect(request.getContextPath()
                    + (context.admin() ? "/app/exam-sessions/attendance?sessionId="
                            : "/app/professor/attendance?sessionId=")
                    + session.id());
        }
    }

    /**
     * @brief Marks a person manually with the submitted status and reason through the attendance service and flashes a success message.
     * @param request current request, carrying personId, status and reason
     * @param context authorized session and user context
     * @param now timestamp recorded for the mark
     */
    private void manual(HttpServletRequest request, Context context, OffsetDateTime now)
    {
        long personId = Long.parseLong(Web.param(request, "personId"));
        AttendanceStatus status =
                AttendanceStatus.valueOf(Web.param(request, "status"));
        AttendanceRecord record = attendanceService.markManual(
                context.session().id(), personId, status,
                context.user().getUsername(), now, Web.param(request, "reason"));
        Web.flash(request, "success", Messages.get("attendance.result.manual",
                personName(personId), statusLabel(status), time(record.markedAt())));
    }

    /**
     * @brief Changes the actual seat of a person to the submitted seat number and flashes a success message.
     * @param request current request, carrying personId and seatNumber
     * @param context authorized session and user context
     * @param now timestamp recorded for the change
     */
    private void seat(HttpServletRequest request, Context context, OffsetDateTime now)
    {
        long personId = Long.parseLong(Web.param(request, "personId"));
        int seatNumber = Integer.parseInt(Web.param(request, "seatNumber"));
        attendanceService.changeActualSeat(context.session().id(), personId, seatNumber,
                context.user().getUsername(), context.professorPersonId(), now);
        Web.flash(request, "success", Messages.get("attendance.result.seatChanged",
                personName(personId), seatNumber));
    }

    /**
     * @brief Closes attendance only when confirmClose is on, flashing an error when unconfirmed and a success message with the copies count after closing.
     * @param request current request, carrying the confirmClose flag
     * @param context authorized session and user context
     * @param now timestamp recorded for the closure
     */
    private void close(HttpServletRequest request, Context context, OffsetDateTime now)
    {
        if (!"on".equals(Web.param(request, "confirmClose")))
        {
            Web.flash(request, "error", Messages.get("attendance.error.confirm"));
            return;
        }
        attendanceService.close(context.session().id(),
                context.user().getUsername(), now);
        Web.flash(request, "success", Messages.get("attendance.result.closedDone",
                attendanceService.counters(context.session().id()).copies()));
    }

    /**
     * @brief Flashes the localized success or error message matching the mark outcome kind, naming the target session exam and seat where relevant.
     * @param request current request receiving the flash message
     * @param context authorized context used as fallback session
     * @param outcome result of a scan or code marking
     */
    private void flashOutcome(HttpServletRequest request, Context context,
                              AttendanceService.MarkOutcome outcome)
    {
        switch (outcome.kind())
        {
            case ACCEPTED ->
            {
                AttendanceRecord record = outcome.record();
                ExamSession target = examSessionService.findById(record.sessionId())
                        .orElse(context.session());
                String base = Messages.get(
                        record.status() == AttendanceStatus.LATE
                                ? "attendance.result.late" : "attendance.result.accepted",
                        personName(record.personId()), groupLabel(target, record.personId()),
                        assessmentTitle(target), time(record.markedAt()));
                Web.flash(request, "success", base + " " + seatSentence(target,
                        record.personId()));
            }
            case ALREADY_PRESENT ->
            {
                AttendanceRecord record = outcome.record();
                ExamSession target = examSessionService.findById(record.sessionId())
                        .orElse(context.session());
                Web.flash(request, "error", Messages.get("attendance.result.already",
                        personName(record.personId()), time(record.markedAt()),
                        groupLabel(target, record.personId()), assessmentTitle(target)));
            }
            case OTHER_SESSION ->
            {
                String title = outcome.tokenSessionId() == null ? ""
                        : examSessionService.findById(outcome.tokenSessionId())
                                .map(this::assessmentTitle).orElse("");
                Web.flash(request, "error",
                        Messages.get("attendance.result.otherSession", title));
            }
            case EXPIRED -> Web.flash(request, "error",
                    Messages.get("attendance.result.expired"));
            case CLOSED -> Web.flash(request, "error",
                    Messages.get("attendance.result.closed"));
            case INVALID -> Web.flash(request, "error",
                    Messages.get("attendance.result.invalid"));
        }
    }

    /**
     * @brief Returns the localized sentence describing free placement or the proposed seat of the person in the target session.
     * @param target session that accepted the mark, which may differ from the scanned session
     * @param personId marked person id
     * @return seat sentence for the flash message
     */
    private String seatSentence(ExamSession target, long personId)
    {
        AttendanceSessionState state = attendanceService.state(target.id());
        if (state.placementMode() == PlacementMode.FREE)
        {
            return Messages.get("attendance.result.freeSeat");
        }
        Integer seat = proposedSeat(target.id(), personId);
        return seat == null ? Messages.get("attendance.student.seatUnknown")
                : Messages.get("attendance.result.seat", seat);
    }

    /**
     * @brief Builds the attendance view with candidates, seat cells, history, counters and access flags for the authorized context and renders it.
     * @param request current request
     * @param response current response
     * @param context authorized session and user context
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
                        Context context) throws ServletException, IOException
    {
        ExamSession session = context.session();
        Map<UUID, Assessment> assessments = assessmentService.list().stream()
                .collect(Collectors.toMap(Assessment::id, Function.identity(),
                        (first, second) -> first));
        Map<UUID, Course> courses = courseService.list().stream()
                .collect(Collectors.toMap(Course::id, Function.identity(),
                        (first, second) -> first));
        Assessment assessment = assessments.get(session.assessmentId());
        Room room = roomService.findById(session.roomId()).orElse(null);
        AttendanceSessionState state = attendanceService.state(session.id());
        AttendanceService.Counters counters = attendanceService.counters(session.id());
        Map<Long, AttendanceRecord> records =
                attendanceService.recordsByPerson(session.id());
        Map<Long, Integer> proposed = new HashMap<>();
        examSessionService.seatingList(session.id())
                .forEach(seat -> proposed.put(seat.personId(), seat.seatNumber()));
        Map<Long, ActualSeat> actual = attendanceService.actualSeatsByPerson(session.id());

        SeatingPlanBuilder builder = new SeatingPlanBuilder(peopleService,
                groupEnrollmentService, studentGroupService);
        List<ExamSession> shared = examSessionService.sharedRoomSessions(session.id());
        Map<UUID, String> labels = AssessmentPresentation.labels(
                List.copyOf(assessments.values()));
        Map<Long, String> groupByPerson = new HashMap<>();
        builder.candidateInfos(shared, assessments, labels).stream()
                .filter(info -> info.sessionId().equals(session.id()))
                .forEach(info -> groupByPerson.put(info.personId(), info.groupLabel()));

        List<AttendanceView.CandidateRow> candidates = session.candidatePersonIds()
                .stream()
                .map(personId ->
                {
                    AttendanceRecord record = records.get(personId);
                    String name = personName(personId);
                    String group = groupByPerson.getOrDefault(personId, "");
                    String proposedSeat = state.placementMode() == PlacementMode.FREE
                            ? Messages.get("attendance.seat.freePlacement")
                            : proposed.containsKey(personId)
                                    ? String.valueOf(proposed.get(personId))
                                    : Messages.get("attendance.seat.none");
                    String actualSeat = actual.containsKey(personId)
                            ? String.valueOf(actual.get(personId).seatNumber())
                            : Messages.get("attendance.seat.none");
                    return new AttendanceView.CandidateRow(personId, name, group,
                            record == null
                                    ? Messages.get("attendance.status.notCalled")
                                    : statusLabel(record.status()),
                            record == null ? "not-called"
                                    : record.status().name().toLowerCase(),
                            record == null ? "" : time(record.markedAt()),
                            proposedSeat, actualSeat,
                            (name + " " + group).toLowerCase(java.util.Locale.ROOT));
                })
                .sorted(Comparator.comparing(AttendanceView.CandidateRow::name,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<AttendanceView.SeatCell> seats = seatCells(session, shared, room, labels);
        List<String> history = attendanceService.history(session.id()).stream()
                .limit(30)
                .map(this::historyLine)
                .toList();
        String sharedLabel = shared.size() > 1
                ? Messages.get("seating.sharedRoomCount", shared.size()) : "";
        String closedLabel = state.isClosed()
                ? Messages.get("attendance.closed", Web.moment(state.closedAt()),
                        state.closedBy())
                : "";

        Views.render(request, response, new AttendanceView(session.id().toString(),
                assessment == null ? Messages.get("student.unknownAssessment")
                        : assessment.title(),
                courseLabel(courses, assessment),
                room == null ? Messages.get("student.unknownRoom")
                        : room.code() + " - " + room.name(),
                Web.moment(session.startsAt()), Web.moment(session.endsAt()),
                state.placementMode().name(), state.isClosed(), closedLabel,
                counters.expected(), counters.present(), counters.late(),
                counters.absent(), counters.notCalled(), counters.copies(),
                candidates, seats, history, sharedLabel)
                .withAccess(context.admin(),
                        !OffsetDateTime.now(ZoneOffset.UTC)
                                .isBefore(session.startsAt()),
                        Messages.get("attendance.error.notStarted",
                                Web.moment(session.startsAt()))));
    }

    /**
     * @brief Builds seat cells for the room layout, marking blocked seats, occupied seats across shared-room sessions, and free seats.
     * @param session current session, used for the fallback layout capacity
     * @param shared sessions sharing the room
     * @param room room providing the layout, may be null
     * @param labels assessment labels by session id for shared sessions
     * @return seat cells in layout order
     */
    private List<AttendanceView.SeatCell> seatCells(ExamSession session,
                                                    List<ExamSession> shared,
                                                    Room room,
                                                    Map<UUID, String> labels)
    {
        RoomLayout layout = room == null
                ? RoomLayout.defaultForCapacity(
                        Math.max(1, session.candidatePersonIds().size()))
                : room.effectiveLayout();
        Map<Integer, String> occupantLabel = new LinkedHashMap<>();
        Map<Integer, Long> occupantPerson = new HashMap<>();
        Map<Integer, String> occupantSession = new HashMap<>();
        for (ExamSession other : shared)
        {
            boolean assigned = attendanceService.state(other.id()).placementMode()
                    == PlacementMode.ASSIGNED;
            Map<Long, Integer> effective = new HashMap<>();
            if (assigned)
            {
                for (SeatAssignment seat : examSessionService.seatingList(other.id()))
                {
                    effective.put(seat.personId(), seat.seatNumber());
                }
            }
            for (ActualSeat seat : attendanceService.actualSeats(other.id()))
            {
                effective.put(seat.personId(), seat.seatNumber());
            }
            String label = AssessmentPresentation.label(other.assessmentId(), labels);
            effective.forEach((personId, seatNumber) ->
            {
                occupantLabel.put(seatNumber, personName(personId));
                occupantPerson.put(seatNumber, personId);
                occupantSession.put(seatNumber, shared.size() > 1 ? label : "");
            });
        }
        List<AttendanceView.SeatCell> cells = new ArrayList<>();
        for (RoomLayout.SeatPosition position : layout.positions())
        {
            int number = position.seatNumber();
            if (layout.isBlocked(number))
            {
                cells.add(new AttendanceView.SeatCell(number, "blocked", "", "", 0));
            }
            else if (occupantLabel.containsKey(number))
            {
                cells.add(new AttendanceView.SeatCell(number, "occupied",
                        occupantLabel.get(number), occupantSession.get(number),
                        occupantPerson.get(number)));
            }
            else
            {
                cells.add(new AttendanceView.SeatCell(number, "free",
                        Messages.get("attendance.seat.free"), "", 0));
            }
        }
        return cells;
    }

    /**
     * @brief Formats one attendance history entry as a single line with time, action, person, status and seat changes, reason and actor when present.
     * @param entry history entry to format
     * @return single-line history text
     */
    private String historyLine(AttendanceHistoryEntry entry)
    {
        StringBuilder line = new StringBuilder(Web.moment(entry.createdAt()));
        String actionKey = "attendance.history.action." + entry.action();
        String actionLabel = Messages.get(actionKey);
        line.append(" · ").append(actionLabel.equals(actionKey)
                ? entry.action() : actionLabel);
        if (entry.personId() != null)
        {
            line.append(" · ").append(personName(entry.personId()));
        }
        if (entry.oldStatus() != null || entry.newStatus() != null)
        {
            line.append(" · ")
                    .append(entry.oldStatus() == null ? "-" : statusLabel(entry.oldStatus()))
                    .append(" -> ")
                    .append(entry.newStatus() == null ? "-" : statusLabel(entry.newStatus()));
        }
        if (entry.proposedSeat() != null || entry.oldActualSeat() != null
                || entry.newActualSeat() != null)
        {
            line.append(" · ").append(Messages.get("attendance.column.proposedSeat"))
                    .append(" ").append(entry.proposedSeat() == null
                            ? "-" : entry.proposedSeat())
                    .append(", ").append(Messages.get("attendance.column.actualSeat"))
                    .append(" ").append(entry.oldActualSeat() == null
                            ? "-" : entry.oldActualSeat())
                    .append(" -> ").append(entry.newActualSeat() == null
                            ? "-" : entry.newActualSeat());
        }
        if (entry.reason() != null && !entry.reason().isBlank())
        {
            line.append(" · ").append(entry.reason());
        }
        line.append(" · ").append(entry.actor());
        return line.toString();
    }

    /**
     * @brief Resolves the session id and returns the authorized context for an admin in scope or the session invigilator, or sends an error response and returns null.
     * @param request current request, carrying sessionId and the signed-in user
     * @param response response used for error sends
     * @return authorized context, or null when an error was already sent
     * @throws IOException when the response cannot be written
     */
    private Context authorize(HttpServletRequest request,
                              HttpServletResponse response) throws IOException
    {
        SessionUser user = Web.currentUser(request);
        if (user == null)
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return null;
        }
        UUID sessionId;
        try
        {
            String value = Web.param(request, "sessionId");
            if (value == null || value.isBlank())
            {
                value = Web.param(request, "sessionIdField");
            }
            sessionId = UUID.fromString(value == null ? "" : value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return null;
        }
        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        boolean adminRoute = request.getRequestURI() != null
                && request.getRequestURI().contains("/app/exam-sessions/attendance");
        if (adminRoute || user.hasRole(RoleCatalog.ADMIN))
        {
            if (!user.hasRole(RoleCatalog.ADMIN)
                    && !user.isPermitted(RoleCatalog.ASSESSMENT_WRITE))
            {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return null;
            }
            if (!adminInScope(user, session))
            {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return null;
            }
            Long personId = peopleService.findByEmail(user.getUsername())
                    .map(Person::id).orElse(null);
            return new Context(user, personId, session, true);
        }
        if (!user.hasRole(RoleCatalog.PROFESSOR))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        Optional<Person> person;
        try
        {
            person = peopleService.findByEmail(user.getUsername());
        }
        catch (IllegalArgumentException exception)
        {
            person = Optional.empty();
        }
        if (person.isEmpty() || !peopleService.teacherExists(person.get().id())
                || !session.invigilatorPersonIds().contains(person.get().id()))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return new Context(user, person.get().id(), session, false);
    }

    /**
     * @brief Returns true when the admin has no scope restriction, otherwise only when the user scope unit lies on the assessment hierarchy paths.
     * @param user signed-in admin user
     * @param session session whose assessment hierarchy is checked
     * @return whether the session is within the admin scope
     */
    private boolean adminInScope(SessionUser user, ExamSession session)
    {
        String scope = user.getScopeUnitId();
        if (scope == null || scope.isBlank() || hierarchyService == null)
        {
            return true;
        }
        Assessment assessment = assessmentService.list().stream()
                .filter(item -> item.id().equals(session.assessmentId()))
                .findFirst().orElse(null);
        if (assessment == null)
        {
            return false;
        }
        return hierarchyService.pathsForAssessment(assessment).stream()
                .flatMap(path -> path.units().stream())
                .anyMatch(unit -> scope.equals(unit.id()));
    }

    /**
     * @brief Returns the person full name, or a localized candidate placeholder when the person is missing or the name is blank.
     * @param personId person id to look up
     * @return trimmed full name, or the candidate placeholder
     */
    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", ""));
    }

    /**
     * @brief Returns the candidate group label from the seating plan for the session, falling back to the course or assessment label when no group is found.
     * @param session session whose seating plan is searched
     * @param personId candidate person id
     * @return group, course or assessment label
     */
    private String groupLabel(ExamSession session, long personId)
    {
        Map<UUID, Assessment> assessments = assessmentService.list().stream()
                .collect(Collectors.toMap(Assessment::id, Function.identity(),
                        (first, second) -> first));
        SeatingPlanBuilder builder = new SeatingPlanBuilder(peopleService,
                groupEnrollmentService, studentGroupService);
        return builder.candidateInfos(List.of(session), assessments,
                        AssessmentPresentation.labels(List.copyOf(assessments.values())))
                .stream()
                .filter(info -> info.personId() == personId)
                .map(SeatingPlanBuilder.CandidateInfo::groupLabel)
                .findFirst()
                .filter(label -> !label.isBlank())
                .orElseGet(() ->
                {
                    Assessment assessment = assessments.get(session.assessmentId());
                    if (assessment == null)
                    {
                        return assessmentTitle(session);
                    }
                    return courseService.list().stream()
                            .filter(course -> course.id().equals(assessment.courseId()))
                            .map(course -> course.code() + " - " + course.title())
                            .findFirst()
                            .orElse(assessmentTitle(session));
                });
    }

    /**
     * @brief Returns the title of the session assessment, or the localized unknown-assessment label when it cannot be found.
     * @param session session whose assessment is titled
     * @return assessment title, or the unknown-assessment label
     */
    private String assessmentTitle(ExamSession session)
    {
        return assessmentService.list().stream()
                .filter(assessment -> assessment.id().equals(session.assessmentId()))
                .map(Assessment::title)
                .findFirst()
                .orElse(Messages.get("student.unknownAssessment"));
    }

    /**
     * @brief Returns the proposed seat number of the person in the session seating list, or null when none is assigned.
     * @param sessionId session whose seating list is searched
     * @param personId person whose seat is looked up
     * @return proposed seat number, or null
     */
    private Integer proposedSeat(UUID sessionId, long personId)
    {
        return examSessionService.seatingList(sessionId).stream()
                .filter(seat -> seat.personId() == personId)
                .map(SeatAssignment::seatNumber)
                .findFirst().orElse(null);
    }

    /**
     * @brief Returns the code and title label of the assessment course from the map, or the unknown-course label when the assessment or course is missing.
     * @param courses courses by id
     * @param assessment assessment whose course is labelled, may be null
     * @return course label, or the unknown-course label
     */
    private static String courseLabel(Map<UUID, Course> courses, Assessment assessment)
    {
        if (assessment == null)
        {
            return Messages.get("student.unknownCourse");
        }
        Course course = courses.get(assessment.courseId());
        return course == null ? Messages.get("student.unknownCourse")
                : course.code() + " - " + course.title();
    }

    /**
     * @brief Returns the localized label for the attendance status.
     * @param status status to label
     * @return localized status label
     */
    private static String statusLabel(AttendanceStatus status)
    {
        return switch (status)
        {
            case PRESENT -> Messages.get("attendance.status.present");
            case LATE -> Messages.get("attendance.status.late");
            case ABSENT -> Messages.get("attendance.status.absent");
        };
    }

    /**
     * @brief Formats the timestamp in the institution zone as HH:mm.
     * @param value timestamp to format
     * @return HH:mm time string
     */
    private static String time(OffsetDateTime value)
    {
        return value.atZoneSameInstant(Web.INSTITUTION_ZONE)
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }

    private record Context(SessionUser user, Long professorPersonId, ExamSession session, boolean admin)
    {
    }
}
