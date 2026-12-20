package com.dess.platform.web;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.security.application.InvitationService;
import com.dess.security.application.SendMailService;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Checks that group invitations carry the role chosen in the form
 *        (issue #313), default to STUDENT, and refuse an invalid role
 *        before any invitation or mail is sent.
 */
class SecurityGroupInviteTest
{
    private static final UUID GROUP_ID = UUID.randomUUID();

    private SecurityServlet servlet;
    private final List<String> invitedRoles = new ArrayList<>();
    private final List<String> invitedEmails = new ArrayList<>();
    private final List<String> invitedScopes = new ArrayList<>();
    private int mailCount;
    private String[] permissionValues;

    @BeforeEach
    void setUp() throws Exception
    {
        servlet = new SecurityServlet();
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "studentGroupService", groupService());
        setField(servlet, "groupEnrollmentService", enrollmentService());
        setField(servlet, "peopleService", peopleService());
        setField(servlet, "invitationService", invitationService());
        setField(servlet, "hierarchyService", hierarchyService());
        setField(servlet, "sendMailService",
                (SendMailService) message -> {
                    mailCount++;
                    return true;
                });
    }

    @Test
    void chosenRoleAppliesToTheWholeBatch() throws Exception
    {
        FakeResponse response = post("PROFESSOR");

        assertEquals("/dess/app/security", response.redirect);
        assertEquals(List.of("PROFESSOR", "PROFESSOR"), invitedRoles);
        assertEquals(2, mailCount);
    }

    @Test
    void missingRoleDefaultsToStudent() throws Exception
    {
        FakeResponse response = post(null);

        assertEquals("/dess/app/security", response.redirect);
        assertEquals(List.of("STUDENT", "STUDENT"), invitedRoles);
        assertEquals(2, mailCount);
    }

    @Test
    void customPermissionsApplyToTheWholeBatch() throws Exception
    {
        permissionValues = new String[]{"ACADEMIC_EDITOR", "PEOPLE_READER"};
        Map<String, String> params = new HashMap<>();
        params.put("action", "propagande");
        params.put("groupId", GROUP_ID.toString());
        params.put("role", "STUDENT");
        params.put("permissionMode", "custom");
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(params), response.proxy());

        assertEquals("/dess/app/security", response.redirect);
        assertEquals(List.of("STUDENT,ACADEMIC_EDITOR,PEOPLE_READER",
                "STUDENT,ACADEMIC_EDITOR,PEOPLE_READER"), invitedRoles);
        assertEquals(2, mailCount);
    }

    @Test
    void invalidRoleIsRefusedBeforeAnyInvite() throws Exception
    {
        FakeResponse response = post("SUPERUSER");

        assertEquals(400, response.status);
        assertTrue(invitedEmails.isEmpty());
        assertEquals(0, mailCount);
    }

    @Test
    void scopeUnitAndCustomPermissionsApplyTogetherToTheWholeBatch() throws Exception
    {
        permissionValues = new String[]{"ACADEMIC_EDITOR"};
        Map<String, String> params = new HashMap<>();
        params.put("action", "propagande");
        params.put("groupId", GROUP_ID.toString());
        params.put("role", "STUDENT");
        params.put("scopeUnitId", "fac-sci");
        params.put("permissionMode", "custom");
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(params), response.proxy());

        assertEquals("/dess/app/security", response.redirect);
        assertEquals(List.of("STUDENT,ACADEMIC_EDITOR", "STUDENT,ACADEMIC_EDITOR"), invitedRoles);
        assertEquals(List.of("fac-sci", "fac-sci"), invitedScopes);
        assertEquals(2, mailCount);
    }

    @Test
    void unknownScopeUnitIsRefusedBeforeAnyInvite() throws Exception
    {
        Map<String, String> params = new HashMap<>();
        params.put("action", "propagande");
        params.put("groupId", GROUP_ID.toString());
        params.put("role", "STUDENT");
        params.put("scopeUnitId", "missing-unit");
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(params), response.proxy());

        assertEquals(400, response.status);
        assertTrue(invitedEmails.isEmpty());
        assertEquals(0, mailCount);
    }

    @Test
    void scopedGroupInviteWithSecurityManagerPermissionIsRefused() throws Exception
    {
        permissionValues = new String[]{"SECURITY_MANAGER"};
        Map<String, String> params = new HashMap<>();
        params.put("action", "propagande");
        params.put("groupId", GROUP_ID.toString());
        params.put("role", "STUDENT");
        params.put("scopeUnitId", "fac-sci");
        params.put("permissionMode", "custom");
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(params), response.proxy());

        assertEquals(400, response.status);
        assertTrue(invitedEmails.isEmpty());
        assertEquals(0, mailCount);
    }

    private FakeResponse post(String role) throws Exception
    {
        Map<String, String> params = new HashMap<>();
        params.put("action", "propagande");
        params.put("groupId", GROUP_ID.toString());
        if (role != null)
        {
            params.put("role", role);
        }
        FakeResponse response = new FakeResponse();
        servlet.doPost(request(params), response.proxy());
        return response;
    }

    private static StudentGroupService groupService()
    {
        StudentGroup group = new StudentGroup(GROUP_ID, "GL-L1-G1", "Group 1",
                "ua-sciences-info-gl-l1", 1L, true, Instant.now(), null);
        return new StudentGroupService(null, null, null, unitId -> true)
        {
            @Override
            public Optional<StudentGroup> findById(UUID id)
            {
                return GROUP_ID.equals(id) ? Optional.of(group) : Optional.empty();
            }
        };
    }

    private static GroupEnrollmentService enrollmentService()
    {
        List<GroupEnrollment> enrollments = List.of(
                new GroupEnrollment(UUID.randomUUID(), 1L, GROUP_ID, 1L, Instant.now(), null),
                new GroupEnrollment(UUID.randomUUID(), 2L, GROUP_ID, 1L, Instant.now(), null));
        return (GroupEnrollmentService) Proxy.newProxyInstance(
                GroupEnrollmentService.class.getClassLoader(),
                new Class<?>[]{GroupEnrollmentService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "listByGroupAndPeriod" -> enrollments;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static PeopleService peopleService()
    {
        Map<Long, Person> people = Map.of(
                1L, new Person(1L, "one@example.com", "One", "First", true),
                2L, new Person(2L, "two@example.com", "Two", "Second", true));
        return (PeopleService) Proxy.newProxyInstance(
                PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findById" -> Optional.ofNullable(people.get(args[0]));
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private InvitationService invitationService()
    {
        return (InvitationService) Proxy.newProxyInstance(
                InvitationService.class.getClassLoader(),
                new Class<?>[]{InvitationService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "invite" -> {
                        invitedEmails.add((String) args[0]);
                        invitedRoles.add((String) args[1]);
                        invitedScopes.add(args.length > 3 ? (String) args[3] : "");
                        yield new AccountInvitation(UUID.randomUUID().toString(),
                                (String) args[0], (String) args[1], (String) args[2],
                                "token", OffsetDateTime.now(),
                                OffsetDateTime.now().plusDays(7), null, null,
                                args.length > 3 ? (String) args[3] : null);
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static HierarchyService hierarchyService()
    {
        OrganizationalUnit faculty = new OrganizationalUnit("fac-sci", "SCI",
                "Faculty of Sciences", null, "faculty", null, Map.of());
        return (HierarchyService) Proxy.newProxyInstance(
                HierarchyService.class.getClassLoader(),
                new Class<?>[]{HierarchyService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getById" -> "fac-sci".equals(args[0])
                            ? Optional.of(faculty) : Optional.empty();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private HttpServletRequest request(Map<String, String> params)
    {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(SessionUser.SESSION_ATTRIBUTE, SessionUser.from(
                new UserAccount("a-1", "admin", "admin", "hash", true,
                        Set.of(RoleCatalog.admin()))));
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> attributes.get(args[0]);
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    default -> null;
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getParameterValues" -> "permission".equals(args[0]) ? permissionValues : null;
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
                    case "getScheme" -> "http";
                    case "getServerName" -> "localhost";
                    case "getServerPort" -> 8080;
                    default -> null;
                });
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class FakeResponse
    {
        private int status = 200;
        private String redirect;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName())
                    {
                        case "setStatus", "sendError" -> {
                            status = (int) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            redirect = (String) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }
    }
}
