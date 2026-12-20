package com.dess.platform.web;

import com.dess.academic.application.CourseOfferingService;
import com.dess.academic.application.CourseService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.TeachingSessionService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.TeachingSessionConflictException;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.assessment.application.ExamSessionService;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.application.UnitTypeService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.OfferingRow;
import com.dess.platform.web.view.SchedulingView;
import com.dess.platform.web.view.TreeNode;
import com.dess.scheduling.application.BookingConflict;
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
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scheduling page (SCH-1): names instead of codes (R1) and translated messages (R5). */
class SchedulingServletPagesTest
{
    private static final long PERIOD_ID = 3L;

    private final Course course = Course.create("CRS-8F2A", "Algorithmique");
    private final StudentGroup group = new StudentGroup("L3-A", "Groupe A", "unit-1", PERIOD_ID);
    private final Room room = Room.create("A101", "Amphi A", 40);
    private final Map<String, Object> session = new HashMap<>();
    private SchedulingServlet servlet;
    private CourseOffering offering;
    private String redirect;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new SchedulingServlet();
        offering = new CourseOffering(UUID.randomUUID(), course.id(), PERIOD_ID,
                List.of(group.id()), Instant.now());
        OrganizationalUnit faculty = new OrganizationalUnit("unit-1", "UNIT-7Q", "Sciences", "",
                "FACULTY", null, Map.of());

        setField("authorizationService", new AuthorizationServiceImpl());
        setField("roomService", fake(RoomService.class, Map.of(
                "findAll", args -> List.of(room),
                "activate", args -> room)));
        setField("bookingService", fake(BookingService.class, Map.of()));
        setField("periodService", fake(PeriodService.class, Map.of(
                "listAll", args -> List.of(new AcademicPeriod(PERIOD_ID, "2026-2027", 1)))));
        setField("courseOfferingService", fake(CourseOfferingService.class, Map.of(
                "findByPeriod", args -> List.of(offering))));
        setField("courseService", fake(CourseService.class, Map.of("get", args -> course)));
        setField("teachingSessionService", fake(TeachingSessionService.class, Map.of()));
        setField("examSessionService", fake(ExamSessionService.class, Map.of()));
        setField("hierarchyService", fake(HierarchyService.class, Map.of(
                "getById", args -> Optional.of(faculty),
                "getRoots", args -> List.of(faculty))));
        setField("peopleService", fake(PeopleService.class, Map.of(
                "findById", args -> Optional.of(new Person(42L, "grace@example.org",
                        "Hopper", "Grace", true)))));
        setField("unitTypeService", fake(UnitTypeService.class, Map.of(
                "getByCode", args -> Optional.of(UnitTypeDefinition.of("FACULTY", "Faculté")))));
        setField("studentGroupRepository", new StudentGroupRepository()
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return group.id().equals(id) ? Optional.of(group) : Optional.empty();
            }

            @Override
            public List<StudentGroup> findByPeriod(long periodId)
            {
                return List.of(group);
            }
        });
    }

    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void anOfferingIsNamedByCourseTitleAndClassNameWithoutCodes() throws Exception
    {
        SchedulingView view = get(Map.of("section", "plan"));

        assertEquals(List.of("Algorithmique \u00b7 Groupe A \u00b7 2026-2027 " + com.dess.platform.web.view.PeriodRow.termLabel(com.dess.academic.domain.PeriodType.TRIMESTER, 1, null)),
                view.getOfferings().stream().map(OfferingRow::getLabel).toList());
    }

    @Test
    void theTimetableTreeShowsClassNamesAndUnitTypeNames() throws Exception
    {
        Messages.use(Locale.FRENCH);

        SchedulingView view = get(Map.of("section", "timetable", "select", "unit-1"));

        List<TreeNode> classes = view.getSelection();
        assertEquals("Groupe A", classes.get(0).getLabel());
        assertEquals("Classe", classes.get(0).getSublabel());
        assertEquals("Faculté", view.getTree().get(0).getSublabel());
        for (TreeNode node : view.getTree())
        {
            assertFalse(node.getSublabel().contains("UNIT-7Q"), "generated unit code shown");
            assertFalse(node.getSublabel().contains("FACULTY"), "unit type code shown");
        }
    }

    @Test
    void reactivatingARoomSaysSoInFrench() throws Exception
    {
        Messages.use(Locale.FRENCH);

        post(Map.of("action", "reactivateRoom", "roomId", room.id().toString()));

        assertEquals("La salle A101 a été réactivée.", session.get("flashMessage"));
    }

    @Test
    void aFailedMoveNeverShowsTheTechnicalReason() throws Exception
    {
        Messages.use(Locale.ENGLISH);

        post(Map.of("action", "moveOccupation", "bookingId", UUID.randomUUID().toString(),
                "ownerType", "SESSION", "ownerId", UUID.randomUUID().toString(),
                "roomId", room.id().toString(), "date", "2027-01-15", "startTime", "09:00"));

        String flash = (String) session.get("flashMessage");
        assertEquals("The occupation could not be moved: " + Messages.get("error.invalidInput"), flash);
    }

    @Test
    void aRefusedPlanShowsTheEnteredValuesAgain() throws Exception
    {
        Messages.use(Locale.FRENCH);
        setField("teachingSessionService", fake(TeachingSessionService.class, Map.of(
                "create", args ->
                {
                    throw new TeachingSessionConflictException("room A101 is already booked");
                })));

        post(Map.of("action", "planSession", "offeringId", offering.id().toString(),
                "roomId", room.id().toString(), "date", "2027-01-15",
                "startsAt", "09:00", "endsAt", "11:00"));

        assertEquals("/app/scheduling?section=plan&offeringId=" + offering.id()
                + "&roomId=" + room.id() + "&date=2027-01-15&startsAt=09%3A00&endsAt=11%3A00",
                redirect);
        String flash = (String) session.get("flashMessage");
        assertFalse(flash.contains("already booked"), flash);

        Map<String, String> back = new HashMap<>();
        for (String pair : redirect.substring(redirect.indexOf('?') + 1).split("&"))
        {
            String[] parts = pair.split("=", 2);
            back.put(parts[0], java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8));
        }
        SchedulingView view = get(back);

        assertEquals("2027-01-15", view.getPlanForm().get("date"));
        assertEquals("09:00", view.getPlanForm().get("startsAt"));
        assertEquals(view.getOfferings().get(0).getLabel(), view.getPlanOfferingLabel());
        assertEquals("A101 - Amphi A", view.getPlanRoomLabel());
    }

    @Test
    void aRoomConflictNamesTheRoomAndTheTimeInFrench() throws Exception
    {
        Messages.use(Locale.FRENCH);
        refusePlanWith(new BookingConflict(BookingConflict.Kind.ROOM, UUID.randomUUID().toString(),
                "A101", OffsetDateTime.parse("2027-01-15T08:00Z"),
                OffsetDateTime.parse("2027-01-15T10:00Z"), "EXAM_SESSION"));

        assertEquals("La séance n'a pas pu être planifiée : La salle A101 est déjà occupée "
                + "le 2027-01-15 de 11:00 à 13:00 (heure locale) par : Session d'examen.",
                session.get("flashMessage"));
    }

    @Test
    void aTeacherConflictNamesTheTeacherNotTheirNumber() throws Exception
    {
        Messages.use(Locale.ENGLISH);
        refusePlanWith(new BookingConflict(BookingConflict.Kind.TEACHER, "42", "",
                OffsetDateTime.parse("2027-01-15T09:30Z"),
                OffsetDateTime.parse("2027-01-15T11:30Z"), "SESSION"));

        assertEquals("The session could not be planned: Teacher Grace Hopper is already taken "
                + "on 2027-01-15 from 12:30 to 14:30 (local time) by: Teaching session.",
                session.get("flashMessage"));
    }

    @Test
    void anUnknownTeacherIsDescribedWithoutANumber() throws Exception
    {
        Messages.use(Locale.FRENCH);
        setField("peopleService", fake(PeopleService.class, Map.of()));
        refusePlanWith(new BookingConflict(BookingConflict.Kind.TEACHER, "42", "",
                OffsetDateTime.parse("2027-01-15T09:30Z"),
                OffsetDateTime.parse("2027-01-15T11:30Z"), "SESSION"));

        String flash = (String) session.get("flashMessage");
        assertTrue(flash.contains("L'enseignant de ce cours est déjà pris"), flash);
        assertFalse(flash.contains("42"), flash);
    }

    @Test
    void aGroupConflictNamesTheClassAndHidesItsId() throws Exception
    {
        Messages.use(Locale.FRENCH);
        String groupId = UUID.randomUUID().toString();
        refusePlanWith(new BookingConflict(BookingConflict.Kind.STUDENT_GROUP, groupId,
                "Groupe A", OffsetDateTime.parse("2027-01-15T09:00Z"),
                OffsetDateTime.parse("2027-01-15T11:00Z"), "SESSION"));

        String flash = (String) session.get("flashMessage");
        assertTrue(flash.contains("La classe Groupe A est déjà prise"), flash);
        assertFalse(flash.contains(groupId), flash);
    }

    @Test
    void theWeekIsWrittenWithFullMonthNamesSoNoDotIsDoubled() throws Exception
    {
        Messages.use(Locale.FRENCH);

        SchedulingView view = get(Map.of("section", "availability", "day", "2026-12-18"));

        assertEquals("lundi 14 décembre - samedi 19 décembre",
                view.getAvailabilityNavigation().getWeekLabel());
        assertEquals("vendredi 18 décembre",
                view.getAvailabilityNavigation().getSelectedDayLabel());
    }

    @Test
    void aRoomTooSmallForTheClassIsExplainedWithBothSizes() throws Exception
    {
        Messages.use(Locale.FRENCH);
        setField("teachingSessionService", fake(TeachingSessionService.class, Map.of(
                "create", args ->
                {
                    throw new RoomCapacityExceededException("A101", 40, 45);
                })));

        post(Map.of("action", "planSession", "offeringId", offering.id().toString(),
                "roomId", room.id().toString(), "date", "2027-01-15",
                "startsAt", "09:00", "endsAt", "11:00"));

        assertEquals("La séance n'a pas pu être planifiée : La salle A101 est trop petite : "
                + "elle accueille 40 personnes et 45 sont attendues.", session.get("flashMessage"));
    }

    private void refusePlanWith(BookingConflict conflict) throws Exception
    {
        setField("teachingSessionService", fake(TeachingSessionService.class, Map.of(
                "create", args ->
                {
                    throw new TeachingSessionConflictException("conflict for logs", conflict);
                })));
        post(Map.of("action", "planSession", "offeringId", offering.id().toString(),
                "roomId", room.id().toString(), "date", "2027-01-15",
                "startsAt", "09:00", "endsAt", "11:00"));
    }

    private SchedulingView get(Map<String, String> params) throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        servlet.doGet(request(params, attributes), response());
        return (SchedulingView) attributes.get("page");
    }

    private void post(Map<String, String> params) throws Exception
    {
        servlet.doPost(request(params, new HashMap<>()), response());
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
        Field field = SchedulingServlet.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(servlet, value);
    }

    private HttpServletRequest request(Map<String, String> params, Map<String, Object> attributes)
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
