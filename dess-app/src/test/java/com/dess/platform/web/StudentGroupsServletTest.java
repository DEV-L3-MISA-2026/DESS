package com.dess.platform.web;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.PeriodService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.StudentGroup;
import com.dess.academic.exception.DuplicateEnrollmentException;
import com.dess.academic.infrastructure.StudentGroupRepository;
import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.GroupMembersView;
import com.dess.platform.web.view.GroupsView;
import com.dess.shared.i18n.Messages;
import com.dess.platform.web.view.GroupMemberRow;
import com.dess.platform.web.view.GroupRow;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentGroupsServletTest
{
    private static final long PERIOD_ID = 7L;
    private static final String UNIT_ID = "unit-info";
    private static final String PARENT_UNIT_ID = "unit-sci";

    private StudentGroupsServlet servlet;
    private InMemoryGroupRepository groupRepository;
    private List<GroupEnrollment> enrollments;
    private List<StudentProfile> students;
    private Map<Long, Person> people;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new StudentGroupsServlet();
        groupRepository = new InMemoryGroupRepository();
        enrollments = new ArrayList<>();
        students = List.of(new StudentProfile(101L, "REG-101"));
        people = Map.of(101L, new Person(101L, "ada@example.org", "Lovelace",
                "Ada", true));

        setField(servlet, "groupService",
                new StudentGroupService(groupRepository, null, null, UNIT_ID::equals));
        setField(servlet, "periodService", periodServiceProxy());
        setField(servlet, "enrollmentService", enrollmentServiceProxy());
        setField(servlet, "peopleService", peopleServiceProxy());
        setField(servlet, "institutionService", institutionServiceProxy());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void groupsPageExposesOwningUnitsAndPeriodsForSelects() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(admin(), Map.of(), attributes, new HashMap<>(), forward),
                response.proxy());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/academic/groups/index.jsp", forward.get());
        GroupsView view = (GroupsView) attributes.get("page");
        assertNotNull(view);
        assertEquals(2, view.getOwningUnits().size());
        assertEquals(UNIT_ID, view.getOwningUnits().get(1).getValue());
        assertEquals(2, view.getPeriods().size());
        assertEquals(String.valueOf(PERIOD_ID), view.getPeriods().get(1).getValue());
    }

    @Test
    void groupFormOffersLastEntitiesAndParentGroups() throws Exception
    {
        StudentGroup a = groupRepository.save(new StudentGroup("A", "A", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of(), attributes, new HashMap<>(),
                new AtomicReference<>()), new FakeResponse().proxy());

        GroupsView view = (GroupsView) attributes.get("page");
        assertTrue(view.getOwningUnits().stream().noneMatch(
                option -> option.getValue().equals(PARENT_UNIT_ID)), "unit with sub-units offered");
        assertEquals("", view.getParentGroups().get(0).getValue());
        assertEquals(a.id().toString(), view.getParentGroups().get(1).getValue());
        assertTrue(view.getParentGroups().get(1).getLabel().startsWith("A · "),
                view.getParentGroups().get(1).getLabel());
    }

    @Test
    void createsA2ThenA21AndListsThemAsATree() throws Exception
    {
        StudentGroup a = groupRepository.save(new StudentGroup("A", "A", UNIT_ID, PERIOD_ID));

        FakeResponse first = new FakeResponse();
        servlet.doPost(request(admin(), Map.of("action", "createGroup", "name", "A2",
                "owningUnitId", UNIT_ID, "periodId", String.valueOf(PERIOD_ID),
                "parentId", a.id().toString()), new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), first.proxy());
        StudentGroup a2 = groupRepository.findByPeriod(PERIOD_ID).stream()
                .filter(group -> group.name().equals("A2")).findFirst().orElseThrow();
        FakeResponse second = new FakeResponse();
        servlet.doPost(request(admin(), Map.of("action", "createGroup", "name", "A21",
                "owningUnitId", UNIT_ID, "periodId", String.valueOf(PERIOD_ID),
                "parentId", a2.id().toString()), new HashMap<>(), new HashMap<>(),
                new AtomicReference<>()), second.proxy());

        assertEquals(302, first.status);
        assertEquals(302, second.status);
        assertEquals(a.id(), a2.parentId());
        Map<String, Object> attributes = new HashMap<>();
        servlet.doGet(request(admin(), Map.of(), attributes, new HashMap<>(),
                new AtomicReference<>()), new FakeResponse().proxy());
        List<GroupRow> rows = ((GroupsView) attributes.get("page")).getGroups();
        assertEquals(List.of("A", "A2", "A21"), rows.stream().map(GroupRow::getName).toList());
        assertEquals(List.of(0, 1, 2), rows.stream().map(GroupRow::getDepth).toList());
        assertEquals("A2", rows.get(2).getParentName());
        assertFalse(rows.get(1).isLeaf());
        assertTrue(rows.get(2).isLeaf());
    }

    @Test
    void unitWithSubUnitsIsRefusedWithItsName() throws Exception
    {
        setField(servlet, "groupService", new StudentGroupService(groupRepository, null, null,
                Set.of(UNIT_ID, PARENT_UNIT_ID)::contains, UNIT_ID::equals, null));
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of("action", "createGroup", "name", "A",
                "owningUnitId", PARENT_UNIT_ID, "periodId", String.valueOf(PERIOD_ID)),
                attributes, new HashMap<>(), new AtomicReference<>()), response.proxy());

        assertEquals(400, response.status);
        assertTrue(groupRepository.findByPeriod(PERIOD_ID).isEmpty());
        String message = ((GroupsView) attributes.get("page")).getGroupErrors().get("owningUnitId");
        assertTrue(message.contains("Faculty of Science"), message);
    }

    @Test
    void parentGroupHidesTheEnrollmentFormButItsChildKeepsIt() throws Exception
    {
        StudentGroup a = groupRepository.save(new StudentGroup("A", "A", UNIT_ID, PERIOD_ID));
        StudentGroup a2 = groupRepository.save(new StudentGroup("A2", "A2", UNIT_ID, PERIOD_ID, a.id()));
        Map<String, Object> parentPage = new HashMap<>();
        Map<String, Object> childPage = new HashMap<>();

        servlet.doGet(request(admin(), Map.of("action", "members", "groupId", a.id().toString(),
                "periodId", String.valueOf(PERIOD_ID)), parentPage, new HashMap<>(),
                new AtomicReference<>()), new FakeResponse().proxy());
        servlet.doGet(request(admin(), Map.of("action", "members", "groupId", a2.id().toString(),
                "periodId", String.valueOf(PERIOD_ID)), childPage, new HashMap<>(),
                new AtomicReference<>()), new FakeResponse().proxy());

        assertFalse(((GroupMembersView) parentPage.get("page")).getEnrollmentBlockedNote().isEmpty());
        assertTrue(((GroupMembersView) childPage.get("page")).getEnrollmentBlockedNote().isEmpty());
    }

    @Test
    void createGroupGeneratesCodeWithoutManualCodeInput() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        Map<String, Object> session = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "createGroup",
                "name", "Licence 3 Info",
                "owningUnitId", UNIT_ID,
                "periodId", String.valueOf(PERIOD_ID)),
                attributes, session, new AtomicReference<>()), response.proxy());

        assertEquals(302, response.status);
        List<StudentGroup> saved = groupRepository.findByPeriod(PERIOD_ID);
        assertEquals(1, saved.size());
        assertEquals("LICENCE-3-INFO", saved.get(0).code());
        assertEquals("Licence 3 Info", saved.get(0).name());
        assertEquals(UNIT_ID, saved.get(0).owningUnitId());
    }

    @Test
    void createGroupWithMissingPeriodReturns400AndKeepsSelectOptions() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "createGroup",
                "name", "Licence 3 Info",
                "owningUnitId", UNIT_ID,
                "periodId", ""),
                attributes, new HashMap<>(), forward), response.proxy());

        assertEquals(400, response.status);
        assertEquals("/WEB-INF/views/academic/groups/index.jsp", forward.get());
        GroupsView view = (GroupsView) attributes.get("page");
        assertFalse(view.getGroupErrors().isEmpty());
        assertTrue(view.getGroupErrors().containsKey("periodId"));
        assertEquals(2, view.getOwningUnits().size());
        assertEquals(2, view.getPeriods().size());
        assertTrue(groupRepository.findByPeriod(PERIOD_ID).isEmpty());
    }

    /**
     * GRP-1: a name longer than the column used to reach PostgreSQL and end in an HTTP 500.
     */
    @Test
    void createGroupWithTooLongNameReturns400WithAClearFieldError() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();
        String name = "G".repeat(201);

        servlet.doPost(request(admin(), Map.of(
                "action", "createGroup",
                "name", name,
                "owningUnitId", UNIT_ID,
                "periodId", String.valueOf(PERIOD_ID)),
                attributes, new HashMap<>(), forward), response.proxy());

        assertEquals(400, response.status);
        GroupsView view = (GroupsView) attributes.get("page");
        assertEquals("The group name can have at most 200 characters.", view.getGroupErrors().get("groupName"));
        assertEquals(name, view.getGroupForm().get("name"), "the typed name is kept");
        assertTrue(groupRepository.findByPeriod(PERIOD_ID).isEmpty());
    }

    @Test
    void createGroupWithDuplicateNameReturns400AndKeepsTheTypedName() throws Exception
    {
        groupRepository.save(new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "createGroup",
                "name", "  licence 3 info ",
                "owningUnitId", UNIT_ID,
                "periodId", String.valueOf(PERIOD_ID)),
                attributes, new HashMap<>(), forward), response.proxy());

        assertEquals(400, response.status);
        assertEquals("/WEB-INF/views/academic/groups/index.jsp", forward.get());
        GroupsView view = (GroupsView) attributes.get("page");
        assertEquals("A group with this name already exists for this period.",
                view.getGroupErrors().get("groupName"));
        assertEquals("licence 3 info", view.getGroupForm().get("name"), "the typed name is kept");
        assertEquals(1, groupRepository.findByPeriod(PERIOD_ID).size());
    }

    @Test
    void duplicateGroupNameMessageIsFrenchWhenTheInterfaceIsFrench() throws Exception
    {
        groupRepository.save(new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();
        Messages.use(Locale.FRENCH);
        try
        {
            servlet.doPost(request(admin(), Map.of(
                    "action", "createGroup",
                    "name", "Licence 3 Info",
                    "owningUnitId", UNIT_ID,
                    "periodId", String.valueOf(PERIOD_ID)),
                    attributes, new HashMap<>(), new AtomicReference<>()), new FakeResponse().proxy());
        }
        finally
        {
            Messages.clear();
        }

        assertEquals("Un groupe portant ce nom existe déjà pour cette période.",
                ((GroupsView) attributes.get("page")).getGroupErrors().get("groupName"));
    }

    @Test
    void createGroupWithAName200CharactersLongIsSaved() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "createGroup",
                "name", "G".repeat(200),
                "owningUnitId", UNIT_ID,
                "periodId", String.valueOf(PERIOD_ID)),
                new HashMap<>(), new HashMap<>(), new AtomicReference<>()), response.proxy());

        assertEquals(1, groupRepository.findByPeriod(PERIOD_ID).size());
    }

    @Test
    void membersPageDoesNotPreloadTheStudentList() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(admin(), Map.of(
                "action", "members",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID)),
                attributes, new HashMap<>(), forward), response.proxy());

        assertEquals(200, response.status);
        assertEquals("/WEB-INF/views/academic/groups/members.jsp", forward.get());
        GroupMembersView view = (GroupMembersView) attributes.get("page");
        assertNotNull(view);
        assertEquals("", view.getSelectedStudentLabel());
        assertNull(attributes.get("students"));
    }

    @Test
    void enrollWithoutStudentReturns400WithStudentIdError() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();
        AtomicReference<String> forward = new AtomicReference<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "enroll",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID),
                "studentId", ""),
                attributes, new HashMap<>(), forward), response.proxy());

        assertEquals(400, response.status);
        assertEquals("/WEB-INF/views/academic/groups/members.jsp", forward.get());
        GroupMembersView view = (GroupMembersView) attributes.get("page");
        assertTrue(view.getEnrollErrors().containsKey("studentId-input"));
        assertTrue(enrollments.isEmpty());
    }

    @Test
    void refusedEnrollmentShowsTheChosenStudentAgain() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        enrollments.add(new GroupEnrollment(UUID.randomUUID(), 101L, group.id(), PERIOD_ID,
                Instant.now(), null));
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "enroll",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID),
                "studentId", "101"),
                attributes, new HashMap<>(), new AtomicReference<>()), response.proxy());

        assertEquals(400, response.status);
        GroupMembersView view = (GroupMembersView) attributes.get("page");
        assertTrue(view.getEnrollErrors().containsKey("form"));
        assertEquals("101", view.getEnrollForm().get("studentId"));
        assertEquals("Lovelace Ada — REG-101", view.getSelectedStudentLabel());
        assertEquals(1, enrollments.size());
    }

    @Test
    void enrollWithSelectedStudentSavesEnrollmentAndRedirects() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(admin(), Map.of(
                "action", "enroll",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID),
                "studentId", "101"),
                new HashMap<>(), new HashMap<>(), new AtomicReference<>()),
                response.proxy());

        assertEquals(302, response.status);
        assertEquals(1, enrollments.size());
        assertEquals(101L, enrollments.get(0).studentId());
    }

    @Test
    void groupsListNamesTheOwningUnitInsteadOfItsIdentifier() throws Exception
    {
        groupRepository.save(new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> attributes = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doGet(request(admin(), Map.of(), attributes, new HashMap<>(),
                new AtomicReference<>()), response.proxy());

        GroupsView view = (GroupsView) attributes.get("page");
        assertEquals(1, view.getGroups().size());
        assertEquals("Faculty of Science / Computer Science",
                view.getGroups().get(0).getOwningUnitLabel());
    }

    @Test
    void groupsListFallsBackToTheIdentifierWhenTheUnitIsUnknown()
    {
        GroupRow row = new GroupRow(UUID.randomUUID(), "L3", "Licence 3", "gone-unit", null,
                PERIOD_ID, "2026-2027 S1", true);

        assertEquals("gone-unit", row.getOwningUnitLabel());
    }

    @Test
    void membersAreNamedInsteadOfShownByIdentifier() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        enrollments.add(new GroupEnrollment(UUID.randomUUID(), 101L, group.id(), PERIOD_ID,
                Instant.now(), null));
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of(
                "action", "members",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID)),
                attributes, new HashMap<>(), new AtomicReference<>()),
                new FakeResponse().proxy());

        GroupMembersView view = (GroupMembersView) attributes.get("page");
        assertEquals(1, view.getMembers().size());
        assertEquals("Lovelace Ada — REG-101", view.getMembers().get(0).getStudentLabel());
    }

    @Test
    void memberWithoutAStudentProfileKeepsAReadableFallback()
    {
        GroupMemberRow row = new GroupMemberRow(UUID.randomUUID(), 404L, null,
                Instant.now(), null, true);

        assertEquals("#404", row.getStudentLabel());
    }

    @Test
    void memberDatesReadToTheMinuteInLocalTime()
    {
        GroupMemberRow row = new GroupMemberRow(UUID.randomUUID(), 101L, "Ada",
                Instant.parse("2026-09-01T08:30:12.345678Z"),
                Instant.parse("2027-01-31T17:05:59Z"), false);

        assertEquals("2026-09-01 11:30", row.getEnrolledAtLabel());
        assertEquals("2027-01-31 20:05", row.getLeftAtLabel());
    }

    @Test
    void currentMemberHasNoExitDate()
    {
        GroupMemberRow row = new GroupMemberRow(UUID.randomUUID(), 101L, "Ada",
                Instant.parse("2026-09-01T08:30:00Z"), null, true);

        assertEquals("—", row.getLeftAtLabel());
    }

    @Test
    void readOnlyUserSeesNoWriteActionsOnGroupPages() throws Exception
    {
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Map<String, Object> listAttributes = new HashMap<>();
        Map<String, Object> memberAttributes = new HashMap<>();

        servlet.doGet(request(professor(), Map.of(), listAttributes, new HashMap<>(),
                new AtomicReference<>()), new FakeResponse().proxy());
        servlet.doGet(request(professor(), Map.of(
                "action", "members",
                "groupId", group.id().toString(),
                "periodId", String.valueOf(PERIOD_ID)),
                memberAttributes, new HashMap<>(), new AtomicReference<>()),
                new FakeResponse().proxy());

        assertFalse(((GroupsView) listAttributes.get("page")).isCanWrite());
        assertFalse(((GroupMembersView) memberAttributes.get("page")).isCanWrite());
    }

    @Test
    void readOnlyUserCannotCreateAGroup() throws Exception
    {
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(professor(), Map.of(
                "action", "createGroup",
                "name", "Licence 3 Info",
                "owningUnitId", UNIT_ID,
                "periodId", String.valueOf(PERIOD_ID)),
                new HashMap<>(), new HashMap<>(), new AtomicReference<>()), response.proxy());

        assertEquals(403, response.status);
        assertTrue(groupRepository.findByPeriod(PERIOD_ID).isEmpty());
    }

    @Test
    void emptyGroupPagesSpeakTheChosenLanguage() throws Exception
    {
        Map<String, Object> listAttributes = new HashMap<>();
        Map<String, Object> memberAttributes = new HashMap<>();
        StudentGroup group = groupRepository.save(
                new StudentGroup("L3-INFO", "Licence 3 Info", UNIT_ID, PERIOD_ID));
        Messages.use(Locale.FRENCH);
        try
        {
            servlet.doGet(request(admin(), Map.of(), listAttributes, new HashMap<>(),
                    new AtomicReference<>()), new FakeResponse().proxy());
            servlet.doGet(request(admin(), Map.of(
                    "action", "members",
                    "groupId", group.id().toString(),
                    "periodId", String.valueOf(PERIOD_ID)),
                    memberAttributes, new HashMap<>(), new AtomicReference<>()),
                    new FakeResponse().proxy());
        }
        finally
        {
            Messages.clear();
        }

        assertEquals("Aucun membre pour le moment.",
                ((GroupMembersView) memberAttributes.get("page")).getMembersEmpty().getTitle());
        assertEquals("Aucun groupe pour le moment.",
                ((GroupsView) listAttributes.get("page")).getGroupsEmpty().getTitle());
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-prof", "prof", "Professor",
                "hash", true, Set.of(RoleCatalog.professor())));
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator",
                "hash", true, Set.of(RoleCatalog.admin())));
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private PeriodService periodServiceProxy()
    {
        List<AcademicPeriod> periods = List.of(
                new AcademicPeriod(PERIOD_ID, "2026-2027", 1, PeriodType.SEMESTER, 2, "S1"));
        return (PeriodService) Proxy.newProxyInstance(
                PeriodService.class.getClassLoader(),
                new Class<?>[]{PeriodService.class},
                (proxy, method, args) -> "listAll".equals(method.getName()) ? periods : null);
    }

    private GroupEnrollmentService enrollmentServiceProxy()
    {
        return (GroupEnrollmentService) Proxy.newProxyInstance(
                GroupEnrollmentService.class.getClassLoader(),
                new Class<?>[]{GroupEnrollmentService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "enroll" -> {
                        if (enrollments.stream().anyMatch(item ->
                                item.studentId() == (Long) args[0]
                                        && item.groupId().equals(args[1])
                                        && item.academicPeriodId() == (Long) args[2]))
                        {
                            throw new DuplicateEnrollmentException(
                                    (Long) args[0], (UUID) args[1], (Long) args[2]);
                        }
                        GroupEnrollment enrollment = new GroupEnrollment(
                                UUID.randomUUID(), (Long) args[0], (UUID) args[1],
                                (Long) args[2], Instant.now(), null);
                        enrollments.add(enrollment);
                        yield enrollment;
                    }
                    case "listByGroupAndPeriod", "listAllByGroupAndPeriod" ->
                            enrollments.stream()
                                    .filter(item -> item.groupId().equals(args[0])
                                            && item.academicPeriodId() == (Long) args[1])
                                    .toList();
                    default -> List.of();
                });
    }

    private PeopleService peopleServiceProxy()
    {
        return (PeopleService) Proxy.newProxyInstance(
                PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listStudents", "listStudentsIncludingInactive" -> students;
                    case "findById" -> Optional.ofNullable(people.get(args[0]));
                    default -> List.of();
                });
    }

    private InstitutionService institutionServiceProxy()
    {
        InstitutionConfig config = new InstitutionConfig(
                "inst-1", "DESS", "DESS University", "",
                List.of(new UnitTypeDefinition("fac", "Faculty", "", List.of()),
                        new UnitTypeDefinition("dept", "Department", "", List.of())),
                List.of(),
                List.of(new OrganizationalUnit(PARENT_UNIT_ID, "SCI", "Faculty of Science",
                                "", "fac", null, Map.of()),
                        new OrganizationalUnit(UNIT_ID, "INFO", "Computer Science",
                                "", "dept", PARENT_UNIT_ID, Map.of())));
        return (InstitutionService) Proxy.newProxyInstance(
                InstitutionService.class.getClassLoader(),
                new Class<?>[]{InstitutionService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getStatus" -> ConfigurationStatus.READY;
                    case "getConfig" -> config;
                    default -> null;
                });
    }

    private HttpServletRequest request(SessionUser user, Map<String, String> params,
                                       Map<String, Object> attributes,
                                       Map<String, Object> sessionData,
                                       AtomicReference<String> forward)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> sessionData.get(args[0]);
                    case "setAttribute" -> {
                        sessionData.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "removeAttribute" -> sessionData.remove(args[0]);
                    default -> null;
                });

        sessionData.put(SessionUser.SESSION_ATTRIBUTE, user);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getSession" -> session;
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    case "getContextPath" -> "";
                    case "getRequestDispatcher" -> (RequestDispatcher) Proxy.newProxyInstance(
                            RequestDispatcher.class.getClassLoader(),
                            new Class<?>[]{RequestDispatcher.class},
                            (dProxy, dMethod, dArgs) -> {
                                if ("forward".equals(dMethod.getName()))
                                {
                                    forward.set((String) args[0]);
                                }
                                return null;
                            });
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
                        case "setStatus" -> {
                            status = (Integer) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            status = 302;
                            redirect = (String) args[0];
                            yield null;
                        }
                        case "sendError" -> {
                            status = (Integer) args[0];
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
        public boolean existsByCodeAndPeriod(String code, long periodId)
        {
            return values.values().stream()
                    .anyMatch(group -> group.code().equals(code)
                            && group.academicPeriodId() == periodId);
        }

        @Override
        public boolean existsByNameAndPeriod(String name, long periodId)
        {
            return values.values().stream()
                    .anyMatch(group -> group.name().trim().equalsIgnoreCase(name.trim())
                            && group.academicPeriodId() == periodId);
        }

        @Override
        public boolean hasChildren(UUID id)
        {
            return values.values().stream().anyMatch(group -> id.equals(group.parentId()));
        }

        @Override
        public List<StudentGroup> findByPeriod(long periodId)
        {
            return values.values().stream()
                    .filter(group -> group.academicPeriodId() == periodId)
                    .toList();
        }

        @Override
        public List<StudentGroup> findAll()
        {
            return List.copyOf(values.values());
        }
    }
}
