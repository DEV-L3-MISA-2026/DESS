package com.dess.platform.web;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.ProgramEnrollmentService;
import com.dess.academic.application.ProgramService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.AcademicProgram;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.ProgramEnrollment;
import com.dess.academic.domain.ProgramVersion;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.domain.TeachingSession;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.AttendanceService;
import com.dess.assessment.application.AttendanceTokenService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.Result;
import com.dess.assessment.domain.PlacementMode;
import com.dess.assessment.domain.ResultStatus;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.PeriodRow;
import com.dess.platform.web.view.StudentAcademicView;
import com.dess.platform.web.view.StudentCourseRow;
import com.dess.platform.web.view.StudentDashboardView;
import com.dess.platform.web.view.StudentExamRow;
import com.dess.platform.web.view.StudentExamsView;
import com.dess.platform.web.view.StudentQrView;
import com.dess.platform.web.view.StudentGroupRow;
import com.dess.platform.web.view.StudentMessageView;
import com.dess.platform.web.view.StudentProgramRow;
import com.dess.platform.web.view.StudentResultRow;
import com.dess.platform.web.view.StudentResultsView;
import com.dess.platform.web.view.StudentScheduleView;
import com.dess.platform.web.view.StudentSessionRow;
import com.dess.platform.web.view.Views;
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
 * Student space: dashboard, academic information, timetable, exams and results.
 *
 * <p>Every query is scoped to the student linked to the signed-in account by email.
 * The request never carries a student identifier, so a student cannot read another
 * student's data by changing a parameter. The security filter blocks the student role
 * from the administrative routes, and this servlet checks the role again.</p>
 *
 * <p>Exam scope: a student sees only their own seat number, never the other
 * candidates or the full room plan, even when several levels share the room.
 * A result is shown only after its whole assessment result set is published
 * through the existing publication service; before that, no score and no
 * result status reach this page or the dashboard count.</p>
 */
@WebServlet(urlPatterns = {"/app/student", "/app/student/*"})
public class StudentDashboardServlet extends HttpServlet
{
    private static final Logger LOGGER =
            Logger.getLogger(StudentDashboardServlet.class.getName());
    private static final int DASHBOARD_LIMIT = 5;

    @Inject
    private PeopleService peopleService;

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private ProgramEnrollmentService programEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private PeriodService periodService;

    @Inject
    private CourseOfferingService courseOfferingService;

    @Inject
    private CourseService courseService;

    @Inject
    private TeachingSessionService teachingSessionService;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private ResultService resultService;

    @Inject
    private RoomService roomService;

    @Inject
    private ProgramService programService;

    @Inject
    private AttendanceService attendanceService;

    @Inject
    private AttendanceTokenService attendanceTokenService;

    /**
     * @brief Exposes flash, requires the STUDENT role and a linked student profile, then renders the section named by the path, with message or error views on failure.
     * @param request current request, carrying the path info and session user
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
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

        if (!user.hasRole(RoleCatalog.STUDENT))
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try
        {
            StudentIdentity identity = resolveStudent(user);
            if (identity == null)
            {
                Views.render(request, response, new StudentMessageView(
                        Messages.get("student.profileMissing.title"),
                        Messages.get("student.profileMissing.message")));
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
                case "dashboard" -> renderDashboard(request, response, identity);
                case "academic" -> renderAcademic(request, response, identity);
                case "schedule" -> renderSchedule(request, response, identity);
                case "exams" -> renderExams(request, response, identity);
                case "results" -> renderResults(request, response, identity);
                case "exam-qr" -> renderExamQr(request, response, identity);
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
        catch (RuntimeException exception)
        {
            LOGGER.log(Level.SEVERE, "Failed to render student space", exception);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Views.render(request, response, new StudentMessageView(
                    Messages.get("student.error.title"),
                    Messages.get("student.error.message")));
        }
    }

    /**
     * @brief Maps the request path info to a student section name, defaulting an empty or root path to dashboard and unknown paths to null.
     * @param pathInfo servlet path info, may be null or empty
     * @return section name, or null when the path is unknown
     */
    private static String section(String pathInfo)
    {
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo))
        {
            return "dashboard";
        }

        return switch (pathInfo)
        {
            case "/academic" -> "academic";
            case "/schedule" -> "schedule";
            case "/exams" -> "exams";
            case "/results" -> "results";
            case "/exam-qr" -> "exam-qr";
            default -> null;
        };
    }

    /**
     * @brief Resolves the student person linked to the signed-in user email, with registration number, or returns null when no student profile is linked.
     * @param user signed-in user whose username is the email
     * @return identity of the linked student, or null
     */
    private StudentIdentity resolveStudent(SessionUser user)
    {
        try
        {
            Optional<Person> person = peopleService.findByEmail(user.getUsername());
            if (person.isEmpty() || !peopleService.studentExists(person.get().id()))
            {
                return null;
            }

            Person found = person.get();
            String registration = peopleService.listStudents().stream()
                    .filter(student -> student.personId() == found.id())
                    .map(StudentProfile::registrationNumber)
                    .findFirst()
                    .orElse("");

            return new StudentIdentity(found.id(),
                    found.firstName() + " " + found.lastName(),
                    found.email(), registration);
        }
        catch (IllegalArgumentException exception)
        {
            return null;
        }
    }

    /**
     * @brief Renders the dashboard view with counts and the next upcoming teaching sessions and exams, cancelled exams included, limited per list.
     * @param request current request
     * @param response current response
     * @param identity resolved student identity, scoping every query
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void renderDashboard(HttpServletRequest request, HttpServletResponse response,
                                 StudentIdentity identity) throws ServletException, IOException
    {
        StudentData data = loadData(identity);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        List<StudentSessionRow> upcomingSessions = data.teachingSessions().stream()
                .filter(session -> !session.isCancelled())
                .filter(session -> !session.startsAt().isBefore(now))
                .sorted(Comparator.comparing(TeachingSession::startsAt)
                        .thenComparing(TeachingSession::id))
                .limit(DASHBOARD_LIMIT)
                .map(session -> sessionRow(session, data))
                .toList();

        // Cancelled future sessions stay visible with a cancelled badge, so a
        // cancellation or a reschedule never looks like a silent disappearance.
        List<StudentExamRow> upcomingExams = data.exams().stream()
                .filter(session -> !session.endsAt().isBefore(now))
                .sorted(Comparator.comparing(ExamSession::startsAt)
                        .thenComparing(ExamSession::id))
                .limit(DASHBOARD_LIMIT)
                .map(session -> examRow(session, data))
                .toList();

        Views.render(request, response, new StudentDashboardView(
                identity.name(), identity.registrationNumber(), identity.email(),
                data.groupEnrollments().size(), data.teachingSessions().size(),
                data.exams().size(), data.results().size(), upcomingSessions,
                upcomingExams));
    }

    /**
     * @brief Renders the academic view with the student program, group and course rows.
     * @param request current request
     * @param response current response
     * @param identity resolved student identity, scoping every query
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void renderAcademic(HttpServletRequest request, HttpServletResponse response,
                                StudentIdentity identity) throws ServletException, IOException
    {
        StudentData data = loadData(identity);

        List<StudentProgramRow> programs = data.programEnrollments().stream()
                .map(enrollment -> programRow(enrollment, data))
                .toList();

        List<StudentGroupRow> groups = data.groupEnrollments().stream()
                .map(enrollment -> groupRow(enrollment, data))
                .toList();

        List<StudentCourseRow> courses = data.offerings().stream()
                .map(offering -> courseRow(offering, data))
                .sorted(Comparator.comparing(StudentCourseRow::getCode,
                        String.CASE_INSENSITIVE_ORDER))
                .toList();

        Views.render(request, response, new StudentAcademicView(programs, groups, courses));
    }

    /**
     * @brief Renders the schedule view with all teaching session rows sorted by start and id.
     * @param request current request
     * @param response current response
     * @param identity resolved student identity, scoping every query
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void renderSchedule(HttpServletRequest request, HttpServletResponse response,
                                StudentIdentity identity) throws ServletException, IOException
    {
        StudentData data = loadData(identity);
        List<StudentSessionRow> sessions = data.teachingSessions().stream()
                .sorted(Comparator.comparing(TeachingSession::startsAt)
                        .thenComparing(TeachingSession::id))
                .map(session -> sessionRow(session, data))
                .toList();

        Views.render(request, response, new StudentScheduleView(sessions));
    }

    /**
     * @brief Renders the exams view with the student exam rows sorted by start and id.
     * @param request current request
     * @param response current response
     * @param identity resolved student identity, scoping every query
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void renderExams(HttpServletRequest request, HttpServletResponse response,
                             StudentIdentity identity) throws ServletException, IOException
    {
        StudentData data = loadData(identity);
        List<StudentExamRow> exams = data.exams().stream()
                .sorted(Comparator.comparing(ExamSession::startsAt)
                        .thenComparing(ExamSession::id))
                .map(session -> examRow(session, data))
                .toList();

        Views.render(request, response, new StudentExamsView(exams));
    }

    /**
     * Personal attendance QR for one session where this student is a
     * candidate. Another session, or another student, is refused:
     * the request never carries a student identifier.
     */
    private void renderExamQr(HttpServletRequest request, HttpServletResponse response,
                              StudentIdentity identity) throws ServletException, IOException
    {
        UUID sessionId;
        try
        {
            sessionId = UUID.fromString(Web.param(request, "sessionId"));
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        ExamSession session = examSessionService.findById(sessionId).orElse(null);
        if (session == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!session.candidatePersonIds().contains(identity.personId())
                || session.isCancelled())
        {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        StudentData data = loadData(identity);
        Assessment assessment = data.assessmentsById().get(session.assessmentId());
        Room room = data.roomsById().get(session.roomId());
        OffsetDateTime expiresAt = session.endsAt().plusHours(2);
        String token = attendanceTokenService.issue(session.id(), identity.personId(),
                expiresAt);
        String seatLabel;
        boolean freePlacement = attendanceService.state(session.id()).placementMode()
                == PlacementMode.FREE;
        Integer mySeat = freePlacement ? null : data.seatBySession().get(session.id());
        java.util.List<com.dess.platform.web.view.StudentQrView.SeatCell> anonymousSeats =
                new java.util.ArrayList<>();
        if (room != null)
        {
            var layout = room.effectiveLayout();
            for (var position : layout.positions())
            {
                int aislesBefore = (int) layout.aisleAfterColumns().stream()
                        .filter(column -> column < position.column()).count();
                anonymousSeats.add(new com.dess.platform.web.view.StudentQrView.SeatCell(
                        position.seatNumber(), position.row(),
                        position.column() + aislesBefore,
                        mySeat != null && mySeat == position.seatNumber(),
                        layout.isBlocked(position.seatNumber())));
            }
        }
        if (freePlacement)
        {
            seatLabel = Messages.get("attendance.student.seatFree");
        }
        else
        {
            Integer seat = data.seatBySession().get(session.id());
            seatLabel = seat == null
                    ? Messages.get("attendance.student.seatUnknown")
                    : Messages.get("attendance.student.seatAssigned", seat);
        }
        Views.render(request, response, new StudentQrView(
                assessment == null ? Messages.get("student.unknownAssessment")
                        : assessment.title(),
                courseLabel(data.course(assessment == null ? null : assessment.courseId())),
                room == null ? Messages.get("student.unknownRoom")
                        : room.code() + " - " + room.name(),
                Web.moment(session.startsAt()), Web.moment(session.endsAt()),
                seatLabel, QrSvg.render(token),
                attendanceTokenService.manualCode(session.id(), identity.personId()),
                Messages.get("attendance.student.expires", Web.moment(expiresAt)),
                anonymousSeats, freePlacement));
    }

    /**
     * @brief Renders the results view with published result rows sorted by newest update first.
     * @param request current request
     * @param response current response
     * @param identity resolved student identity, scoping every query
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void renderResults(HttpServletRequest request, HttpServletResponse response,
                               StudentIdentity identity) throws ServletException, IOException
    {
        StudentData data = loadData(identity);
        List<StudentResultRow> results = data.results().stream()
                .sorted(Comparator.comparing(Result::updatedAt).reversed()
                        .thenComparing(Result::id))
                .map(result -> resultRow(result, data))
                .toList();

        Views.render(request, response, new StudentResultsView(results));
    }

    /**
     * @brief Loads every email-scoped student datum (groups, periods, offerings, exams, own seats, published results and programs) into one snapshot.
     * @param identity resolved student identity
     * @return snapshot of the student data
     */
    private StudentData loadData(StudentIdentity identity)
    {
        List<GroupEnrollment> groupEnrollments =
                groupEnrollmentService.listByStudent(identity.personId());
        Set<UUID> groupIds = groupEnrollments.stream()
                .map(GroupEnrollment::groupId)
                .collect(Collectors.toCollection(HashSet::new));

        Map<UUID, StudentGroup> groupsById = new HashMap<>();
        for (UUID groupId : groupIds)
        {
            studentGroupService.findById(groupId).ifPresent(group ->
                    groupsById.put(groupId, group));
        }

        Map<Long, AcademicPeriod> periodsById = periodService.listAll().stream()
                .filter(period -> period.id() != null)
                .collect(Collectors.toMap(AcademicPeriod::id, Function.identity(),
                        (first, second) -> first));

        Set<Long> periodIds = groupEnrollments.stream()
                .map(GroupEnrollment::academicPeriodId)
                .collect(Collectors.toCollection(HashSet::new));

        List<CourseOffering> offerings = periodIds.stream()
                .flatMap(periodId -> courseOfferingService.findByPeriod(periodId).stream())
                .filter(offering -> offering.groupIds().stream().anyMatch(groupIds::contains))
                .toList();

        Map<UUID, Course> coursesById = courseService.list().stream()
                .collect(Collectors.toMap(Course::id, Function.identity(),
                        (first, second) -> first));

        Map<UUID, Room> roomsById = roomService.findAll().stream()
                .collect(Collectors.toMap(Room::id, Function.identity(),
                        (first, second) -> first));

        List<TeachingSession> teachingSessions = offerings.stream()
                .flatMap(offering -> teachingSessionService.findByOffering(offering.id()).stream())
                .toList();

        List<ExamSession> exams = examSessionService.findAll().stream()
                .filter(session -> session.candidatePersonIds()
                        .contains(identity.personId()))
                .toList();

        Map<UUID, Assessment> assessmentsById = assessmentService.list().stream()
                .collect(Collectors.toMap(Assessment::id, Function.identity(),
                        (first, second) -> first));

        // Only this student's own seat per session is kept. The seating list
        // of the shared room is never exposed to a student.
        Map<UUID, Integer> seatBySession = new HashMap<>();
        for (ExamSession exam : exams)
        {
            examSessionService.seatingList(exam.id()).stream()
                    .filter(seat -> seat.personId() == identity.personId())
                    .findFirst()
                    .ifPresent(seat -> seatBySession.put(exam.id(), seat.seatNumber()));
        }

        // Publication gate: an unpublished result set shows nothing at all,
        // neither score nor status, here or in the dashboard count.
        List<Result> results = resultService.listByStudent(identity.personId()).stream()
                .filter(result -> resultService.publicationFor(result.assessmentId())
                        .isPresent())
                .toList();

        List<ProgramEnrollment> programEnrollments =
                programEnrollmentService.listByStudent(identity.personId());

        Map<Long, ProgramVersion> versionsById = new LinkedHashMap<>();
        for (ProgramEnrollment enrollment : programEnrollments)
        {
            programService.findVersion(enrollment.programVersionId())
                    .ifPresent(version -> versionsById.put(version.id(), version));
        }

        Map<Long, AcademicProgram> programsById =
                programService.listAll().stream()
                        .filter(program -> program.id() != null)
                        .collect(Collectors.toMap(
                                AcademicProgram::id,
                                Function.identity(), (first, second) -> first));

        return new StudentData(groupEnrollments, groupsById, periodsById, offerings,
                coursesById, roomsById, teachingSessions, exams, assessmentsById,
                seatBySession, results, programEnrollments, versionsById, programsById);
    }

    /**
     * @brief Builds a teaching session row with course, room and cancelled or confirmed badge.
     * @param stored teaching session to display
     * @param data loaded student data used for lookups
     * @return row view model for the session
     */
    private StudentSessionRow sessionRow(TeachingSession stored, StudentData data)
    {
        CourseOffering offering = data.offering(stored.courseOfferingId());
        String course = offering == null
                ? Messages.get("student.unknownCourse")
                : courseLabel(data.course(offering.courseId()));
        Room room = data.roomsById().get(stored.roomId());
        String roomLabel = room == null
                ? Messages.get("student.unknownRoom")
                : room.code() + " - " + room.name();
        Badge status = stored.isCancelled()
                ? Badge.booking(false)
                : Badge.confirmed();

        return new StudentSessionRow(Web.moment(stored.startsAt()),
                Web.moment(stored.endsAt()), course, roomLabel, status);
    }

    /**
     * @brief Builds an exam row with assessment, type, course, room, own seat label and cancelled or confirmed badge.
     * @param session exam session to display
     * @param data loaded student data used for lookups
     * @return row view model for the exam
     */
    private StudentExamRow examRow(ExamSession session, StudentData data)
    {
        Assessment assessment = data.assessmentsById().get(session.assessmentId());
        String title = assessment == null
                ? Messages.get("student.unknownAssessment")
                : assessment.title();
        String type = assessment == null
                ? ""
                : AssessmentPresentation.typeLabel(assessment.type());
        String course = assessment == null
                ? Messages.get("student.unknownCourse")
                : courseLabel(data.course(assessment.courseId()));
        Room room = data.roomsById().get(session.roomId());
        String roomLabel = room == null
                ? Messages.get("student.unknownRoom")
                : room.code() + " - " + room.name();
        Badge status = session.isCancelled()
                ? Badge.booking(false)
                : Badge.confirmed();
        Integer seat = data.seatBySession().get(session.id());
        String seatLabel = seat == null
                ? Messages.get("student.seat.none")
                : Messages.get("student.seat.label", seat);

        return new StudentExamRow(Web.moment(session.startsAt()),
                Web.moment(session.endsAt()), title, type, course, roomLabel,
                seatLabel, status, session.id().toString());
    }

    /**
     * @brief Builds a result row with score label, status badge and V or NV validity flag computed from the assessment maximum score.
     * @param result result to display
     * @param data loaded student data used for lookups
     * @return row view model for the result
     */
    private StudentResultRow resultRow(Result result, StudentData data)
    {
        Assessment assessment = data.assessmentsById().get(result.assessmentId());
        String title = assessment == null
                ? Messages.get("student.unknownAssessment")
                : assessment.title();
        String course = assessment == null
                ? Messages.get("student.unknownCourse")
                : courseLabel(data.course(assessment.courseId()));
        String type = assessment == null
                ? ""
                : AssessmentPresentation.typeLabel(assessment.type());
        String score = assessment == null
                ? (result.status() == ResultStatus.SCORED
                        ? ResultPresentation.plain(result.score())
                        : Messages.get("results.noScore"))
                : ResultPresentation.scoreLabel(result, assessment.maximumScore());

        boolean valid = assessment != null
                && result.status() == ResultStatus.SCORED
                && result.score() != null
                && result.score().multiply(java.math.BigDecimal.valueOf(2))
                        .compareTo(assessment.maximumScore()) >= 0;
        return new StudentResultRow(title, course, type, score,
                ResultPresentation.statusBadge(result.status()),
                valid ? "V" : "NV",
                Web.moment(result.updatedAt()));
    }

    /**
     * @brief Builds a program row with program and version labels, enrollment dates and status badge.
     * @param enrollment program enrollment to display
     * @param data loaded student data used for lookups
     * @return row view model for the program enrollment
     */
    private StudentProgramRow programRow(ProgramEnrollment enrollment, StudentData data)
    {
        ProgramVersion version = data.versionsById().get(enrollment.programVersionId());
        var program = version == null ? null : data.programsById().get(version.programId());
        String programLabel = program == null
                ? Messages.get("student.noProgram")
                : program.code() + " - " + program.name();
        String versionCode = version == null ? "" : version.code();
        Badge status = switch (enrollment.status())
        {
            case ACTIVE -> Badge.active(true);
            case COMPLETED -> Badge.of("ok", Messages.get("badge.completed"));
            case WITHDRAWN -> Badge.of("off", Messages.get("badge.withdrawn"));
        };

        return new StudentProgramRow(programLabel, versionCode,
                enrollment.startDate() == null ? "" : enrollment.startDate().toString(),
                enrollment.endDate() == null ? "" : enrollment.endDate().toString(),
                status);
    }

    /**
     * @brief Builds a group row with group code and name, period label and enrollment moment.
     * @param enrollment group enrollment to display
     * @param data loaded student data used for lookups
     * @return row view model for the group enrollment
     */
    private StudentGroupRow groupRow(GroupEnrollment enrollment, StudentData data)
    {
        StudentGroup group = data.groupsById().get(enrollment.groupId());
        AcademicPeriod period = data.periodsById().get(enrollment.academicPeriodId());
        return new StudentGroupRow(
                group == null ? Messages.get("student.unknownGroup") : group.code(),
                group == null ? "" : group.name(),
                periodLabel(period),
                Web.moment(OffsetDateTime.ofInstant(enrollment.enrolledAt(),
                        ZoneOffset.UTC)));
    }

    /**
     * @brief Builds a course row with course code and title, period label and sorted group codes of the offering.
     * @param offering course offering to display
     * @param data loaded student data used for lookups
     * @return row view model for the course offering
     */
    private StudentCourseRow courseRow(CourseOffering offering, StudentData data)
    {
        Course course = data.course(offering.courseId());
        AcademicPeriod period = data.periodsById().get(offering.academicPeriodId());
        String groupCodes = offering.groupIds().stream()
                .map(groupId -> data.groupsById().get(groupId))
                .filter(Objects::nonNull)
                .map(StudentGroup::code)
                .sorted()
                .collect(Collectors.joining(", "));

        return new StudentCourseRow(
                course == null ? Messages.get("student.unknownCourse") : course.code(),
                course == null ? "" : course.title(),
                periodLabel(period),
                groupCodes);
    }

    /**
     * @brief Returns the code and title label of the course, or the unknown-course label when the course is null.
     * @param course course to label, may be null
     * @return course label, or the unknown-course label
     */
    private static String courseLabel(Course course)
    {
        return course == null
                ? Messages.get("student.unknownCourse")
                : course.code() + " - " + course.title();
    }

    /**
     * @brief Returns the academic year plus term label of the period, or the unknown-period label when the period is null.
     * @param period period to label, may be null
     * @return period label, or the unknown-period label
     */
    private static String periodLabel(AcademicPeriod period)
    {
        if (period == null)
        {
            return Messages.get("student.unknownPeriod");
        }

        return period.academicYear() + " · "
                + PeriodRow.termLabel(period.type(), period.term(), period.label());
    }

    private record StudentIdentity(long personId, String name, String email,
                                   String registrationNumber)
    {
    }

    private record StudentData(
            List<GroupEnrollment> groupEnrollments,
            Map<UUID, StudentGroup> groupsById,
            Map<Long, AcademicPeriod> periodsById,
            List<CourseOffering> offerings,
            Map<UUID, Course> coursesById,
            Map<UUID, Room> roomsById,
            List<TeachingSession> teachingSessions,
            List<ExamSession> exams,
            Map<UUID, Assessment> assessmentsById,
            Map<UUID, Integer> seatBySession,
            List<Result> results,
            List<ProgramEnrollment> programEnrollments,
            Map<Long, ProgramVersion> versionsById,
            Map<Long, AcademicProgram> programsById)
    {
        /**
         * @brief Returns the course with the given id from the snapshot map, or null when absent.
         * @param id course id to look up
         * @return course, or null when absent
         */
        Course course(UUID id)
        {
            return coursesById.get(id);
        }

        /**
         * @brief Returns the offering with the given id from the snapshot list, or null when absent.
         * @param id offering id to look up
         * @return offering, or null when absent
         */
        CourseOffering offering(UUID id)
        {
            return offerings.stream()
                    .filter(offering -> offering.id().equals(id))
                    .findFirst()
                    .orElse(null);
        }
    }
}
