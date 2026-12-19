package com.dess.platform.web;

import com.dess.institution.InstitutionModule;
import com.dess.institution.TestSupport;
import com.dess.institution.application.ConfigurationStatus;
import com.dess.platform.web.view.InstitutionView;
import com.dess.security.application.impl.AuthorizationServiceImpl;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief The institution page shows the tree, changes units and resets, with the right permissions.
 */
class InstitutionServletTest
{
    @TempDir
    Path tmp;

    private InstitutionModule module;
    private InstitutionServlet servlet;

    @BeforeEach
    void setUp() throws Exception
    {
        module = TestSupport.openUniversity(tmp);
        servlet = new InstitutionServlet();
        setField(servlet, "institutionService", module.institutionService());
        setField(servlet, "hierarchyService", module.hierarchyService());
        setField(servlet, "authorizationService", new AuthorizationServiceImpl());
    }

    @Test
    void professorSeesTheTreeReadOnly() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        Response response = new Response();

        servlet.doGet(request(professor(), Map.of("unit", "faculte-droit"), attributes), response.proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        assertTrue(view.isReady());
        assertFalse(view.isWritable());
        assertEquals(11, view.getGraph().getNodes().size());
        assertEquals("faculte-droit", view.getUnit().id());
        assertEquals("", view.getChrome().headerActionLabel());
    }

    /**
     * INST-3 and R1: a unit node shows attribute names and values, never the unit code nor
     * an attribute key.
     */
    @Test
    void unitNodesShowAttributeNamesWithoutCodesOrKeys() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        servlet.doGet(request(professor(), Map.of(), attributes), new Response().proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        var config = module.institutionService().getConfig();
        java.util.Set<String> unitCodes = new java.util.HashSet<>();
        java.util.Set<String> keys = new java.util.HashSet<>();
        java.util.Set<String> labels = new java.util.HashSet<>();
        config.units().forEach(unit -> unitCodes.add(unit.code()));
        config.unitTypes().forEach(type -> type.attributes().forEach(attribute ->
        {
            keys.add(attribute.key());
            labels.add(attribute.label());
        }));

        java.util.List<String> lines = view.getGraph().getNodes().stream()
                .flatMap(node -> node.lines().stream()).toList();
        assertFalse(lines.isEmpty(), "the example units carry attribute values");
        for (String line : lines)
        {
            assertFalse(unitCodes.contains(line), "unit code shown: " + line);
            String name = line.substring(0, line.indexOf(" : "));
            assertTrue(labels.contains(name), "not an attribute name: " + line);
            assertFalse(keys.contains(name) && !labels.contains(name), "attribute key shown: " + line);
        }
    }

    @Test
    void professorCannotResetOrChangeUnits() throws Exception
    {
        Response reset = new Response();
        Response delete = new Response();

        servlet.doPost(request(professor(), Map.of("action", "reset"), new HashMap<>()), reset.proxy());
        servlet.doPost(request(professor(), Map.of("action", "deleteUnit", "id", "dev-m1"), new HashMap<>()),
                       delete.proxy());

        assertEquals(403, reset.status);
        assertEquals(403, delete.status);
        assertEquals(ConfigurationStatus.READY, module.institutionService().getStatus());
        assertTrue(module.hierarchyService().getById("dev-m1").isPresent());
    }

    @Test
    void adminAddsAChildUnit() throws Exception
    {
        Response response = new Response();
        Map<String, String> form = Map.of("action", "addUnit", "parentId", "univ-x", "typeCode", "FACULTE",
                                          "name", "Faculty of Arts", "attr_FACULTE_doyen", "Rabe");

        servlet.doPost(request(admin(), form, new HashMap<>()), response.proxy());

        assertTrue(response.redirect.startsWith("/dess/app/institution?unit="), response.redirect);
        assertEquals("univ-x", module.hierarchyService().getByCode("FACULTY_OF_ARTS").orElseThrow().parentId());
        assertEquals("Rabe", module.hierarchyService().getByCode("FACULTY_OF_ARTS").orElseThrow()
                                   .value("doyen").orElseThrow().value());
    }

    @Test
    void aRefusedUnitKeepsTheFormAndShowsTheError() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        Response response = new Response();
        Map<String, String> form = Map.of("action", "addUnit", "parentId", "univ-x", "typeCode", "FACULTE",
                                          "name", "Faculty of Arts");

        servlet.doPost(request(admin(), form, attributes), response.proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        assertEquals(400, response.status);
        assertEquals(Messages.get("error.institutionInvalid"), view.getError());
        assertEquals("Faculty of Arts", view.getForm().get("name"));
        assertEquals("univ-x", view.getAdd().parentId());
        assertTrue(module.hierarchyService().getByCode("FACULTY_OF_ARTS").isEmpty());
    }

    @Test
    void adminDeletesALeafButNotAParent() throws Exception
    {
        servlet.doPost(request(admin(), Map.of("action", "deleteUnit", "id", "dev-m1"), new HashMap<>()),
                       new Response().proxy());
        Response refused = new Response();
        servlet.doPost(request(admin(), Map.of("action", "deleteUnit", "id", "univ-x"), new HashMap<>()),
                       refused.proxy());

        assertTrue(module.hierarchyService().getById("dev-m1").isEmpty());
        assertEquals(400, refused.status);
        assertTrue(module.hierarchyService().getById("univ-x").isPresent());
    }

    @Test
    void resetEmptiesTheInstitutionAndThePageOffersTheSetup() throws Exception
    {
        Response response = new Response();

        servlet.doPost(request(admin(), Map.of("action", "reset"), new HashMap<>()), response.proxy());

        assertEquals("/dess/app/institution", response.redirect);
        assertEquals(ConfigurationStatus.NOT_INITIALIZED, module.institutionService().getStatus());
        assertTrue(java.nio.file.Files.exists(tmp.resolve("institution.xml.bak")));

        Map<String, Object> attributes = new HashMap<>();
        servlet.doGet(request(admin(), Map.of(), attributes), new Response().proxy());
        InstitutionView view = (InstitutionView) attributes.get("page");
        assertFalse(view.isReady());
        assertTrue(view.isWritable());
    }

    @Test
    void aNameWithoutLetterIsRefusedAndNothingIsAdded() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();
        Response response = new Response();
        Map<String, String> form = Map.of("action", "addUnit", "parentId", "univ-x", "typeCode", "FACULTE",
                                          "name", "-2", "attr_FACULTE_doyen", "Rabe");

        servlet.doPost(request(admin(), form, attributes), response.proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        assertEquals(400, response.status);
        assertTrue(view.getError() != null && !view.getError().isEmpty());
        assertEquals(2, module.hierarchyService().getChildren("univ-x").size());
    }

    @Test
    void theOnlyPossibleChildTypeIsNamedOnTheAddButton() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of(), attributes), new Response().proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        assertTrue(view.getGraph().getNodes().stream().anyMatch(node -> "+ Faculty".equals(node.addText())));
    }

    @Test
    void aRootUnitCanOnlyUseATopLevelType() throws Exception
    {
        Map<String, Object> attributes = new HashMap<>();

        servlet.doGet(request(admin(), Map.of("add", "root"), attributes), new Response().proxy());

        InstitutionView view = (InstitutionView) attributes.get("page");
        assertEquals(java.util.List.of("UNIVERSITE"),
                     view.getAdd().types().stream().map(option -> option.getValue()).toList());
    }

    private static HttpServletRequest request(SessionUser user, Map<String, String> params,
                                              Map<String, Object> attributes)
    {
        Map<String, Object> sessionAttributes = new HashMap<>();
        sessionAttributes.put(SessionUser.SESSION_ATTRIBUTE, user);
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
            HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
            (proxy, method, args) -> switch (method.getName())
            {
                case "getAttribute" -> sessionAttributes.get(args[0]);
                case "setAttribute" -> sessionAttributes.put((String) args[0], args[1]);
                case "removeAttribute" -> sessionAttributes.remove(args[0]);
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
                case "getSession" -> session;
                case "getContextPath" -> "/dess";
                case "setAttribute" -> attributes.put((String) args[0], args[1]);
                case "getAttribute" -> attributes.get(args[0]);
                case "getRequestDispatcher" -> dispatcher;
                default -> null;
            });
    }

    private static SessionUser admin()
    {
        return SessionUser.from(new UserAccount("u-admin", "admin", "Administrator", "hash", true,
                                                Set.of(RoleCatalog.admin())));
    }

    private static SessionUser professor()
    {
        return SessionUser.from(new UserAccount("u-prof", "prof", "Professor", "hash", true,
                                                Set.of(RoleCatalog.professor())));
    }

    private static void setField(Object target, String name, Object value) throws Exception
    {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static final class Response
    {
        private int status = 200;
        private String redirect;

        private HttpServletResponse proxy()
        {
            return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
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
