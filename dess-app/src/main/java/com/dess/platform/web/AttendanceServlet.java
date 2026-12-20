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

    private void seat(HttpServletRequest request, Context context, OffsetDateTime now)
    {
        long personId = Long.parseLong(Web.param(request, "personId"));
        int seatNumber = Integer.parseInt(Web.param(request, "seatNumber"));
        attendanceService.changeActualSeat(context.session().id(), personId, seatNumber,
                context.user().getUsername(), context.professorPersonId(), now);
        Web.flash(request, "success", Messages.get("attendance.result.seatChanged",
                personName(personId), seatNumber));
    }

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

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", ""));
    }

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

    private String assessmentTitle(ExamSession session)
    {
        return assessmentService.list().stream()
                .filter(assessment -> assessment.id().equals(session.assessmentId()))
                .map(Assessment::title)
                .findFirst()
                .orElse(Messages.get("student.unknownAssessment"));
    }

    private Integer proposedSeat(UUID sessionId, long personId)
    {
        return examSessionService.seatingList(sessionId).stream()
                .filter(seat -> seat.personId() == personId)
                .map(SeatAssignment::seatNumber)
                .findFirst().orElse(null);
    }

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

    private static String statusLabel(AttendanceStatus status)
    {
        return switch (status)
        {
            case PRESENT -> Messages.get("attendance.status.present");
            case LATE -> Messages.get("attendance.status.late");
            case ABSENT -> Messages.get("attendance.status.absent");
        };
    }

    private static String time(OffsetDateTime value)
    {
        return value.atZoneSameInstant(Web.INSTITUTION_ZONE)
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }

    private record Context(SessionUser user, Long professorPersonId, ExamSession session, boolean admin)
    {
    }
}
