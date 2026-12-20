package com.dess.platform.web;

import com.dess.assessment.application.AssessmentService;
import com.dess.assessment.application.EligibilityService;
import com.dess.assessment.application.ExamSessionService;
import com.dess.assessment.domain.ExamSession;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.ScheduleWizardView;
import com.dess.scheduling.application.BookingService;
import com.dess.scheduling.application.RoomCapacityExceededException;
import com.dess.scheduling.application.RoomService;
import com.dess.scheduling.domain.Room;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief The exam session wizard refuses a room too small for the chosen candidates, in
 *        words, and never leaves a half made session behind.
 */
class ScheduleWizardCapacityTest
{
    private final UUID assessmentId = UUID.randomUUID();
    private final Room room = Room.create("A101", "Amphi A", 2);
    private final Map<String, Object> session = new HashMap<>();
    private final List<UUID> cancelled = new ArrayList<>();
    private ScheduleWizardServlet servlet;
    private String redirect;

    @BeforeEach
    void setUp() throws Exception
    {
        Messages.use(Locale.FRENCH);
        servlet = new ScheduleWizardServlet();
        setField("authorizationService", new AuthorizationServiceImpl());
        setField("assessmentService", fake(AssessmentService.class, Map.of()));
        setField("bookingService", fake(BookingService.class, Map.of(
                "isExamRoomAvailable", args -> true,
                "examRoomUsedCapacity", args -> 0,
                "findAll", args -> List.of())));
        setField("roomService", fake(RoomService.class, Map.of(
                "findById", args -> Optional.of(room),
                "findAll", args -> List.of(room))));
        setField("peopleService", fake(PeopleService.class, Map.of(
                "listStudents", args -> List.of(new StudentProfile(21L, "REG-0001"),
                        new StudentProfile(22L, "REG-0002"),
                        new StudentProfile(23L, "REG-0003")))));
        setField("eligibilityService", fake(EligibilityService.class, Map.of(
                "eligibleStudents", args -> List.of(21L, 22L, 23L))));
        setField("examSessionService", fake(ExamSessionService.class, Map.of()));

        ScheduleDraft draft = new ScheduleDraft();
        Map<String, String> errors = new HashMap<>();
        assertTrue(draft.setAssessment(assessmentId.toString(), Set.of(assessmentId.toString()),
                errors));
        draft.chooseSessionKind(
                "NORMAL");
        assertTrue(draft.setSlot(room.id().toString(), "2027-01-15T09:00", "2027-01-15T11:00",
                Set.of(room.id().toString()), errors), errors.toString());
        session.put(ScheduleWizardServlet.DRAFT_ATTRIBUTE, draft);
    }

    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void tooManyCandidatesForTheRoomStayOnTheRoomStep() throws Exception
    {
        // Wizard order: type step 2, candidates step 3, room step 4, so the
        // exact candidate count is known when the room is chosen.
        draft().setCandidates(List.of("21", "22", "23"), Set.of(21L, 22L, 23L),
                new HashMap<>());

        ScheduleWizardView view = postRoom();

        assertEquals(4, view.getStep());
        assertEquals("Trop de candidats pour cette salle : 2 places utiles, "
                        + "0 déjà utilisées, 3 candidats demandés.",
                view.getErrors().get("form"));
    }

    @Test
    void candidatesThatFitTheRoomGoOnToPlaces() throws Exception
    {
        draft().setCandidates(List.of("21", "22"), Set.of(21L, 22L), new HashMap<>());

        ScheduleWizardView view = postRoom();

        assertEquals(5, view.getStep());
        assertTrue(view.getErrors().isEmpty(), view.getErrors().toString());
    }

    @Test
    void aCapacityRefusalAtCreationLeavesNoHalfMadeSession() throws Exception
    {
        // The room shrank after the room step: creation is atomic with its
        // candidates, so a refusal saves nothing and needs no cancellation.
        draft().setCandidates(List.of("21", "22"), Set.of(21L, 22L), new HashMap<>());
        draft().setSlot(room.id().toString(), "2027-01-15T09:00", "2027-01-15T11:00",
                Set.of(room.id().toString()), new HashMap<>());
        draft().setPlacement(new PlacementForm.Proposal(
                com.dess.assessment.domain.PlacementMode.FREE,
                Map.of(), List.of()), Set.of(), new HashMap<>());
        draft().setInvigilators(List.of(), Set.of(), new HashMap<>());
        setField("examSessionService", fake(ExamSessionService.class, Map.of(
                "createWithCandidates", args ->
                {
                    throw new RoomCapacityExceededException("A101", 1, 2);
                },
                "cancel", args ->
                {
                    cancelled.add((UUID) args[0]);
                    return null;
                })));

        ScheduleWizardView view = post("create");

        assertEquals(List.of(), cancelled);
        assertNull(redirect);
        assertEquals(4, view.getStep());
        assertTrue(view.getErrors().get("form").startsWith("La salle A101 est trop petite"),
                view.getErrors().toString());
    }

    private ScheduleDraft draft()
    {
        return (ScheduleDraft) session.get(ScheduleWizardServlet.DRAFT_ATTRIBUTE);
    }

    private ScheduleWizardView postRoom() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        servlet.doPost(request(Map.of("action", "next4", "roomId", room.id().toString(),
                "startsAt", "2027-01-15T09:00", "endsAt", "2027-01-15T11:00"),
                new String[0], attributes), response());
        return (ScheduleWizardView) attributes.get("page");
    }

    private ScheduleWizardView post(String action, String... candidateIds) throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        servlet.doPost(request(Map.of("action", action), candidateIds, attributes), response());
        return (ScheduleWizardView) attributes.get("page");
    }

    /** An interface fake: named methods answer, the others return an empty value. */
    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type, Map<String, Function<Object[], Object>> answers)
    {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) ->
                {
                    Function<Object[], Object> answer = answers.get(method.getName());
                    if (answer != null)
                    {
                        return answer.apply(args);
                    }
                    Class<?> returns = method.getReturnType();
                    if (List.class.isAssignableFrom(returns))
                    {
                        return List.of();
                    }
                    if (Optional.class.equals(returns))
                    {
                        return Optional.empty();
                    }
                    if (returns == boolean.class)
                    {
                        return false;
                    }
                    if (returns == int.class || returns == long.class)
                    {
                        return 0;
                    }
                    return null;
                });
    }

    private void setField(String name, Object value) throws Exception
    {
        Field field = ScheduleWizardServlet.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(servlet, value);
    }

    private HttpServletRequest request(Map<String, String> params, String[] candidateIds,
                                       Map<String, Object> attributes)
    {
        session.put(SessionUser.SESSION_ATTRIBUTE, SessionUser.from(new UserAccount("u-admin",
                "admin", "Administrator", "hash", true, Set.of(RoleCatalog.admin()))));
        HttpSession httpSession = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> session.get(args[0]);
                    case "setAttribute" -> session.put((String) args[0], args[1]);
                    case "removeAttribute" -> session.remove(args[0]);
                    default -> null;
                });
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getParameterValues" -> "candidateId".equals(args[0])
                            && candidateIds.length > 0 ? candidateIds : null;
                    case "getSession" -> httpSession;
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> attributes.put((String) args[0], args[1]);
                    case "getContextPath" -> "";
                    case "getRequestDispatcher" -> Proxy.newProxyInstance(
                            RequestDispatcher.class.getClassLoader(),
                            new Class<?>[]{RequestDispatcher.class}, (d, m, a) -> null);
                    default -> null;
                });
    }

    private HttpServletResponse response()
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("sendRedirect".equals(method.getName()))
                    {
                        redirect = (String) args[0];
                    }
                    return null;
                });
    }
}
