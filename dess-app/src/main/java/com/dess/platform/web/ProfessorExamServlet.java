package com.dess.platform.web;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.dess.academic.application.CourseService;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.Course;
import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.application.ResultService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.ResultPublication;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.Badge;
import com.dess.platform.web.view.ProfessorCandidateRow;
import com.dess.platform.web.view.ProfessorExamRow;
import com.dess.platform.web.view.ProfessorExamsView;
import com.dess.platform.web.view.ProfessorMessageView;
import com.dess.platform.web.view.ProfessorSessionView;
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
 * Professor exam space, read only.
 *
 * <p>Scope is only what belongs to the exam sessions this professor
 * invigilates: the session list, one session detail with candidates, seats
 * and the shared room plan, the other invigilators, and the publication
 * state of the linked assessment. No course, group or teaching session, no
 * score entry and no publication action live here.</p>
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
    @Inject
    private PeopleService peopleService;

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
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
        catch (RuntimeException exception)
        {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            Views.render(request, response, new ProfessorMessageView(
                    Messages.get("professor.error.title"),
                    Messages.get("professor.error.message")));
        }
    }

    private static String section(String pathInfo)
    {
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo))
        {
            return "home";
        }
        return "/session".equals(pathInfo) ? "session" : null;
    }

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

    private static Badge statusBadge(ExamSession session)
    {
        return session.isCancelled() ? Badge.booking(false) : Badge.confirmed();
    }

    private static Badge publicationBadge(Optional<ResultPublication> publication)
    {
        return publication.isPresent()
                ? Badge.of("ok", Messages.get("professor.publication.published"))
                : Badge.of("warn", Messages.get("professor.publication.notPublished"));
    }

    private static String roomLabel(Room room)
    {
        return room == null
                ? Messages.get("student.unknownRoom")
                : room.code() + " - " + room.name();
    }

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

    private record ProfessorIdentity(long personId, String name)
    {
    }

    private record Context(Map<UUID, Assessment> assessments, Map<UUID, Room> rooms,
                           Map<UUID, Course> courses)
    {
    }
}
