package com.dess.platform.web;

import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.security.application.LastAdministratorException;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.application.impl.UserManagementServiceImpl;
import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Checks that an administrator can change roles and activation from the security page,
 *        and that the page and the service keep at least one active administrator.
 */
class SecurityAccountActionsTest
{
    private SecurityServlet servlet;
    private MemoryAccounts accounts;
    private UserManagementServiceImpl service;
    private final Map<String, String> extraParams = new HashMap<>();
    private String[] permissionValues;

    @BeforeEach
    void setUp() throws Exception
    {
        accounts = new MemoryAccounts();
        accounts.save(account("a-1", "admin", true, RoleCatalog.admin()));
        accounts.save(account("p-1", "prof", true, RoleCatalog.professor()));
        service = new UserManagementServiceImpl(accounts, new PlainEncoder());
        servlet = new SecurityServlet();
        setField(servlet, "userManagementService", service);
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        setField(servlet, "hierarchyService", hierarchy());
    }

    @Test
    void administratorGivesAModuleRole() throws Exception
    {
        permissionValues = new String[]{"ACADEMIC_EDITOR"};
        extraParams.put("permissionMode", "custom");
        Map<String, Object> session = post(admin(), "assignRoles", "p-1", "PROFESSOR");

        assertEquals(Set.of("PROFESSOR", "ACADEMIC_EDITOR"), codes("p-1"));
        assertEquals("success", session.get("flashKind"));
        assertEquals(Messages.get("security.rolesChanged", "prof"), session.get("flashMessage"));
    }

    @Test
    void emptyRoleListIsRefused() throws Exception
    {
        Map<String, Object> session = post(admin(), "assignRoles", "p-1");

        assertEquals(Set.of("PROFESSOR"), codes("p-1"));
        assertEquals(Messages.get("security.chooseOneRole"), session.get("flashMessage"));
    }

    @Test
    void administratorCannotDropTheirOwnAdminRole() throws Exception
    {
        accounts.save(account("a-2", "second", true, RoleCatalog.admin()));

        Map<String, Object> session = post(admin(), "assignRoles", "a-1", "PROFESSOR");

        assertEquals(Set.of("ADMIN"), codes("a-1"));
        assertEquals("error", session.get("flashKind"));
        assertEquals(Messages.get("security.cannotDropOwnAdmin"), session.get("flashMessage"));
    }

    @Test
    void lastActiveAdministratorKeepsTheRole() throws Exception
    {
        // The second administrator is inactive, so it does not count.
        accounts.save(account("a-2", "second", false, RoleCatalog.admin()));
        SessionUser manager = SessionUser.from(account("m-1", "manager", true,
                RoleCatalog.forModule("security", true)));

        Map<String, Object> session = post(manager, "assignRoles", "a-1", "PROFESSOR");

        assertEquals(Set.of("ADMIN"), codes("a-1"));
        assertEquals(Messages.get("security.lastAdministrator"), session.get("flashMessage"));
    }

    @Test
    void administratorDeactivatesAndReactivatesAnAccount() throws Exception
    {
        Map<String, Object> session = post(admin(), "deactivate", "p-1");
        assertFalse(service.findById("p-1").orElseThrow().active());
        assertEquals(Messages.get("security.accountDeactivated", "prof"),
                session.get("flashMessage"));

        session = post(admin(), "reactivate", "p-1");
        assertTrue(service.findById("p-1").orElseThrow().active());
        assertEquals(Messages.get("security.accountReactivated", "prof"),
                session.get("flashMessage"));
    }

    @Test
    void administratorCannotDeactivateTheirOwnAccount() throws Exception
    {
        accounts.save(account("a-2", "second", true, RoleCatalog.admin()));

        Map<String, Object> session = post(admin(), "deactivate", "a-1");

        assertTrue(service.findById("a-1").orElseThrow().active());
        assertEquals(Messages.get("security.cannotDeactivateSelf"), session.get("flashMessage"));
    }

    @Test
    void unknownAccountIsReported() throws Exception
    {
        Map<String, Object> session = post(admin(), "deactivate", "missing");

        assertEquals(Messages.get("security.accountNotFound"), session.get("flashMessage"));
    }

    @Test
    void professorCannotChangeRoles() throws Exception
    {
        SessionUser professor = SessionUser.from(accounts.findAll().get(1));
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(professor, "assignRoles", "p-1", new String[]{"ADMIN"},
                new HashMap<>(), Map.of()), response.proxy());

        assertEquals(403, response.status);
        assertEquals(Set.of("PROFESSOR"), codes("p-1"));
    }

    @Test
    void serviceRefusesToDeactivateTheLastAdministrator()
    {
        assertThrows(LastAdministratorException.class, () -> service.setActive("a-1", false));
        assertThrows(LastAdministratorException.class,
                () -> service.assignRoles("a-1", Set.of("PROFESSOR")));
        assertTrue(service.findById("a-1").orElseThrow().active());
    }

    @Test
    void serviceAllowsTheChangeWhenAnotherAdministratorIsActive()
    {
        accounts.save(account("a-2", "second", true, RoleCatalog.admin()));

        service.setActive("a-1", false);

        assertFalse(service.findById("a-1").orElseThrow().active());
        // An inactive administrator may lose the role: it guards nothing.
        service.assignRoles("a-1", Set.of("PROFESSOR"));
        assertEquals(Set.of("PROFESSOR"), codes("a-1"));
    }

    @Test
    void administratorLimitsAnEditorToAUnitAndLiftsTheLimit() throws Exception
    {
        accounts.save(account("e-1", "editor", true, RoleCatalog.forModule("people", true)));

        extraParams.put("scopeUnitId", "fac-sci");
        Map<String, Object> limited = post(admin(), "assignScope", "e-1");
        String scope = service.findById("e-1").orElseThrow().scopeUnitId();
        extraParams.put("scopeUnitId", "");
        Map<String, Object> lifted = post(admin(), "assignScope", "e-1");

        assertEquals("fac-sci", scope);
        assertEquals(Messages.get("security.scopeChanged", "editor", "Faculty of Sciences"),
                limited.get("flashMessage"));
        assertNull(service.findById("e-1").orElseThrow().scopeUnitId());
        assertEquals(Messages.get("security.scopeCleared", "editor"), lifted.get("flashMessage"));
    }

    @Test
    void unknownUnitsAndAdministratorsAreNeverLimited() throws Exception
    {
        accounts.save(account("e-1", "editor", true, RoleCatalog.forModule("people", true)));
        accounts.save(account("a-2", "second", true, RoleCatalog.admin()));

        extraParams.put("scopeUnitId", "no-such-unit");
        Map<String, Object> unknown = post(admin(), "assignScope", "e-1");
        extraParams.put("scopeUnitId", "fac-sci");
        Map<String, Object> admin = post(admin(), "assignScope", "a-2");

        assertNull(service.findById("e-1").orElseThrow().scopeUnitId());
        assertEquals(Messages.get("security.scopeUnknown"), unknown.get("flashMessage"));
        assertNull(service.findById("a-2").orElseThrow().scopeUnitId());
        assertEquals("error", admin.get("flashKind"));
        assertEquals(Messages.get("security.scopeNotForManagers"), admin.get("flashMessage"));
    }

    /** One known unit: the faculty of sciences, under the university. */
    private static HierarchyService hierarchy()
    {
        OrganizationalUnit university = new OrganizationalUnit("univ", "U", "University", null,
                "university", null, Map.of());
        OrganizationalUnit faculty = new OrganizationalUnit("fac-sci", "SCI", "Faculty of Sciences",
                null, "faculty", "univ", Map.of());
        return (HierarchyService) Proxy.newProxyInstance(HierarchyService.class.getClassLoader(),
                new Class<?>[]{HierarchyService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getById" -> "fac-sci".equals(args[0]) ? Optional.of(faculty)
                            : "univ".equals(args[0]) ? Optional.of(university) : Optional.empty();
                    case "getPath" -> List.of(faculty);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private Map<String, Object> post(SessionUser user, String action, String accountId,
                                     String... roles) throws Exception
    {
        Map<String, Object> session = new HashMap<>();
        FakeResponse response = new FakeResponse();

        servlet.doPost(request(user, action, accountId, roles.length == 0 ? null : roles,
                session, extraParams), response.proxy());

        assertEquals("/dess/app/security", response.redirect);
        return session;
    }

    private Set<String> codes(String id)
    {
        return service.findById(id).orElseThrow().roles().stream()
                .map(Role::code)
                .collect(java.util.stream.Collectors.toSet());
    }

    private SessionUser admin()
    {
        return SessionUser.from(service.findById("a-1").orElseThrow());
    }

    private static UserAccount account(String id, String username, boolean active, Role role)
    {
        return new UserAccount(id, username, username, "hash", active, Set.of(role));
    }

    private HttpServletRequest request(SessionUser user, String action, String accountId,
                                              String[] roles, Map<String, Object> attributes,
                                              Map<String, String> extra)
    {
        attributes.put(SessionUser.SESSION_ATTRIBUTE, user);
        Map<String, String> params = new HashMap<>(extra);
        params.put("action", action);
        params.put("accountId", accountId);
        if (roles != null && roles.length > 0)
        {
            params.put("role", roles[0]);
        }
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
                    case "getParameterValues" -> "permission".equals(args[0])
                            ? permissionValues
                            : "role".equals(args[0]) ? roles : null;
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess";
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

    private static final class MemoryAccounts implements UserAccountRepository
    {
        private final Map<String, UserAccount> byId = new LinkedHashMap<>();

        @Override
        public Optional<UserAccount> findByUsername(String username)
        {
            return byId.values().stream()
                    .filter(account -> account.username().equals(username))
                    .findFirst();
        }

        @Override
        public List<UserAccount> findAll()
        {
            return List.copyOf(byId.values());
        }

        @Override
        public void save(UserAccount account)
        {
            byId.put(account.id(), account);
        }

        @Override
        public void delete(String id)
        {
            byId.remove(id);
        }
    }

    private static final class PlainEncoder implements PasswordEncoder
    {
        @Override
        public String encode(String rawPassword)
        {
            return "x" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String encodedPassword)
        {
            return encodedPassword.equals("x" + rawPassword);
        }
    }
}
