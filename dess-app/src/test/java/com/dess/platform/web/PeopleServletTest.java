package com.dess.platform.web;

import com.dess.academic.application.UnitScopeService;
import com.dess.academic.exception.OutsideUnitScopeException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.CreateStudentCommand;
import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.exception.PersonNotFoundException;
import com.dess.platform.web.view.PeopleView;
import com.dess.security.application.InvitationService;
import com.dess.security.application.SendMailService;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.application.PageResult;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** People page: reactivation (PPL-3), write guard (R3) and group names (R1). */
class PeopleServletTest
{
    private static final long PERIOD_ID = 7L;
    private static final long STUDENT_ID = 101L;
    private static final long TEACHER_ID = 201L;

    private PeopleServlet servlet;
    private Map<Long, Person> people;
    private List<GroupEnrollment> enrollments;
    private InMemoryGroupRepository groups;
    private List<String> createdInClass;
    private static final UUID SCIENCE_CLASS = UUID.randomUUID();

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new PeopleServlet();
        people = new HashMap<>();
        people.put(STUDENT_ID, new Person(STUDENT_ID, "ada@example.org", "Lovelace", "Ada", false));
        people.put(TEACHER_ID, new Person(TEACHER_ID, "alan@example.org", "Turing", "Alan", false));
        enrollments = new ArrayList<>();
        groups = new InMemoryGroupRepository();

        setField(servlet, "peopleService", peopleService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "groupEnrollmentService", enrollmentService());
        setField(servlet, "studentGroupService", new StudentGroupService(groups));
        setField(servlet, "periodService", periodService());
        setField(servlet, "unitScopeService", unitScope());
        setField(servlet, "hierarchyService", hierarchy());
        createdInClass = new ArrayList<>();
    }

    @Test
    void reactivatingAStudentMakesTheRecordActiveAgain() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("section", "students", "action", "reactivate",
                "id", String.valueOf(STUDENT_ID)), new HashMap<>()), response.proxy());

        assertEquals(302, response.status);
        assertTrue(people.get(STUDENT_ID).active());
    }

    @Test
    void reactivatingATeacherMakesTheRecordActiveAgain() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("section", "teachers", "action", "reactivate",
                "id", String.valueOf(TEACHER_ID)), new HashMap<>()), response.proxy());

        assertEquals(302, response.status);
        assertTrue(response.redirect.endsWith("/app/people?section=teachers"));
        assertTrue(people.get(TEACHER_ID).active());
    }

    @Test
    void reactivatingAnUnknownStudentShowsAnError() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("section", "students", "action", "reactivate",
                "id", "999"), attributes), response.proxy());

        assertEquals(400, response.status);
        assertTrue(((PeopleView) attributes.get("page")).getErrors().containsKey("form"));
    }

    @Test
    void reactivatingWithAMalformedIdShowsAnError() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("section", "students", "action", "reactivate",
                "id", "abc"), attributes), response.proxy());

        assertEquals(400, response.status);
        assertFalse(people.get(STUDENT_ID).active());
    }

    @Test
    void readOnlyUserCannotReactivate() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(professor(), Map.of("section", "students", "action", "reactivate",
                "id", String.valueOf(STUDENT_ID)), new HashMap<>()), response.proxy());

        assertEquals(403, response.status);
        assertFalse(people.get(STUDENT_ID).active());
    }

    @Test
    void readOnlyUserSeesTheListWithoutWriteActions() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(professor(), Map.of(), attributes), new FakeResponse().proxy());

        assertEquals(Boolean.FALSE, attributes.get("canWrite"));
    }

    @Test
    void classIsTheLeafGroupShownWithItsParentsAndOnlyLeavesAreOffered() throws Exception
    {
        StudentGroup a = groups.save(new StudentGroup("A", "A", "unit", PERIOD_ID));
        StudentGroup a2 = groups.save(new StudentGroup("A2", "A2", "unit", PERIOD_ID, a.id()));
        StudentGroup a21 = groups.save(new StudentGroup("A21", "A21", "unit", PERIOD_ID, a2.id()));
        enrollments.add(new GroupEnrollment(UUID.randomUUID(), STUDENT_ID, a21.id(),
                PERIOD_ID, Instant.now(), null));
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of("includeInactive", "true"), attributes),
                new FakeResponse().proxy());

        PeopleView view = (PeopleView) attributes.get("page");
        assertEquals("A › A2 › A21", view.getStudentGroups().get(STUDENT_ID));
        assertEquals(List.of(a21.id().toString()),
                view.getGroupOptions().stream().map(option -> option.getValue()).toList());
        assertTrue(view.getGroupOptions().get(0).getLabel().startsWith("A › A2 › A21 · "),
                view.getGroupOptions().get(0).getLabel());
    }

    @Test
    void studentListNamesGroupsInsteadOfShowingTheirCodes() throws Exception
    {
        StudentGroup group = groups.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", "unit", PERIOD_ID));
        enrollments.add(new GroupEnrollment(UUID.randomUUID(), STUDENT_ID, group.id(),
                PERIOD_ID, Instant.now(), null));
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of("includeInactive", "true"), attributes),
                new FakeResponse().proxy());

        PeopleView view = (PeopleView) attributes.get("page");
        assertEquals("Licence 3 Info", view.getStudentGroups().get(STUDENT_ID));
        assertEquals(1, view.getGroupOptions().size());
        String option = view.getGroupOptions().get(0).getLabel();
        assertTrue(option.startsWith("Licence 3 Info · 2026-2027"), option);
        assertFalse(option.contains("L3-INFO"), option);
    }

    @Test
    void aLimitedAccountCannotManageTeachers() throws Exception
    {
        FakeResponse response = new FakeResponse();
        Map<String, Object> attributes = new HashMap<>();

        servlet.doPost(request(facultyEditor(), Map.of("section", "teachers", "action",
                "reactivate", "id", String.valueOf(TEACHER_ID)), new HashMap<>()), response.proxy());
        servlet.doGet(request(facultyEditor(), Map.of("section", "teachers"), attributes),
                new FakeResponse().proxy());

        assertEquals(403, response.status);
        assertFalse(people.get(TEACHER_ID).active());
        assertEquals(Boolean.FALSE, attributes.get("canWrite"), "no teacher form is shown");
        assertTrue(((PeopleView) attributes.get("page")).getScopeNote()
                .contains("Faculty of Sciences"));
    }

    @Test
    void aLimitedAccountCannotTouchAStudentOutsideItsUnit() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(facultyEditor(), Map.of("section", "students", "action",
                "reactivate", "id", String.valueOf(STUDENT_ID)), new HashMap<>()),
                response.proxy());

        assertEquals(403, response.status);
        assertFalse(people.get(STUDENT_ID).active());
    }

    @Test
    void aLimitedAccountSeesOnlyTheStudentsOfItsUnit() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(facultyEditor(), Map.of("includeInactive", "true"), attributes),
                new FakeResponse().proxy());

        PeopleView view = (PeopleView) attributes.get("page");
        assertTrue(view.getStudents().isEmpty(), "Ada is in no class of the unit");
        assertEquals(Boolean.TRUE, attributes.get("canWrite"));
        assertTrue(view.getScopeNote().contains("Faculty of Sciences"), view.getScopeNote());
    }

    @Test
    void aLimitedAccountMustCreateTheStudentInOneOfItsClasses() throws Exception
    {
        Map<String, String> student = Map.of("section", "students", "action", "create",
                "firstName", "Hery", "lastName", "Rakoto", "email", "hery@example.org",
                "registrationNumber", "SCI-1");
        Map<String, Object> noClass = new HashMap<>();
        Map<String, Object> outside = new HashMap<>();
        FakeResponse missing = new FakeResponse();
        FakeResponse refused = new FakeResponse();
        FakeResponse created = new FakeResponse();

        servlet.doPost(request(facultyEditor(), student, noClass), missing.proxy());
        servlet.doPost(request(facultyEditor(), with(student, "groupId",
                UUID.randomUUID().toString()), outside), refused.proxy());
        servlet.doPost(request(facultyEditor(), with(student, "groupId", SCIENCE_CLASS.toString()),
                new HashMap<>()), created.proxy());

        assertEquals(400, missing.status);
        assertTrue(((PeopleView) noClass.get("page")).getErrors().containsKey("groupId"));
        assertEquals(400, refused.status);
        assertEquals("hery@example.org", ((PeopleView) outside.get("page")).getForm().get("email"),
                "the typed values stay after a refusal");
        assertEquals(302, created.status);
        assertEquals(List.of("SCI-1"), createdInClass);
    }

    @Test
    void creatingATeacherCreatesAProfessorInvitation() throws Exception
    {
        final String[] invited = new String[2];
        final EmailMessage[] sentMessage = new EmailMessage[1];

        InvitationService invitations = (InvitationService) Proxy.newProxyInstance(
                InvitationService.class.getClassLoader(),
                new Class<?>[]{InvitationService.class},
                (proxy, method, args) -> {
                    if ("invite".equals(method.getName()) && args.length == 3)
                    {
                        invited[0] = (String) args[0];
                        invited[1] = (String) args[1];
                        OffsetDateTime now = OffsetDateTime.parse("2026-12-20T12:00:00Z");
                        return new AccountInvitation("inv-1", invited[0], invited[1], "admin",
                                "0123456789abcdef", now, now.plusDays(7), null, null, null);
                    }
                    return null;
                });
        setField(servlet, "invitationService", invitations);
        setField(servlet, "sendMailService", (SendMailService) (EmailMessage message) -> {
            sentMessage[0] = message;
            return true;
        });

        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), Map.of(
                "section", "teachers",
                "firstName", "Grace",
                "lastName", "Hopper",
                "email", "grace@example.org",
                "academicRank", "Professeure"), new HashMap<>()), response.proxy());

        assertEquals(302, response.status);
        assertEquals("grace@example.org", invited[0]);
        assertEquals(RoleCatalog.PROFESSOR, invited[1]);
        assertEquals("grace@example.org", sentMessage[0].destinataire());
        assertTrue(sentMessage[0].contenuHtml().contains(
                "http://localhost:8080/dess/join?token=0123456789abcdef"));
    }

    @Test
    void creatingAStudentCreatesAStudentInvitation() throws Exception
    {
        final String[] invited = new String[2];

        InvitationService invitations = (InvitationService) Proxy.newProxyInstance(
                InvitationService.class.getClassLoader(),
                new Class<?>[]{InvitationService.class},
                (proxy, method, args) -> {
                    if ("invite".equals(method.getName()) && args.length == 3)
                    {
                        invited[0] = (String) args[0];
                        invited[1] = (String) args[1];
                        OffsetDateTime now = OffsetDateTime.parse("2026-12-20T12:00:00Z");
                        return new AccountInvitation("inv-2", invited[0], invited[1], "admin",
                                "abcdef0123456789", now, now.plusDays(7), null, null, null);
                    }
                    return null;
                });
        setField(servlet, "invitationService", invitations);
        setField(servlet, "sendMailService", (SendMailService) (EmailMessage message) -> true);

        FakeResponse response = new FakeResponse();
        servlet.doPost(request(admin(), Map.of(
                "section", "students",
                "firstName", "Ada",
                "lastName", "Lovelace",
                "email", "ada@example.org",
                "registrationNumber", "REG-2026-001"), new HashMap<>()), response.proxy());

        assertEquals(302, response.status);
        assertEquals("ada@example.org", invited[0]);
        assertEquals(RoleCatalog.STUDENT, invited[1]);
    }

    private static Map<String, String> with(Map<String, String> base, String key, String value)
    {
        Map<String, String> copy = new HashMap<>(base);
        copy.put(key, value);
        return copy;
    }

    private static SessionUser facultyEditor()
    {
        return SessionUser.from(new UserAccount("u-fac", "fac", "Faculty Editor", "hash", true,
                Set.of(RoleCatalog.forModule("people", true)), "fac-sci"));
    }

    /** Ada and every group of the tests are outside the faculty; only SCIENCE_CLASS is in. */
    private UnitScopeService unitScope()
    {
        return (UnitScopeService) Proxy.newProxyInstance(UnitScopeService.class.getClassLoader(),
                new Class<?>[]{UnitScopeService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "studentsInScope" -> Set.of();
                    case "studentInScope", "unitInScope" -> false;
                    case "groupInScope" -> SCIENCE_CLASS.equals(args[0]);
                    case "createStudentInGroup" ->
                    {
                        if (!SCIENCE_CLASS.equals(args[1]))
                        {
                            throw new OutsideUnitScopeException("test");
                        }
                        createdInClass.add(((CreateStudentCommand) args[0]).registrationNumber());
                        yield 500L;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static HierarchyService hierarchy()
    {
        return (HierarchyService) Proxy.newProxyInstance(HierarchyService.class.getClassLoader(),
                new Class<?>[]{HierarchyService.class},
                (proxy, method, args) -> "getById".equals(method.getName())
                        ? Optional.of(new OrganizationalUnit("fac-sci", "SCI", "Faculty of Sciences",
                        null, "faculty", null, Map.of()))
                        : null);
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator",
                "hash", true, Set.of(RoleCatalog.admin())));
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-prof", "prof", "Professor",
                "hash", true, Set.of(RoleCatalog.professor())));
    }

    private PeopleService peopleService()
    {
        return (PeopleService) Proxy.newProxyInstance(PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" -> Optional.ofNullable(people.get((Long) args[0]));
                    case "pageStudents" -> PageResult.of(
                            List.of(new StudentProfile(STUDENT_ID, "REG-101")),
                            (Integer) args[2], (Integer) args[3]);
                    case "pageTeachers" -> PageResult.of(
                            List.of(new TeacherProfile(TEACHER_ID, "Professeur")),
                            (Integer) args[2], (Integer) args[3]);
                    case "reactivateStudent" -> setActive((Long) args[0], STUDENT_ID);
                    case "reactivateTeacher" -> setActive((Long) args[0], TEACHER_ID);
                    default -> null;
                });
    }

    /** Mirrors the repositories: only the right kind of record can be reactivated. */
    private Object setActive(long id, long expected)
    {
        Person person = people.get(id);
        if (id != expected || person == null)
        {
            throw new PersonNotFoundException("introuvable : " + id);
        }
        people.put(id, new Person(id, person.email(), person.lastName(), person.firstName(), true));
        return null;
    }

    private GroupEnrollmentService enrollmentService()
    {
        return (GroupEnrollmentService) Proxy.newProxyInstance(
                GroupEnrollmentService.class.getClassLoader(),
                new Class<?>[]{GroupEnrollmentService.class},
                (proxy, method, args) -> "listByStudent".equals(method.getName())
                        ? enrollments.stream().filter(item -> item.studentId() == (Long) args[0]).toList()
                        : List.of());
    }

    private static PeriodService periodService()
    {
        List<AcademicPeriod> periods = List.of(
                new AcademicPeriod(PERIOD_ID, "2026-2027", 1, PeriodType.SEMESTER, 2, "S1"));
        return (PeriodService) Proxy.newProxyInstance(PeriodService.class.getClassLoader(),
                new Class<?>[]{PeriodService.class},
                (proxy, method, args) -> "listAll".equals(method.getName()) ? periods : null);
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static HttpServletRequest request(SessionUser user, Map<String, String> params,
                                              Map<String, Object> attributes)
    {
        Map<String, Object> sessionData = new HashMap<>();
        sessionData.put(SessionUser.SESSION_ATTRIBUTE, user);
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> sessionData.get(args[0]);
                    case "setAttribute" -> sessionData.put((String) args[0], args[1]);
                    case "removeAttribute" -> sessionData.remove(args[0]);
                    default -> null;
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getSession" -> session;
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> attributes.put((String) args[0], args[1]);
                    case "getContextPath" -> "/dess";
                    case "getRequestDispatcher" -> Proxy.newProxyInstance(
                            RequestDispatcher.class.getClassLoader(),
                            new Class<?>[]{RequestDispatcher.class}, (d, m, a) -> null);
                    case "getScheme" -> "http";
                    case "getServerPort" -> 8080;
                    case "getServerName" -> "localhost";
                    default -> null;
                });
    }

    private static final class FakeResponse
    {
        int status = 200;
        String redirect;

        HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus", "sendError" -> {
                            status = (Integer) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            status = 302;
                            redirect = (String) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class InMemoryGroupRepository extends StudentGroupRepository
    {
        private final Map<UUID, StudentGroup> values = new LinkedHashMap<>();

        @Override
        public StudentGroup save(StudentGroup group)
        {
            values.put(group.id(), group);
            return group;
        }

        @Override
        public Optional<StudentGroup> findById(UUID id)
        {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public List<StudentGroup> findAll()
        {
            return List.copyOf(values.values());
        }

        @Override
        public boolean existsByNameAndPeriod(String name, long periodId)
        {
            return values.values().stream()
                    .anyMatch(group -> group.name().trim().equalsIgnoreCase(name.trim())
                            && group.academicPeriodId() == periodId);
        }
    }
}
