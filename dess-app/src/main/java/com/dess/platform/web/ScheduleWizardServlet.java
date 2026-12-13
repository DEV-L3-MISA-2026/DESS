package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSessionConflictException;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.ScheduleWizardView;
import com.dess.platform.web.view.Views;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Step-by-step exam session scheduling wizard.
 *
 * <p>Five steps, no id to paste: the assessment and the room are picked from
 * searchable lists, candidates and invigilators from named checkboxes, then a
 * review screen creates the session. The draft lives in the HTTP session and
 * is cleared on creation or cancellation.</p>
 */
@WebServlet("/app/exam-sessions/schedule")
public class ScheduleWizardServlet extends HttpServlet
{
    static final String DRAFT_ATTRIBUTE = "dess.scheduleDraft";

    @Inject
    private AssessmentService assessmentService;

    @Inject
    private RoomService roomService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private ExamSessionService examSessionService;

    @Inject
    private EligibilityService eligibilityService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.ASSESSMENT_WRITE))
        {
            return;
        }

        render(request, response, step(request, draft(request)), Web.form(), Map.of());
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

        ScheduleDraft draft = draft(request);
        String action = Web.param(request, "action");
        Map<String, String> form = Web.form(request, "assessmentId", "roomId",
                "startsAt", "endsAt");
        Map<String, String> errors = Web.errors();

        switch (action == null ? "" : action)
        {
            case "next1" ->
            {
                if (draft.setAssessment(form.get("assessmentId"), assessmentIds(), errors))
                {
                    render(request, response, 2, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 1, form, errors);
                }
            }
            case "next2" ->
            {
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else if (draft.setSlot(form.get("roomId"), form.get("startsAt"),
                        form.get("endsAt"), roomIds(), errors))
                {
                    render(request, response, 3, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 2, form, errors);
                }
            }
            case "next3" ->
            {
                if (!draft.hasAssessment())
                {
                    render(request, response, 1, Web.form(), Map.of());
                }
                else if (draft.setCandidates(checked(request, "candidateId"),
                        eligibleIds(draft), errors))
                {
                    render(request, response, 4, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 3, form, errors);
                }
            }
            case "next4" ->
            {
                if (!draft.hasSlot())
                {
                    render(request, response, 2, Web.form(), Map.of());
                }
                else if (draft.setInvigilators(checked(request, "invigilatorId"),
                        teacherIds(), errors))
                {
                    render(request, response, 5, Web.form(), Map.of());
                }
                else
                {
                    render(request, response, 4, form, errors);
                }
            }
            case "back" -> render(request, response,
                    Math.max(1, step(request, draft) - 1), Web.form(), Map.of());
            case "create" -> create(request, response, draft);
            case "cancel" ->
            {
                request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
                Web.redirect(request, response, "/app/exam-sessions");
            }
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Unknown action.");
        }
    }

    private void create(HttpServletRequest request, HttpServletResponse response,
                        ScheduleDraft draft)
            throws ServletException, IOException
    {
        if (!draft.hasAssessment() || !draft.hasSlot())
        {
            render(request, response, 1, Web.form(), Map.of());
            return;
        }

        try
        {
            var session = examSessionService.create(
                    UUID.fromString(draft.getAssessmentId()),
                    UUID.fromString(draft.getRoomId()),
                    LocalDateTime.parse(draft.getStartsAt()).atOffset(ZoneOffset.UTC),
                    LocalDateTime.parse(draft.getEndsAt()).atOffset(ZoneOffset.UTC),
                    draft.getInvigilatorIds(),
                    Web.currentUser(request).getUsername());

            if (!draft.getCandidateIds().isEmpty())
            {
                examSessionService.withCandidates(session.id(), draft.getCandidateIds());
            }

            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success",
                    "Exam session " + session.id() + " was scheduled.");
            Web.redirect(request, response, "/app/exam-sessions");
        }
        catch (ExamSessionConflictException exception)
        {
            render(request, response, 2, Web.form(),
                    Map.of("form", exception.getMessage()));
        }
        catch (IllegalArgumentException exception)
        {
            render(request, response, 5, Web.form(),
                    Map.of("form", exception.getMessage()));
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException
    {
        ScheduleDraft draft = draft(request);
        ScheduleWizardView view = new ScheduleWizardView(step, title(step),
                options(request, draft, step), form, errors,
                recap(request, draft, step), review(request, draft, step));

        Views.render(request, response, view);
    }

    private List<Option> options(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        return switch (step)
        {
            case 1 -> assessmentOptions(draft);
            case 2 -> roomOptions(draft);
            case 3 -> candidateOptions(draft);
            case 4 -> invigilatorOptions();
            default -> List.of();
        };
    }

    private List<Option> assessmentOptions(ScheduleDraft draft)
    {
        return assessmentService.list().stream()
                .filter(Assessment::active)
                .map(assessment -> Option.of(assessment.id().toString(),
                        AssessmentPresentation.label(assessment.id(),
                                AssessmentPresentation.labels(assessmentService.list())),
                        assessment.id().toString().equals(draft.getAssessmentId())))
                .toList();
    }

    private List<Option> roomOptions(ScheduleDraft draft)
    {
        return roomService.findAll().stream()
                .map(room -> Option.of(room.id().toString(),
                        room.code() + " - " + room.name(),
                        room.id().toString().equals(draft.getRoomId())))
                .toList();
    }

    private List<Option> candidateOptions(ScheduleDraft draft)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();
        List<Long> eligible = draft.hasAssessment()
                ? eligibilityService.eligibleStudents(UUID.fromString(draft.getAssessmentId()),
                        studentIds)
                : List.of();

        return eligible.stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId),
                        draft.getCandidateIds().contains(personId)))
                .toList();
    }

    private List<Option> invigilatorOptions()
    {
        return teacherIds().stream()
                .map(personId -> Option.of(String.valueOf(personId),
                        personName(personId) + " - teacher", false))
                .toList();
    }

    private List<String> recap(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        if (step < 2)
        {
            return List.of();
        }

        List<String> lines = new ArrayList<>();
        lines.add("Assessment: " + assessmentLabel(draft));

        if (step >= 3)
        {
            lines.add("Room: " + roomLabel(draft) + " - "
                    + draft.getStartsAt() + " to " + draft.getEndsAt() + " UTC");
        }

        if (step >= 4)
        {
            lines.add("Candidates: " + names(draft.getCandidateIds()));
        }

        return lines;
    }

    private List<String> review(HttpServletRequest request, ScheduleDraft draft, int step)
    {
        if (step != 5)
        {
            return List.of();
        }

        return List.of("Assessment: " + assessmentLabel(draft),
                "Room: " + roomLabel(draft),
                "Starts: " + draft.getStartsAt() + " UTC",
                "Ends: " + draft.getEndsAt() + " UTC",
                "Candidates: " + names(draft.getCandidateIds()),
                "Invigilators: " + names(draft.getInvigilatorIds()));
    }

    private String assessmentLabel(ScheduleDraft draft)
    {
        if (!draft.hasAssessment())
        {
            return "-";
        }

        UUID id = UUID.fromString(draft.getAssessmentId());
        return AssessmentPresentation.label(id,
                AssessmentPresentation.labels(assessmentService.list()));
    }

    private String roomLabel(ScheduleDraft draft)
    {
        if (draft.getRoomId() == null)
        {
            return "-";
        }

        return roomService.findById(UUID.fromString(draft.getRoomId()))
                .map(room -> room.code() + " - " + room.name())
                .orElse("Unknown room");
    }

    private String names(List<Long> personIds)
    {
        if (personIds.isEmpty())
        {
            return "none";
        }

        return personIds.stream()
                .map(this::personName)
                .collect(Collectors.joining(", "));
    }

    private String personName(long personId)
    {
        return peopleService.findById(personId)
                .map(person -> person.firstName() + " " + person.lastName()
                        + " (" + personId + ")")
                .orElse("Person " + personId);
    }

    private Set<String> assessmentIds()
    {
        return assessmentService.list().stream()
                .filter(Assessment::active)
                .map(assessment -> assessment.id().toString())
                .collect(Collectors.toSet());
    }

    private Set<String> roomIds()
    {
        return roomService.findAll().stream()
                .map(room -> room.id().toString())
                .collect(Collectors.toSet());
    }

    private Set<Long> eligibleIds(ScheduleDraft draft)
    {
        List<Long> studentIds = peopleService.listStudents().stream()
                .map(StudentProfile::personId)
                .toList();

        return Set.copyOf(eligibilityService.eligibleStudents(
                UUID.fromString(draft.getAssessmentId()), studentIds));
    }

    private Set<Long> teacherIds()
    {
        return peopleService.listTeachers().stream()
                .map(TeacherProfile::personId)
                .collect(Collectors.toSet());
    }

    private static List<String> checked(HttpServletRequest request, String name)
    {
        String[] values = request.getParameterValues(name);
        return values == null ? List.of() : Arrays.asList(values);
    }

    private ScheduleDraft draft(HttpServletRequest request)
    {
        var session = request.getSession();
        Object existing = session.getAttribute(DRAFT_ATTRIBUTE);

        if (existing instanceof ScheduleDraft draft)
        {
            return draft;
        }

        ScheduleDraft created = new ScheduleDraft();
        session.setAttribute(DRAFT_ATTRIBUTE, created);
        return created;
    }

    private int step(HttpServletRequest request, ScheduleDraft draft)
    {
        int wanted;

        try
        {
            wanted = Integer.parseInt(Web.param(request, "step"));
        }
        catch (NumberFormatException exception)
        {
            return 1;
        }

        int highest = draft.hasAssessment() ? draft.hasSlot() ? 5 : 2 : 1;
        return Math.min(Math.max(1, wanted), highest);
    }

    private static String title(int step)
    {
        return switch (step)
        {
            case 1 -> "1. Assessment";
            case 2 -> "2. Room and time";
            case 3 -> "3. Candidates";
            case 4 -> "4. Invigilators";
            default -> "5. Review";
        };
    }
}
