package com.dess.platform.web;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.academic.application.CourseService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.platform.web.view.ManagedSessionRow;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SessionListView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.people.application.PeopleService;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;

/**
 * @brief Read-only list of exam sessions with cancellation.
 *
 * <p>The hub at {@code /app/exam-sessions} links here through its Sessions
 * card; creation lives in the step-by-step wizard. A session is shown only
 * after the server stored it and the booking service confirmed its
 * resources.</p>
 */
@WebServlet("/app/exam-sessions/sessions")
public class SessionListServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/exam-sessions/sessions";
    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private CourseService courseService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Inject
    private com.dess.academic.application.PeriodService periodService;

    /**
     * @brief Handles GET for the exam session list: requires assessment read permission, exposes flash, and renders the filtered list page.
     * @param request current request with filter parameters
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

        Web.exposeFlash(request);
        showPage(request, response, Map.of());
    }

    /**
     * @brief Handles POST for the session list: requires assessment write permission and dispatches the cancelSession action, refusing unknown actions.
     * @param request current request with the submitted action
     * @param response current response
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

        if ("cancelSession".equals(Web.param(request, "action")))
        {
            cancelSession(request, response);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                Messages.get("error.unknownAction"));
    }

    /**
     * @brief Cancels the session named by the form through the exam session service, flashes the outcome naming the session, and redirects to the list; re-renders the list with errors on invalid input.
     * @param request current request with the sessionId form value
     * @param response current response
     */
    private void cancelSession(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "sessionId");
        Map<String, String> errors = Web.errors();

        UUID sessionId = Web.parseUuid(form.get("sessionId"), "session", errors, "sessionId");

        if (!errors.isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showPage(request, response, errors);
            return;
        }

        try
        {
            examSessionService.cancel(sessionId, Web.currentUser(request).getUsername());
            // Name the session as the list shows it; its id is never displayed.
            String label = examSessionService.findById(sessionId)
                    .map(session -> Messages.get("examSessions.cancelledMessage",
                            AssessmentPresentation.label(session.assessmentId(),
                                    AssessmentPresentation.labels(assessmentService.list())),
                            Web.moment(session.startsAt())))
                    .orElse(Messages.get("examSessions.cancelledShort"));
            Web.flash(request, "success", label);
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "error", ErrorMessages.of(exception));
        }

        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @brief Loads, filters, sorts and paginates all exam sessions by the request filters and renders the session list view.
     * @param request current request carrying query and filter parameters
     * @param response current response
     * @param cancelErrors errors from a failed cancellation to display, may be empty
     */
    private void showPage(HttpServletRequest request, HttpServletResponse response,
                          Map<String, String> cancelErrors)
            throws ServletException, IOException
    {
        var allRooms = roomService.findAll();
        Map<UUID, String> roomLabels = allRooms.stream()
                .collect(Collectors.toMap(room -> room.id(),
                        room -> room.code() + " - " + room.name()));
        List<Assessment> assessments = assessmentService.list();
        Map<UUID, Assessment> assessmentById = assessments.stream()
                .collect(Collectors.toMap(Assessment::id, a -> a));
        Map<UUID, String> assessmentLabels = AssessmentPresentation.labels(assessments);
        Map<UUID, String> courseLabels = courseService == null ? Map.of()
                : courseService.list().stream().collect(Collectors.toMap(
                        course -> course.id(),
                        course -> course.code() + " - " + course.title()));
        Map<UUID, String> hierarchyLabels = new java.util.HashMap<>();
        if (hierarchyService != null)
        {
            for (Assessment assessment : assessments)
            {
                var paths = hierarchyService.pathsForAssessment(assessment);
                if (!paths.isEmpty())
                {
                    String label = String.join(" / ", ProfessorExamServlet
                            .mentionLevelParcours(paths.get(0)));
                    Assessment assessmentRef = assessment;
                    var course = courseService == null ? null
                            : courseService.list().stream()
                                    .filter(item -> item.id()
                                            .equals(assessmentRef.courseId()))
                                    .findFirst().orElse(null);
                    if (course != null && course.teachingUnitId() != null)
                    {
                        var unit = courseService.teachingUnitsById()
                                .get(course.teachingUnitId());
                        if (unit != null)
                        {
                            label = label + " / " + unit.shortLabel();
                        }
                    }
                    hierarchyLabels.put(assessment.id(), label);
                }
            }
        }

        String query = Web.param(request, "q");
        String requestedStatus = Web.param(request, "status");
        final String status = List.of("active", "cancelled", "all").contains(requestedStatus)
                ? requestedStatus : "active";
        String requestedPeriod = Web.param(request, "period");
        final String period = List.of("all", "upcoming", "past", "today", "week")
                .contains(requestedPeriod) ? requestedPeriod : "all";
        String roomId = Web.param(request, "roomId");
        String assessmentId = Web.param(request, "assessmentId");
        String filterLevel = Web.param(request, "level");
        String filterSemester = Web.param(request, "semester");
        String filterTeachingUnit = Web.param(request, "teachingUnit");
        String filterUnit = Web.param(request, "unit");
        String filterCourse = Web.param(request, "course");
        OffsetDateTime now = OffsetDateTime.now();
        LocalDate today = Web.today();
        String needle = query.toLowerCase(Locale.ROOT);

        List<ExamSession> filtered = examSessionService.findAll().stream()
                .filter(session -> switch (status)
                {
                    case "cancelled" -> session.isCancelled();
                    case "all" -> true;
                    default -> !session.isCancelled();
                })
                .filter(session -> roomId.isBlank()
                        || session.roomId().toString().equals(roomId))
                .filter(session -> assessmentId.isBlank()
                        || session.assessmentId().toString().equals(assessmentId))
                .filter(session -> {
                    Assessment assessment = assessmentById.get(session.assessmentId());
                    if (assessment == null)
                    {
                        return filterLevel.isBlank() && filterSemester.isBlank()
                                && filterTeachingUnit.isBlank()
                                && filterUnit.isBlank() && filterCourse.isBlank();
                    }
                    if (!filterCourse.isBlank() && !assessment.courseId()
                            .toString().equals(filterCourse))
                    {
                        return false;
                    }
                    var course = courseService == null ? null
                            : courseService.list().stream()
                                    .filter(item -> item.id()
                                            .equals(assessment.courseId()))
                                    .findFirst().orElse(null);
                    return ExamListFilters.matches(assessment, course,
                            courseService == null ? Map.of()
                                    : courseService.teachingUnitsById(),
                            hierarchyService == null ? List.of()
                                    : hierarchyService.pathsForAssessment(assessment),
                            filterLevel, filterSemester, filterTeachingUnit,
                            filterUnit);
                })
                .filter(session -> switch (period)
                {
                    case "upcoming" -> !session.endsAt().isBefore(now);
                    case "past" -> session.endsAt().isBefore(now);
                    case "today" -> session.startsAt().atZoneSameInstant(Web.INSTITUTION_ZONE)
                            .toLocalDate().equals(today);
                    case "week" -> {
                        LocalDate day = session.startsAt()
                                .atZoneSameInstant(Web.INSTITUTION_ZONE).toLocalDate();
                        LocalDate monday = today.with(DayOfWeek.MONDAY);
                        yield !day.isBefore(monday) && !day.isAfter(monday.plusDays(6));
                    }
                    default -> true;
                })
                .filter(session -> needle.isBlank()
                        || searchable(session, assessmentById, assessmentLabels,
                                courseLabels, roomLabels, hierarchyLabels).contains(needle))
                .sorted((left, right) -> {
                    int leftGroup = left.isCancelled() ? 2 : left.endsAt().isBefore(now) ? 1 : 0;
                    int rightGroup = right.isCancelled() ? 2 : right.endsAt().isBefore(now) ? 1 : 0;
                    if (leftGroup != rightGroup)
                    {
                        return Integer.compare(leftGroup, rightGroup);
                    }
                    int byStart = leftGroup == 0
                            ? left.startsAt().compareTo(right.startsAt())
                            : right.startsAt().compareTo(left.startsAt());
                    if (byStart != 0)
                    {
                        return byStart;
                    }
                    return hierarchyLabels.getOrDefault(left.assessmentId(), "")
                            .compareTo(hierarchyLabels.getOrDefault(
                                    right.assessmentId(), ""));
                })
                .toList();

        int pageSize = 20;
        int pageCount = Math.max(1, (filtered.size() + pageSize - 1) / pageSize);
        int pageNumber = 1;
        try
        {
            pageNumber = Math.min(pageCount, Math.max(1,
                    Integer.parseInt(Web.param(request, "page"))));
        }
        catch (NumberFormatException ignored)
        {
            pageNumber = 1;
        }
        int from = (pageNumber - 1) * pageSize;
        int to = Math.min(filtered.size(), from + pageSize);
        List<ManagedSessionRow> sessions = filtered.subList(from, to).stream()
                .map(session -> row(session, assessmentById, assessmentLabels,
                        courseLabels, roomLabels, hierarchyLabels))
                .toList();
        String roomFilterLabel = allRooms.stream()
                .filter(room -> room.id().toString().equals(roomId))
                .map(room -> room.code() + " - " + room.name()
                        + " (" + room.capacity() + ")")
                .findFirst().orElse("");
        String assessmentFilterLabel = assessments.stream()
                .filter(a -> a.id().toString().equals(assessmentId))
                .map(Assessment::title).findFirst().orElse("");

        SessionListView view = new SessionListView(sessions, query,
                Web.canWrite(request, authorizationService, RoleCatalog.ASSESSMENT_WRITE),
                cancelErrors, examSessionService.findAll().size(), status, period, roomId,
                assessmentId, List.of(), List.of(), pageNumber, pageCount,
                filtered.size())
                .withFilterLabels(roomFilterLabel, assessmentFilterLabel)
                .withExtraFilters(filterLevel, filterSemester,
                        filterTeachingUnit,
                        courseService == null ? ""
                                : courseService.listTeachingUnits().stream()
                                        .filter(unit -> unit.id().toString()
                                                .equals(filterTeachingUnit))
                                        .map(unit -> unit.label())
                                        .findFirst().orElse(""),
                        filterUnit, filterUnit,
                        ExamListFilters.periodLabel(periodService == null
                                ? List.of() : periodService.listAll()),
                        filterCourse,
                        courseLabels.entrySet().stream()
                                .filter(entry -> entry.getKey().toString()
                                        .equals(filterCourse))
                                .map(Map.Entry::getValue).findFirst().orElse(""));
        Views.render(request, response, view);
    }

    /**
     * @brief Builds the list display row for one session from the assessment and label lookup maps.
     * @param session exam session to display
     * @param assessmentById assessments keyed by id
     * @param assessmentLabels assessment labels keyed by assessment id
     * @param courseLabels course labels keyed by course id
     * @param roomLabels room labels keyed by room id
     * @param hierarchyLabels hierarchy labels keyed by assessment id
     * @return the display row for the session
     */
    private ManagedSessionRow row(ExamSession session, Map<UUID, Assessment> assessmentById,
                                  Map<UUID, String> assessmentLabels,
                                  Map<UUID, String> courseLabels,
                                  Map<UUID, String> roomLabels,
                                  Map<UUID, String> hierarchyLabels)
    {
        Assessment assessment = assessmentById.get(session.assessmentId());
        return new ManagedSessionRow(session.id().toString(),
                AssessmentPresentation.label(session.assessmentId(), assessmentLabels),
                Web.moment(session.startsAt()), Web.moment(session.endsAt()),
                roomLabels.getOrDefault(session.roomId(),
                        Messages.get("examSessions.unknownRoom")),
                session.candidatePersonIds().size(),
                session.invigilatorPersonIds().stream().map(this::personName)
                        .collect(Collectors.joining(", ")),
                session.createdBy() + " · " + Web.moment(session.createdAt()),
                session.isCancelled() ? Messages.get("examSessions.cancelledBy",
                        session.cancelledBy(), Web.moment(session.cancelledAt())) : "",
                session.isCancelled(), session.assessmentId().toString(),
                assessment == null ? "" : courseLabels.getOrDefault(assessment.courseId(), ""),
                hierarchyLabels.getOrDefault(session.assessmentId(), ""));
    }

    /**
     * @brief Builds the lowercase searchable text for a session from its assessment, course, hierarchy, room and invigilators.
     * @param session exam session to index
     * @param assessmentById assessments keyed by id
     * @param assessmentLabels assessment labels keyed by assessment id
     * @param courseLabels course labels keyed by course id
     * @param roomLabels room labels keyed by room id
     * @param hierarchyLabels hierarchy labels keyed by assessment id
     * @return the lowercase search text
     */
    private String searchable(ExamSession session, Map<UUID, Assessment> assessmentById,
                              Map<UUID, String> assessmentLabels,
                              Map<UUID, String> courseLabels,
                              Map<UUID, String> roomLabels,
                              Map<UUID, String> hierarchyLabels)
    {
        Assessment assessment = assessmentById.get(session.assessmentId());
        String course = assessment == null ? ""
                : courseLabels.getOrDefault(assessment.courseId(), "");
        String invigilators = session.invigilatorPersonIds().stream()
                .map(this::personName).collect(Collectors.joining(" "));
        return (AssessmentPresentation.label(session.assessmentId(),
                assessmentLabels) + " " + course + " "
                + hierarchyLabels.getOrDefault(session.assessmentId(), "") + " "
                + roomLabels.getOrDefault(session.roomId(), "") + " " + invigilators)
                .toLowerCase(Locale.ROOT);
    }

    /**
     * @brief Matches what a person reads on the row: exam, room, start time or invigilator.
     *        The session id is not shown, so it is not searched either.
     */
    static boolean matches(ManagedSessionRow session, String query)
    {
        if (query == null || query.isBlank())
        {
            return true;
        }
        String wanted = query.trim().toLowerCase(Locale.ROOT);
        return Stream.of(session.getAssessment(), session.getRoom(),
                        session.getStartsAt(), session.getInvigilators())
                .anyMatch(text -> text != null
                        && text.toLowerCase(Locale.ROOT).contains(wanted));
    }

    /**
     * @brief Resolves a person id to a trimmed first and last name, falling back to an empty candidate label.
     * @param personId person to name
     * @return the display name
     */
    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(Messages.get("seating.candidate", "").trim());
    }
}
