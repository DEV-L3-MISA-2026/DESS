package com.dess.platform.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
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
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingAssignmentService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.institution.application.HierarchyService;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.CreateAssessmentCommand;
import com.dess.assessment.application.CreateRetakeCommand;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionRequestService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.ProfessorCandidateRow;
import com.dess.platform.web.view.ProfessorExamRow;
import com.dess.platform.web.view.PersonChoice;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ProfessorCoursesView;
import com.dess.platform.web.view.ProfessorCreateExamView;
import com.dess.platform.web.view.ProfessorExamsView;
import com.dess.platform.web.view.ProfessorRequestView;
import com.dess.platform.web.view.ProfessorRequestsView;
import com.dess.platform.web.view.RoomAvailabilityPanel;
import com.dess.platform.web.view.ProfessorMessageView;
import com.dess.platform.web.view.ProfessorSessionView;
import com.dess.platform.web.view.SessionRequestRow;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Professor exam space.
 *
 * <p>Scope is the exam sessions this professor invigilates, the courses
 * where this professor is an assigned teacher, assessment creation for
 * those taught courses only, and session requests for those assessments.
 * Assessment creation is refused here for a course the professor does not
 * teach, even when the offering identifier is typed in the address bar or
 * changed in the form. A co-teacher assigned to the same offering is
 * allowed. No score entry and no publication action live here.</p>
 *
 * <p>The account is linked to the professor profile by email, like the
 * student space. A session the professor does not invigilate is refused
 * even when its identifier is typed in the address bar. The security
 * filter restricts a non-administrator professor to this space, and this
 * servlet checks the role again.</p>
 */
@WebServlet(urlPatterns = {"/app/professor", "/app/professor/*"})
public class ProfessorExamServlet extends HttpServlet
{
    private static final Logger LOGGER =
            Logger.getLogger(ProfessorExamServlet.class.getName());

    @Inject
    private PeopleService peopleService;

    @Inject
    private com.dess.assessment.application.impl.RetakeSessionValidator
            retakeValidator;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private ResultService resultService;

    @Inject
    private RoomService roomService;

    @Inject
    private CourseService courseService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private TeachingAssignmentService teachingAssignmentService;

    @Inject
    private CourseOfferingService courseOfferingService;

    @Inject
    private AssessmentHierarchyService hierarchyService;

    @Inject
    private HierarchyService unitHierarchyService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private ExamSessionRequestService requestService;

    @Inject
    private BookingService bookingService;

    @Inject
    private PeriodService periodService;

    /**
     * @brief Handles GET in the professor space: checks the professor role, resolves the professor identity, and renders the section view for the path, or a message view when the profile is missing or rendering fails.
     * @param request current request, used for the session user, flash exposure and path info
     * @param response current response, used for rendered views and error statuses
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);

        SessionUser user = Web.currentUser(request);
        if (user == null)
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        if (!user.hasRole(RoleCatalog.PROFESSOR))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try
        {
            ProfessorIdentity identity = resolveProfessor(user);
            if (identity == null)
            {
                Views.render(request, response, new ProfessorMessageView(
                        Messages.get("professor.profileMissing.title"),
                        Messages.get("professor.profileMissing.message")));
                return;
            }

            String section = section(request.getPathInfo());
            if (section == null)
            {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            switch (section)
            {
                case "home" -> renderHome(request, response, identity);
                case "session" -> renderSession(request, response, identity);
                case "courses" -> renderCourses(request, response, identity);
                case "requests" -> renderRequests(request, response, identity);
                case "request-session" -> renderRequest(request, response, identity,
                        null, "", false);
                case "create-exam" -> renderCreateExam(request, response, identity,
                        Map.of(), Map.of());
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
        catch (RuntimeException exception)
        {
            LOGGER.log(Level.SEVERE, "Failed to render professor space", exception);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Views.render(request, response, new ProfessorMessageView(
                    Messages.get("professor.error.title"),
                    Messages.get("professor.error.message")));
        }
    }

    /**
     * @brief Maps the servlet path info to a professor section name, defaulting an empty or root path to home.
     * @param pathInfo servlet path info, may be null
     * @return the section name, or null for an unknown path
     */
    private static String section(String pathInfo)
    {
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo))
        {
            return "home";
        }
        return switch (pathInfo)
        {
            case "/session" -> "session";
            case "/courses" -> "courses";
            case "/requests" -> "requests";
            case "/request-session" -> "request-session";
            case "/create-exam" -> "create-exam";
            default -> null;
        };
    }

    /**
     * @brief Resolves the signed-in user to a professor identity by email and teacher profile, without creating any profile.
     * @param user signed-in user whose username is treated as the email
     * @return the professor identity, or null when no teacher person matches
     */
    private ProfessorIdentity resolveProfessor(SessionUser user)
    {
        try
        {
            Optional<Person> person = peopleService.findByEmail(user.getUsername());
            if (person.isEmpty() || !peopleService.teacherExists(person.get().id()))
            {
                return null;
            }
            Person found = person.get();
            return new ProfessorIdentity(found.id(),
                    (found.firstName() + " " + found.lastName()).trim());
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @brief Renders the professor home view listing invigilated sessions, upcoming first and then past sessions most recent first.
     * @param request current request
     * @param response current response
     * @param identity resolved professor identity
     */
    private void renderHome(HttpServletRequest request, HttpServletResponse response,
                            ProfessorIdentity identity) throws ServletException, IOException
    {
        Context context = loadContext();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<ExamSession> mine = examSessionService.findAll().stream()
                .filter(session -> session.invigilatorPersonIds().contains(identity.personId()))
                .toList();
        // Next sessions first, cancelled future ones included with their
        // badge, then past sessions from the most recent.
        List<ExamSession> ordered = new ArrayList<>();
        mine.stream()
                .filter(session -> !session.endsAt().isBefore(now))
                .sorted(Comparator.comparing(ExamSession::startsAt)
                        .thenComparing(ExamSession::id))
                .forEach(ordered::add);
        mine.stream()
                .filter(session -> session.endsAt().isBefore(now))
                .sorted(Comparator.comparing(ExamSession::startsAt).reversed()
                        .thenComparing(ExamSession::id))
                .forEach(ordered::add);

        List<ProfessorExamRow> rows = ordered.stream()
                .map(session -> examRow(session, context))
                .toList();
        Views.render(request, response, new ProfessorExamsView(identity.name(), rows));
    }

    /**
     * @brief Renders one invigilated session detail with candidates, invigilators and seating, refusing a session the professor does not invigilate.
     * @param request current request, used for the sessionId parameter
     * @param response current response
     * @param identity resolved professor identity
     */
    private void renderSession(HttpServletRequest request, HttpServletResponse response,
                               ProfessorIdentity identity) throws ServletException, IOException
    {
        String value = Web.param(request, "sessionId");
        UUID sessionId;
        try
        {
            sessionId = UUID.fromString(value == null ? "" : value);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("results.entry.invalidSession"));
            return;
        }
        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    Messages.get("results.entry.unknownSession"));
            return;
        }
        if (!session.invigilatorPersonIds().contains(identity.personId()))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Context context = loadContext();
        Assessment assessment = context.assessments().get(session.assessmentId());
        Room room = context.rooms().get(session.roomId());
        String roomLabel = roomLabel(room);
        List<ExamSession> shared = examSessionService.sharedRoomSessions(sessionId);
        SeatingPlanBuilder builder = new SeatingPlanBuilder(peopleService,
                groupEnrollmentService, studentGroupService);
        Map<UUID, String> labels = AssessmentPresentation.labels(
                List.copyOf(context.assessments().values()));
        SeatingPlanBuilder.Built built = builder.build(shared, context.assessments(), labels,
                room, roomLabel, examSessionService.sharedSeatingList(sessionId),
                List.of(), "", false, null);

        Map<Long, Integer> seatByPerson = new HashMap<>();
        for (SeatAssignment seat : examSessionService.seatingList(sessionId))
        {
            seatByPerson.put(seat.personId(), seat.seatNumber());
        }
        Map<Long, String> groupByPerson = new HashMap<>();
        built.candidateInfos().stream()
                .filter(info -> info.sessionId().equals(sessionId))
                .forEach(info -> groupByPerson.put(info.personId(), info.groupLabel()));
        List<ProfessorCandidateRow> candidates = session.candidatePersonIds().stream()
                .map(personId -> new ProfessorCandidateRow(builder.personName(personId),
                        groupByPerson.getOrDefault(personId, ""),
                        seatByPerson.containsKey(personId)
                                ? Messages.get("student.seat.label", seatByPerson.get(personId))
                                : Messages.get("student.seat.none")))
                .sorted(Comparator.comparing(ProfessorCandidateRow::getName,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<String> invigilators = session.invigilatorPersonIds().stream()
                .map(builder::personName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        Optional<ResultPublication> publication =
                resultService.publicationFor(session.assessmentId());

        Views.render(request, response, new ProfessorSessionView(
                assessment == null
                        ? Messages.get("student.unknownAssessment") : assessment.title(),
                courseLabel(context, assessment),
                roomLabel,
                Web.moment(session.startsAt()),
                Web.moment(session.endsAt()),
                statusBadge(session),
                publicationBadge(publication),
                publication.map(published -> Messages.get("professor.publication.publishedAt",
                        Web.moment(published.publishedAt()))).orElse(""),
                invigilators, candidates, built.seats(), built.plan())
                .withSessionId(sessionId.toString()));
    }

    /**
     * @brief Builds the home-list display row for one exam session from the loaded context.
     * @param session exam session to display
     * @param context loaded assessments, rooms and courses by id
     * @return the display row for the session
     */
    private ProfessorExamRow examRow(ExamSession session, Context context)
    {
        Assessment assessment = context.assessments().get(session.assessmentId());
        return new ProfessorExamRow(
                session.id().toString(),
                Web.moment(session.startsAt()),
                Web.moment(session.endsAt()),
                assessment == null
                        ? Messages.get("student.unknownAssessment") : assessment.title(),
                courseLabel(context, assessment),
                roomLabel(context.rooms().get(session.roomId())),
                session.candidatePersonIds().size(),
                statusBadge(session),
                publicationBadge(resultService.publicationFor(session.assessmentId())));
    }

    /**
     * @brief Returns the cancelled or confirmed booking badge for a session.
     * @param session exam session to badge
     * @return the status badge
     */
    private static Badge statusBadge(ExamSession session)
    {
        return session.isCancelled() ? Badge.booking(false) : Badge.confirmed();
    }

    /**
     * @brief Returns the published or not-published badge for a result publication lookup.
     * @param publication optional publication for the assessment
     * @return the publication badge
     */
    private static Badge publicationBadge(Optional<ResultPublication> publication)
    {
        return publication.isPresent()
                ? Badge.of("ok", Messages.get("professor.publication.published"))
                : Badge.of("warn", Messages.get("professor.publication.notPublished"));
    }

    /**
     * @brief Returns the room code and name label, or the unknown-room message when the room is missing.
     * @param room room to label, may be null
     * @return the room label
     */
    private static String roomLabel(Room room)
    {
        return room == null
                ? Messages.get("student.unknownRoom")
                : room.code() + " - " + room.name();
    }

    /**
     * @brief Returns the course code and title label for an assessment, or the unknown-course message when either is missing.
     * @param context loaded assessments, rooms and courses by id
     * @param assessment assessment to label, may be null
     * @return the course label
     */
    private static String courseLabel(Context context, Assessment assessment)
    {
        if (assessment == null)
        {
            return Messages.get("student.unknownCourse");
        }
        Course course = context.courses().get(assessment.courseId());
        return course == null
                ? Messages.get("student.unknownCourse")
                : course.code() + " - " + course.title();
    }

    /**
     * @brief Loads assessments, rooms and courses keyed by id for use by the render methods.
     * @return a context snapshot of the three maps
     */
    private Context loadContext()
    {
        Map<UUID, Assessment> assessments = assessmentService.list().stream()
                .collect(Collectors.toMap(Assessment::id, Function.identity(),
                        (first, second) -> first));
        Map<UUID, Room> rooms = roomService.findAll().stream()
                .collect(Collectors.toMap(Room::id, Function.identity(),
                        (first, second) -> first));
        Map<UUID, Course> courses = courseService.list().stream()
                .collect(Collectors.toMap(Course::id, Function.identity(),
                        (first, second) -> first));
        return new Context(assessments, rooms, courses);
    }


    /**
     * @brief Handles POST for create-exam and request-session: re-renders the request form for check/propose actions, creates a session request and redirects with a flash on submit, and re-renders with an error on failure.
     * @param request current request, used for the session user, path info and form parameters
     * @param response current response, used for rendered forms, redirects and error statuses
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        SessionUser user = Web.currentUser(request);
        if (user == null)
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        if (!user.hasRole(RoleCatalog.PROFESSOR)
                || (!"/request-session".equals(request.getPathInfo())
                && !"/create-exam".equals(request.getPathInfo())))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        ProfessorIdentity identity = resolveProfessor(user);
        if (identity == null)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("professor.profileMissing.message"));
            return;
        }
        if ("/create-exam".equals(request.getPathInfo()))
        {
            createExam(request, response, identity);
            return;
        }
        String action = Web.param(request, "action");
        String verb = action == null ? "" : action.split(":", 2)[0];
        try
        {
            switch (verb)
            {
                case "checkRequest", "proposeRequest", "applyRequestProposal" ->
                        renderRequest(request, response, identity,
                                requestForm(request, action), "",
                                "proposeRequest".equals(verb));
                case "submitRequest" -> {
                    UUID submittedAssessmentId = UUID.fromString(
                            Web.param(request, "assessmentId"));
                    Assessment submittedAssessment = assessmentService
                            .get(submittedAssessmentId);
                    if (!RoomHierarchyFilter.contains(
                            roomScope(submittedAssessment),
                            Web.param(request, "roomId")))
                    {
                        throw new IllegalArgumentException(Messages.get(
                                "roomAvailability.outsideHierarchy"));
                    }
                    var placement = PlacementForm.parse(request,
                            personIds(request, "candidateIds"), java.util.Set.of());
                    requestService.create(identity.personId(),
                            UUID.fromString(Web.param(request, "offeringId")),
                            UUID.fromString(Web.param(request, "assessmentId")),
                            UUID.fromString(Web.param(request, "roomId")),
                            Web.parseLocal(Web.param(request, "startsAt")),
                            Web.parseLocal(Web.param(request, "endsAt")),
                            personIds(request, "candidateIds"),
                            personIds(request, "invigilatorIds"),
                            placement.mode(), placement.seats(),
                            placement.blockedSeats(),
                            "RETAKE".equals(Web.param(request, "sessionKind"))
                                    ? com.dess.assessment.domain.ExamSessionKind.RETAKE
                                    : com.dess.assessment.domain.ExamSessionKind.NORMAL);
                    Web.flash(request, "success",
                            Messages.get("professor.request.sent"));
                    Web.redirect(request, response, "/app/professor/courses");
                }
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        Messages.get("error.unknownAction"));
            }
        }
        catch (RuntimeException exception)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            try
            {
                renderRequest(request, response, identity,
                        requestForm(request, action),
                        ErrorMessages.of(exception), true);
            }
            catch (RuntimeException renderFailure)
            {
                Views.render(request, response, new ProfessorMessageView(
                        Messages.get("professor.error.title"),
                        ErrorMessages.of(exception)));
            }
        }
    }

    private record RequestForm(String startsAt, String endsAt, String roomId,
                               List<Long> candidateIds, List<Long> invigilatorIds)
    {
    }

    /**
     * @brief Builds request form values from parameters, overriding room and times from a proposal encoded in the action when present.
     * @param request current request with form parameters
     * @param action submitted action value, may encode an applied proposal
     * @return the form values for re-rendering the request page
     */
    private RequestForm requestForm(HttpServletRequest request, String action)
    {
        String startsAt = Web.param(request, "startsAt");
        String endsAt = Web.param(request, "endsAt");
        String roomId = Web.param(request, "roomId");
        if (action != null && action.startsWith("applyRequestProposal:"))
        {
            String[] parts = action.substring("applyRequestProposal:".length())
                    .split("\\|");
            if (parts.length == 3)
            {
                roomId = parts[0];
                startsAt = parts[1];
                endsAt = parts[2];
            }
        }
        return new RequestForm(startsAt, endsAt, roomId,
                personIds(request, "candidateIds"),
                personIds(request, "invigilatorIds"));
    }

    /**
     * @brief Parses all values of a multi-value parameter as person ids.
     * @param request current request
     * @param name parameter name carrying the ids
     * @return the parsed ids in parameter order, empty when the parameter is absent
     */
    private static List<Long> personIds(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        List<Long> ids = new ArrayList<>();
        if (values != null)
        {
            for (String value : values)
            {
                ids.add(Long.parseLong(value));
            }
        }
        return ids;
    }


    private record TaughtCourse(CourseOffering offering, Course course)
    {
    }

    /**
     * Returns the offering and course only when this professor is an
     * assigned teacher of that exact offering. Co-teachers pass, every
     * other professor is refused.
     */
    private TaughtCourse taughtCourse(ProfessorIdentity identity, UUID offeringId)
    {
        boolean teaches = teachingAssignmentService.findByTeacher(identity.personId())
                .stream().anyMatch(item -> item.courseOfferingId().equals(offeringId));
        if (!teaches)
        {
            return null;
        }
        CourseOffering offering = courseOfferingService.findById(offeringId).orElse(null);
        if (offering == null)
        {
            return null;
        }
        Course course = courseService.list().stream()
                .filter(item -> item.id().equals(offering.courseId()))
                .findFirst().orElse(null);
        return course == null ? null : new TaughtCourse(offering, course);
    }

    /**
     * @brief Collects the deduplicated offering and course pairs this professor teaches, sorted by ECUE label.
     * @param identity resolved professor identity
     * @return the taught courses
     */
    private List<TaughtCourse> taughtCourses(ProfessorIdentity identity)
    {
        List<TaughtCourse> taught = new ArrayList<>();
        for (var assignment : teachingAssignmentService.findByTeacher(identity.personId()))
        {
            TaughtCourse item = taughtCourse(identity, assignment.courseOfferingId());
            if (item != null && taught.stream().noneMatch(existing ->
                    existing.offering().id().equals(item.offering().id())))
            {
                taught.add(item);
            }
        }
        taught.sort(java.util.Comparator.comparing(item ->
                ecueLabel(item.course()), String.CASE_INSENSITIVE_ORDER));
        return taught;
    }

    /**
     * @brief Builds select options for the courses this professor teaches, marking the selected offering.
     * @param identity resolved professor identity
     * @param selectedOfferingId offering to mark selected, may be null
     * @return the course options
     */
    private List<Option> taughtCourseOptions(ProfessorIdentity identity,
                                             UUID selectedOfferingId)
    {
        return taughtCourses(identity).stream()
                .map(item -> Option.of(item.offering().id().toString(),
                        ecueLabel(item.course()),
                        item.offering().id().equals(selectedOfferingId)))
                .toList();
    }

    /**
     * @brief Builds select options for assessable exams in the courses this professor teaches, with no offering preselected.
     * @param identity resolved professor identity
     * @return the exam options
     */
    private List<Option> taughtExamOptions(ProfessorIdentity identity)
    {
        return taughtExamOptions(identity, null);
    }

    /**
     * @brief Builds select options for active non-retake assessments of taught courses and groups, optionally restricted to one offering.
     * @param identity resolved professor identity
     * @param selectedOfferingId offering to restrict to, or null for all taught offerings
     * @return the sorted exam options
     */
    private List<Option> taughtExamOptions(ProfessorIdentity identity,
                                           UUID selectedOfferingId)
    {
        List<Option> options = new ArrayList<>();
        for (TaughtCourse taught : taughtCourses(identity))
        {
            if (selectedOfferingId != null
                    && !taught.offering().id().equals(selectedOfferingId))
            {
                continue;
            }
            assessmentService.listByCourse(taught.course().id()).stream()
                    .filter(Assessment::active)
                    .filter(item -> !item.isRetake())
                    .filter(item -> item.studentGroupId() == null
                            || taught.offering().groupIds()
                                    .contains(item.studentGroupId()))
                    .forEach(item -> options.add(Option.of(
                            taught.offering().id() + "|" + item.id(),
                            item.title() + " (" + item.durationMinutes() + " min)",
                            false)));
        }
        options.sort(java.util.Comparator.comparing(Option::getLabel,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    /**
     * @brief Resolves a retakeOf identifier to the original non-retake assessment matching the taught course and group, or null.
     * @param taught taught offering and course the original must belong to
     * @param retakeOf identifier of the original assessment, may be blank
     * @return the original assessment, or null when it does not match
     */
    private Assessment retakeOriginal(TaughtCourse taught, String retakeOf)
    {
        if (retakeOf == null || retakeOf.isBlank())
        {
            return null;
        }
        Assessment original;
        try
        {
            original = assessmentService.get(UUID.fromString(retakeOf));
        }
        catch (RuntimeException exception)
        {
            return null;
        }
        if (original == null || original.isRetake()
                || !original.courseId().equals(taught.course().id())
                || (original.studentGroupId() != null
                && !taught.offering().groupIds().contains(original.studentGroupId())))
        {
            return null;
        }
        return original;
    }

    /**
     * @brief Returns hierarchy paths for a taught course and group restricted to the taught offering.
     * @param taught taught offering and course
     * @param groupId group to restrict paths to, or null for all groups of the offering
     * @return the matching hierarchy paths, empty when the hierarchy service is unavailable
     */
    private List<AssessmentHierarchyService.Path> taughtPaths(TaughtCourse taught,
                                                              UUID groupId)
    {
        if (hierarchyService == null)
        {
            return List.of();
        }
        return hierarchyService.pathsForCourse(taught.course().id(), groupId).stream()
                .filter(path -> taught.offering().id().equals(path.offeringId()))
                .filter(path -> groupId == null || groupId.equals(path.groupId()))
                .toList();
    }

    /**
     * @brief Renders the create-exam form with defaults or submitted values, redirecting a retake original to the request-session page and refusing an untaught offering.
     * @param request current request, used for offeringId and retakeOf parameters
     * @param response current response
     * @param identity resolved professor identity
     * @param submitted previously submitted form values to redisplay, may be empty
     * @param submittedErrors previously computed field errors to redisplay, may be empty
     */
    private void renderCreateExam(HttpServletRequest request,
                                  HttpServletResponse response,
                                  ProfessorIdentity identity,
                                  Map<String, String> submitted,
                                  Map<String, String> submittedErrors)
            throws ServletException, IOException
    {
        UUID offeringId = parseUuid(Web.param(request, "offeringId"));
        TaughtCourse taught = offeringId == null
                ? null : taughtCourse(identity, offeringId);
        if (offeringId != null && taught == null)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.createExamNotTaught"));
            return;
        }
        String retakeOf = Web.param(request, "retakeOf");
        Assessment original = taught == null ? null : retakeOriginal(taught, retakeOf);
        if (!retakeOf.isBlank() && original == null)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.requestWrongCourse"));
            return;
        }

        if (original != null)
        {
            Web.redirect(request, response, "/app/professor/request-session?offeringId="
                    + offeringId + "&assessmentId=" + original.id()
                    + "&sessionKind=RETAKE");
            return;
        }
        Map<String, String> form = new LinkedHashMap<>(submitted);
        Map<String, String> errors = new LinkedHashMap<>(submittedErrors);
        if (form.isEmpty())
        {
            if (original != null)
            {
                form.put("title", Messages.get("assessments.retakeDefaultTitle",
                        original.title()));
                form.put("type", original.type().name());
                form.put("maximumScore", original.maximumScore().toPlainString());
                form.put("durationMinutes",
                        Integer.toString(original.durationMinutes()));
                form.put("studentGroupId", original.studentGroupId() == null
                        ? "" : original.studentGroupId().toString());
            }
            else
            {
                form.put("title", "");
                form.put("type", AssessmentType.EXAM.name());
                form.put("maximumScore", "20");
                form.put("durationMinutes", "60");
                form.put("studentGroupId", taught != null
                        && taught.offering().groupIds().size() == 1
                        ? taught.offering().groupIds().get(0).toString() : "");
            }
        }
        form.putIfAbsent("title", "");
        form.putIfAbsent("type", original == null
                ? AssessmentType.EXAM.name() : original.type().name());
        form.putIfAbsent("maximumScore", "");
        form.putIfAbsent("durationMinutes", "");
        form.putIfAbsent("studentGroupId", "");
        form.put("typeLabel", typeLabel(form.get("type")));

        UUID selectedGroup = parseUuid(form.get("studentGroupId"));
        UUID hierarchyGroup = original != null
                ? original.studentGroupId() : selectedGroup;
        List<AssessmentHierarchyService.Path> paths = taught == null
                ? List.of() : taughtPaths(taught, hierarchyGroup);
        if (paths.isEmpty() && hierarchyGroup != null)
        {
            // Keep the full taught path visible while the field error or the
            // hierarchy error explains why this choice cannot be saved.
            paths = taught == null ? List.of() : taughtPaths(taught, null);
        }
        String hierarchy = paths.stream()
                .map(AssessmentHierarchyService.Path::label)
                .distinct().collect(Collectors.joining(" ; "));
        if (taught != null && hierarchy.isBlank())
        {
            errors.putIfAbsent("form",
                    Messages.get("professor.createExam.hierarchyMissing"));
        }

        List<Option> groupOptions = taught == null ? List.of()
                : taught.offering().groupIds().stream()
                .map(groupId -> Option.of(groupId.toString(),
                        groupLabel(taught, groupId),
                        groupId.toString().equals(form.get("studentGroupId"))))
                .toList();
        List<Option> typeOptions = List.of(
                Option.of(AssessmentType.EXAM.name(),
                        Messages.get("assessment.type.exam"),
                        AssessmentType.EXAM.name().equals(form.get("type"))),
                Option.of(AssessmentType.TEST.name(),
                        Messages.get("assessment.type.test"),
                        AssessmentType.TEST.name().equals(form.get("type"))),
                Option.of(AssessmentType.PRACTICAL.name(),
                        Messages.get("assessment.type.practical"),
                        AssessmentType.PRACTICAL.name().equals(form.get("type"))));

        Views.render(request, response, new ProfessorCreateExamView(
                offeringId == null ? "" : offeringId.toString(),
                original == null ? "" : original.id().toString(),
                original == null ? "" : original.title(),
                taught == null ? "" : ecueLabel(taught.course()),
                hierarchy, groupOptions, typeOptions, form, errors)
                .withCourseOptions(taughtCourseOptions(identity, offeringId)));
    }

    /** ECUE label with its UE parent, exam creation is on the ECUE only. */
    private String ecueLabel(Course course)
    {
        String label = SessionRequestPresentation.courseLabel(course);
        if (course.teachingUnitId() == null)
        {
            return label;
        }
        var unit = courseService.teachingUnitsById().get(course.teachingUnitId());
        return unit == null ? label : label + " (" + unit.label() + ")";
    }

    /**
     * @brief Returns a group label with its code and name plus the hierarchy path when one exists.
     * @param taught taught offering and course owning the group
     * @param groupId group to label
     * @return the group label
     */
    private String groupLabel(TaughtCourse taught, UUID groupId)
    {
        String group = studentGroupService.findById(groupId)
                .map(item -> item.code() + " - " + item.name())
                .orElse(groupId.toString());
        String path = taughtPaths(taught, groupId).stream()
                .map(AssessmentHierarchyService.Path::label)
                .distinct().collect(Collectors.joining(" ; "));
        return path.isBlank() ? group : group + " : " + path;
    }

    /**
     * @brief Maps an assessment type code to its localized label, defaulting to exam.
     * @param type assessment type code, may be null
     * @return the localized type label
     */
    private static String typeLabel(String type)
    {
        return switch (type == null ? "" : type)
        {
            case "TEST" -> Messages.get("assessment.type.test");
            case "PRACTICAL" -> Messages.get("assessment.type.practical");
            default -> Messages.get("assessment.type.exam");
        };
    }

    /**
     * @brief Parses a UUID value, returning null for blank or invalid input instead of throwing.
     * @param value text to parse, may be null
     * @return the parsed UUID, or null
     */
    private static UUID parseUuid(String value)
    {
        try
        {
            return value == null || value.isBlank() ? null : UUID.fromString(value);
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @brief Validates and creates an assessment for a taught course; re-renders the form with errors on failure, or flashes success and redirects to courses, redirecting retakes to request-session.
     * @param request current request with the submitted exam form
     * @param response current response
     * @param identity resolved professor identity
     */
    private void createExam(HttpServletRequest request,
                            HttpServletResponse response,
                            ProfessorIdentity identity)
            throws ServletException, IOException
    {
        UUID offeringId = parseUuid(Web.param(request, "offeringId"));
        TaughtCourse taught = offeringId == null
                ? null : taughtCourse(identity, offeringId);
        if (taught == null)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.createExamNotTaught"));
            return;
        }
        String retakeOf = Web.param(request, "retakeOf");
        Assessment original = retakeOriginal(taught, retakeOf);
        if (!retakeOf.isBlank())
        {
            if (original == null)
            {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        Messages.get("error.requestWrongCourse"));
                return;
            }
            Web.redirect(request, response, "/app/professor/request-session?offeringId="
                    + offeringId + "&assessmentId=" + original.id()
                    + "&sessionKind=RETAKE");
            return;
        }

        Map<String, String> form = new LinkedHashMap<>();
        form.put("title", Web.param(request, "title"));
        form.put("type", original == null
                ? Web.param(request, "type") : original.type().name());
        form.put("maximumScore", Web.param(request, "maximumScore"));
        form.put("durationMinutes", Web.param(request, "durationMinutes"));
        form.put("studentGroupId", original == null
                ? Web.param(request, "studentGroupId")
                : original.studentGroupId() == null
                        ? "" : original.studentGroupId().toString());
        Map<String, String> errors = new LinkedHashMap<>();

        String title = form.get("title");
        if (title.isBlank())
        {
            errors.put("title", Messages.get("assessments.enterTitle"));
        }
        else if (title.length() > 200)
        {
            errors.put("title", Messages.get("assessments.titleTooLong", 200));
        }
        AssessmentType type = null;
        try
        {
            type = AssessmentType.valueOf(form.get("type"));
        }
        catch (RuntimeException exception)
        {
            errors.put("type", Messages.get("assessments.chooseTypeError"));
        }
        BigDecimal maximumScore = parseMaximumScore(form.get("maximumScore"), errors);
        Integer duration = parseDuration(form.get("durationMinutes"), errors);

        UUID groupId;
        if (original != null)
        {
            groupId = original.studentGroupId();
        }
        else
        {
            groupId = parseUuid(form.get("studentGroupId"));
            if (groupId == null)
            {
                errors.put("studentGroupId",
                        Messages.get("professor.createExam.chooseGroup"));
            }
            else if (!taught.offering().groupIds().contains(groupId))
            {
                errors.put("studentGroupId",
                        Messages.get("professor.createExam.groupNotTaught"));
            }
        }
        if (errors.isEmpty() && taughtPaths(taught, groupId).isEmpty())
        {
            errors.put("form",
                    Messages.get("professor.createExam.hierarchyMissing"));
        }
        if (!errors.isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderCreateExam(request, response, identity, form, errors);
            return;
        }

        try
        {
            Assessment created = assessmentService.create(
                    new CreateAssessmentCommand(taught.course().id(), groupId,
                            title, type, maximumScore, duration));
            Web.flash(request, "success", Messages.get(
                    "professor.createExam.created", created.title()));
            Web.redirect(request, response, "/app/professor/courses");
        }
        catch (RuntimeException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderCreateExam(request, response, identity, form, errors);
        }
    }

    /**
     * @brief Parses and validates a maximum score, recording any field error in the error map.
     * @param value submitted maximum score text
     * @param errors field error map to fill on invalid input
     * @return the parsed score, or null when invalid
     */
    private static BigDecimal parseMaximumScore(String value,
                                                Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("maximumScore",
                    Messages.get("assessments.enterMaximumScore"));
            return null;
        }
        BigDecimal score;
        try
        {
            score = new BigDecimal(value.trim().replace(',', '.'));
        }
        catch (NumberFormatException exception)
        {
            errors.put("maximumScore",
                    Messages.get("assessments.maximumScoreNumber"));
            return null;
        }
        if (score.compareTo(BigDecimal.ZERO) <= 0)
        {
            errors.put("maximumScore",
                    Messages.get("assessments.maximumScorePositive"));
            return null;
        }
        if (score.scale() > 2)
        {
            errors.put("maximumScore",
                    Messages.get("assessments.maximumScoreDecimals"));
            return null;
        }
        if (score.compareTo(new BigDecimal("9999.99")) > 0)
        {
            errors.put("maximumScore",
                    Messages.get("assessments.maximumScoreTooHigh", "9999.99"));
            return null;
        }
        return score;
    }

    /**
     * @brief Parses and validates a positive duration in minutes, recording any field error in the error map.
     * @param value submitted duration text
     * @param errors field error map to fill on invalid input
     * @return the parsed duration, or null when invalid
     */
    private static Integer parseDuration(String value, Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put("durationMinutes", Messages.get("assessments.enterDuration"));
            return null;
        }
        try
        {
            int minutes = Integer.parseInt(value.trim());
            if (minutes <= 0)
            {
                errors.put("durationMinutes",
                        Messages.get("assessments.durationPositive"));
                return null;
            }
            return minutes;
        }
        catch (NumberFormatException exception)
        {
            errors.put("durationMinutes",
                    Messages.get("assessments.durationNumber"));
            return null;
        }
    }

    /**
     * @brief Renders the professor courses view listing taught offerings with hierarchy, faculty, unit, groups, period, teachers and assessment links, plus pending requests.
     * @param request current request
     * @param response current response
     * @param identity resolved professor identity
     */
    private void renderCourses(HttpServletRequest request, HttpServletResponse response,
                               ProfessorIdentity identity)
            throws ServletException, IOException
    {
        List<ProfessorCoursesView.CourseRow> courses = new ArrayList<>();
        var teachingUnits = courseService.teachingUnitsById();
        for (var assignment : teachingAssignmentService.findByTeacher(identity.personId()))
        {
            CourseOffering offering = courseOfferingService
                    .findById(assignment.courseOfferingId()).orElse(null);
            if (offering == null)
            {
                continue;
            }
            Course course = courseService.list().stream()
                    .filter(item -> item.id().equals(offering.courseId()))
                    .findFirst().orElse(null);
            if (course == null)
            {
                continue;
            }
            var path = hierarchyService == null ? null
                    : offering.groupIds().stream()
                            .flatMap(groupId -> hierarchyService
                                    .pathsForCourse(course.id(), groupId).stream())
                            .findFirst().orElse(null);
            List<String> hierarchyParts = mentionLevelParcours(path);
            String faculty = path == null ? "" : path.units().stream()
                    .filter(unit -> "FACULTE".equals(unit.typeCode()))
                    .map(unit -> unit.name()).findFirst()
                    .orElse(path.units().size() > 1
                            ? path.units().get(1).name() : "");
            List<String> groupLabels = offering.groupIds().stream()
                    .map(groupId -> studentGroupService.findById(groupId)
                            .map(group -> group.name())
                            .orElse(groupId.toString()))
                    .distinct().sorted().toList();
            String period = periodService.listAll().stream()
                    .filter(item -> item.id() != null
                            && item.id() == offering.academicPeriodId())
                    .map(item -> item.label() == null || item.label().isBlank()
                                    ? item.academicYear()
                                    : item.academicYear() + " - " + item.label())
                    .findFirst().orElse(String.valueOf(offering.academicPeriodId()));
            List<String> teacherNames = teachingAssignmentService
                    .findByOffering(offering.id()).stream()
                    .map(item -> SessionRequestPresentation.personName(
                            peopleService, item.teacherPersonId()))
                    .distinct().sorted().toList();
            List<ProfessorCoursesView.AssessmentLink> assessments =
                    assessmentService.listByCourse(course.id()).stream()
                            .filter(Assessment::active)
                            .filter(item -> !item.isRetake())
                            .filter(item -> item.studentGroupId() == null
                                    || offering.groupIds().contains(item.studentGroupId()))
                            .map(item -> new ProfessorCoursesView.AssessmentLink(
                                    item.id().toString(), item.title(),
                                    item.durationMinutes(), item.isRetake()))
                            .toList();
            String teachingUnit = course.teachingUnitId() == null
                    || !teachingUnits.containsKey(course.teachingUnitId()) ? ""
                    : teachingUnits.get(course.teachingUnitId()).label()
                            + (course.coefficient() == null ? ""
                                    : ", coefficient "
                                            + course.coefficient().stripTrailingZeros()
                                                    .toPlainString());
            courses.add(new ProfessorCoursesView.CourseRow(offering.id().toString(),
                    course.code(), course.title(), hierarchyParts, faculty,
                    teachingUnit, groupLabels, period, teacherNames, assessments));
        }
        Views.render(request, response, new ProfessorCoursesView(identity.name(),
                courses, professorRequests(identity)));
    }

    /**
     * @brief Renders the professor requests view listing this professor's session requests.
     * @param request current request
     * @param response current response
     * @param identity resolved professor identity
     */
    private void renderRequests(HttpServletRequest request,
                                HttpServletResponse response,
                                ProfessorIdentity identity)
            throws ServletException, IOException
    {
        Views.render(request, response, new ProfessorRequestsView(identity.name(),
                professorRequests(identity)));
    }

    /**
     * @brief Maps this professor's session requests to presentation rows.
     * @param identity resolved professor identity
     * @return the request rows
     */
    private List<SessionRequestRow> professorRequests(ProfessorIdentity identity)
    {
        return requestService.findByProfessor(identity.personId()).stream()
                .map(item -> SessionRequestPresentation.row(item, peopleService,
                        assessmentService, courseService, hierarchyService, roomService))
                .toList();
    }

    /** Mention, Niveau, Parcours, extracted by unit type, generic fallback last units. */
    static List<String> mentionLevelParcours(
            com.dess.assessment.application.AssessmentHierarchyService.Path path)
    {
        if (path == null || path.units().isEmpty())
        {
            return List.of();
        }
        List<String> parts = new java.util.ArrayList<>();
        for (String type : List.of("MENTION", "NIVEAU", "PARCOURS"))
        {
            path.units().stream()
                    .filter(unit -> type.equals(unit.typeCode()))
                    .map(unit -> unit.name()).findFirst()
                    .ifPresent(parts::add);
        }
        if (!parts.isEmpty())
        {
            return List.copyOf(parts);
        }
        List<String> names = path.units().stream().map(unit -> unit.name()).toList();
        return names.subList(Math.max(0, names.size() - 3), names.size());
    }

    /**
     * @brief Renders the session request form for a taught offering and assessment, or a selection placeholder when no exam is chosen yet, with candidates, invigilators and the room availability panel.
     * @param request current request, used for offeringId, assessmentId and sessionKind parameters
     * @param response current response
     * @param identity resolved professor identity
     * @param form submitted form values to redisplay, or null for defaults
     * @param error error message to show on the form, may be empty
     * @param forceProposals whether the room panel must produce placement proposals
     */
    private void renderRequest(HttpServletRequest request, HttpServletResponse response,
                               ProfessorIdentity identity, RequestForm form, String error,
                               boolean forceProposals)
            throws ServletException, IOException
    {
        UUID offeringId = parseUuid(Web.param(request, "offeringId"));
        UUID assessmentId = parseUuid(Web.param(request, "assessmentId"));
        if (offeringId == null || assessmentId == null)
        {
            if (offeringId != null && taughtCourse(identity, offeringId) == null)
            {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        Messages.get("error.requestNotTaught"));
                return;
            }
            if (offeringId == null && assessmentId != null)
            {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        Messages.get("error.requestWrongCourse"));
                return;
            }
            String startsAt = defaultStartInput();
            List<Option> exams = taughtExamOptions(identity, offeringId);
            String selectionError = taughtExamOptions(identity).isEmpty()
                    ? "Aucun examen existant pour vos cours enseignés. Créez d’abord un examen depuis Créer un examen dans la sidebar, puis demandez sa session ici."
                    : offeringId != null && exams.isEmpty()
                            ? "Aucun examen existant pour ce cours. Créez d’abord un examen pour ce cours depuis Créer un examen dans la sidebar."
                            : "";
            Views.render(request, response, new ProfessorRequestView(
                    offeringId == null ? "" : offeringId.toString(), "",
                    "", "", "", 0, startsAt, startsAt, List.of(), List.of(),
                    RoomAvailabilityPanel.waiting(true, 0), selectionError,
                    "NORMAL")
                    .withSelection(taughtCourseOptions(identity, offeringId),
                            exams));
            return;
        }
        boolean teaches = teachingAssignmentService.findByTeacher(identity.personId())
                .stream().anyMatch(item -> item.courseOfferingId().equals(offeringId));
        if (!teaches)
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.requestNotTaught"));
            return;
        }
        CourseOffering offering = courseOfferingService.findById(offeringId).orElse(null);
        Assessment assessment = null;
        try
        {
            assessment = assessmentService.get(assessmentId);
        }
        catch (RuntimeException ignored)
        {
            assessment = null;
        }
        if (offering == null || assessment == null || !assessment.active()
                || !assessment.courseId().equals(offering.courseId())
                || (assessment.studentGroupId() != null
                && !offering.groupIds().contains(assessment.studentGroupId())))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    Messages.get("error.requestWrongCourse"));
            return;
        }
        Course course = courseService.list().stream()
                .filter(item -> item.id().equals(offering.courseId()))
                .findFirst().orElse(null);
        String hierarchy = hierarchyService == null ? ""
                : hierarchyService.pathsForAssessment(assessment).stream()
                        .map(AssessmentHierarchyService.Path::label)
                        .distinct().collect(Collectors.joining(" ; "));
        List<Long> eligibleIds = peopleService.listStudents().stream()
                .map(student -> student.personId())
                .filter(id -> eligibilityService.check(assessmentId, id).eligible())
                .toList();
        List<Long> selectedCandidates = form == null ? eligibleIds : form.candidateIds();
        List<PersonChoice> candidates = peopleService.listStudents().stream()
                .filter(student -> eligibleIds.contains(student.personId()))
                .map(student -> new PersonChoice(student.personId(),
                        SessionRequestPresentation.personName(peopleService,
                                student.personId()),
                        student.registrationNumber(),
                        selectedCandidates.contains(student.personId())))
                .toList();
        List<Long> selectedInvigilators = form == null
                ? List.of(identity.personId()) : form.invigilatorIds();
        List<PersonChoice> invigilators = peopleService.listTeachers().stream()
                .map(teacher -> new PersonChoice(teacher.personId(),
                        SessionRequestPresentation.personName(peopleService,
                                teacher.personId()),
                        teacher.academicRank(),
                        selectedInvigilators.contains(teacher.personId())))
                .toList();
        String startsAt = form != null && form.startsAt() != null ? form.startsAt()
                : defaultStartInput();
        String endsAt = form != null && form.endsAt() != null ? form.endsAt()
                : Web.localInput(Web.parseLocal(startsAt)
                        .plusMinutes(assessment.durationMinutes()));
        String roomId = form == null ? "" : form.roomId();
        RoomAvailabilityPanel panel;
        try
        {
            OffsetDateTime starts = Web.parseLocal(startsAt);
            OffsetDateTime ends = Web.parseLocal(endsAt);
            RoomHierarchyFilter.Scope scope = roomScope(assessment);
            panel = starts.isBefore(ends)
                    ? RoomAvailabilityPresentation.panel(bookingService,
                            scope.rooms(), starts, ends,
                            selectedCandidates.size(), null, roomId,
                            selectedInvigilators,
                            id -> SessionRequestPresentation.personName(
                                    peopleService, id),
                            forceProposals,
                            RoomHierarchyFilter.unitLabels(scope.rooms(),
                                    unitHierarchyService), scope.linkedRoomIds())
                            .withScope(RoomHierarchyFilter.scopeNotice(scope),
                                    "", "", false, !scope.anyLinked())
                    : RoomAvailabilityPanel.waiting(true, selectedCandidates.size());
        }
        catch (RuntimeException exception)
        {
            panel = RoomAvailabilityPanel.waiting(true, selectedCandidates.size());
        }
        String retakeBlocked = "";
        String retakeCandidateIds = "";
        if (retakeValidator != null)
        {
            try
            {
                retakeValidator.validateGate(assessmentId,
                        OffsetDateTime.now(java.time.ZoneOffset.UTC));
            }
            catch (IllegalArgumentException exception)
            {
                retakeBlocked = exception.getMessage();
            }
            retakeCandidateIds = retakeValidator
                    .eligibleRetakeCandidates(assessmentId).stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
        }
        Views.render(request, response, new ProfessorRequestView(offeringId.toString(),
                assessmentId.toString(), assessment.title(),
                course == null ? "" : SessionRequestPresentation.courseLabel(course),
                hierarchy, assessment.durationMinutes(), startsAt, endsAt, candidates,
                invigilators, panel, error, Web.param(request, "sessionKind"))
                .withRetakeGate(retakeBlocked, retakeCandidateIds));
    }

    /**
     * Rooms fetched for a professor request: the hierarchy branch of
     * the exam only. A professor never widens to every room; when no
     * room is attached, the panel says so and an administrator attaches
     * one or approves with an explicit widening.
     */
    private RoomHierarchyFilter.Scope roomScope(Assessment assessment)
    {
        List<AssessmentHierarchyService.Path> paths =
                assessment == null || hierarchyService == null ? List.of()
                        : hierarchyService.pathsForAssessment(assessment);
        return RoomHierarchyFilter.visible(roomService.findAll(), paths,
                unitHierarchyService, null, false, null);
    }

    /**
     * @brief Computes the default session start as 08:00 on the next weekday in the institution zone, formatted for a local datetime input.
     * @return the formatted default start value
     */
    private static String defaultStartInput()
    {
        LocalDate day = LocalDate.now(Web.INSTITUTION_ZONE).plusDays(1);
        while (day.getDayOfWeek().getValue() >= 6)
        {
            day = day.plusDays(1);
        }
        return Web.localInput(day.atTime(LocalTime.of(8, 0))
                .atZone(Web.INSTITUTION_ZONE).toOffsetDateTime());
    }

    private record ProfessorIdentity(long personId, String name)
    {
    }

    private record Context(Map<UUID, Assessment> assessments, Map<UUID, Room> rooms,
                           Map<UUID, Course> courses)
    {
    }
}
