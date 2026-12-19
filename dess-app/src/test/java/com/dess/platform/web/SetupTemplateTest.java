package com.dess.platform.web;

import com.dess.institution.InstitutionModule;
import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SetupView;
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
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief INST-1: an institution that is not a university can be created from the setup pages.
 *
 * <p>The template list used to jump back to "University" after another template was
 * applied, and an unknown template was ignored without a message.</p>
 */
class SetupTemplateTest
{
    @TempDir
    Path tmp;

    private InstitutionModule module;
    private SetupServlet servlet;
    private final Map<String, Object> session = new HashMap<>();

    @BeforeEach
    void setUp() throws Exception
    {
        module = InstitutionModule.open(tmp.resolve("institution.xml"));
        servlet = new SetupServlet();
        setField(servlet, "institutionService", module.institutionService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
        session.put(SessionUser.SESSION_ATTRIBUTE, SessionUser.from(new UserAccount("u-admin", "admin",
                "Administrator", "hash", true, Set.of(RoleCatalog.admin()))));
    }

    @Test
    void theChosenTemplateStaysSelectedOnTheStructureStep() throws Exception
    {
        servlet.doPost(request(Map.of("action", "useTemplate", "template", "high-school"), new HashMap<>()),
                response());

        Map<String, Object> attributes = new HashMap<>();
        servlet.doGet(request(Map.of("step", "2"), attributes), response());

        SetupView view = (SetupView) attributes.get("page");
        Option selected = view.getTemplates().stream().filter(Option::isSelected).findFirst().orElseThrow();
        assertEquals("high-school", selected.getValue());
        assertTrue(view.getTemplates().stream().filter(Option::isSelected).count() == 1);
    }

    @Test
    void aHighSchoolIsCreatedWithItsOwnRootType() throws Exception
    {
        servlet.doPost(request(Map.of("action", "saveInfo", "name", "Lycée Test"), new HashMap<>()), response());
        servlet.doPost(request(Map.of("action", "useTemplate", "template", "high-school"), new HashMap<>()),
                response());
        servlet.doPost(request(Map.of("action", "save"), new HashMap<>()), response());

        assertEquals(ConfigurationStatus.READY, module.institutionService().getStatus());
        InstitutionConfig config = module.institutionService().getConfig();
        assertEquals("Lycée Test", config.name());
        assertTrue(config.unitTypes().stream().noneMatch(type -> type.code().equals("UNIVERSITE")),
                "the high school must not keep the university types");
    }

    @Test
    void anUnknownTemplateIsRefusedWithAClearMessage() throws Exception
    {
        servlet.doPost(request(Map.of("action", "useTemplate", "template", "castle"), new HashMap<>()),
                response());

        assertEquals("error", session.get("flashKind"));
        assertEquals("This template does not exist. Choose one from the list.", session.get("flashMessage"));
        SetupDraft draft = (SetupDraft) session.values().stream()
                .filter(SetupDraft.class::isInstance).findFirst().orElseThrow();
        assertNull(draft.getTemplate());
        assertTrue(draft.getTypes().isEmpty());
    }

    @Test
    void clearingTheStructureForgetsTheTemplate() throws Exception
    {
        servlet.doPost(request(Map.of("action", "useTemplate", "template", "high-school"), new HashMap<>()),
                response());
        servlet.doPost(request(Map.of("action", "clearStructure"), new HashMap<>()), response());

        SetupDraft draft = (SetupDraft) session.values().stream()
                .filter(SetupDraft.class::isInstance).findFirst().orElseThrow();
        assertNull(draft.getTemplate());
        assertFalse(draft.getTypes().iterator().hasNext());
    }

    private HttpServletRequest request(Map<String, String> params, Map<String, Object> attributes)
    {
        HttpSession httpSession = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> session.get(args[0]);
                    case "setAttribute" -> session.put((String) args[0], args[1]);
                    case "removeAttribute" -> session.remove(args[0]);
                    default -> null;
                });
        RequestDispatcher dispatcher = (RequestDispatcher) Proxy.newProxyInstance(
                RequestDispatcher.class.getClassLoader(), new Class<?>[]{RequestDispatcher.class},
                (proxy, method, args) -> null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getParameter" -> params.get(args[0]);
                    case "getParameterNames" -> Collections.enumeration(params.keySet());
                    case "getSession" -> httpSession;
                    case "getContextPath" -> "/dess";
                    case "setAttribute" -> attributes.put((String) args[0], args[1]);
                    case "getAttribute" -> attributes.get(args[0]);
                    case "getRequestDispatcher" -> dispatcher;
                    default -> null;
                });
    }

    private static HttpServletResponse response()
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> null);
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
