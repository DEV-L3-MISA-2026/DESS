package com.dess.security.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the pure path rules of {@link SecurityFilter}.
 */
class SecurityFilterTest
{
    private SecurityFilter filter;

    @BeforeEach
    void setUp()
    {
        filter = new SecurityFilter();
    }

    @Test
    void healthAndLoginApiArePublic()
    {
        assertTrue(filter.estRoutePublique("/api/health"));
        assertTrue(filter.estRoutePublique("/api/auth/login"));
    }

    @Test
    void loginPageAndAssetsArePublic()
    {
        assertTrue(filter.estRoutePublique("/login"));
        assertTrue(filter.estRoutePublique("/join"));
        assertTrue(filter.estRoutePublique("/assets/css/tokens.css"));
        assertTrue(filter.estRoutePublique("/assets/js/shell.js"));
    }

    @Test
    void applicationPagesAndOtherApisAreProtected()
    {
        assertFalse(filter.estRoutePublique("/"));
        assertFalse(filter.estRoutePublique("/app"));
        assertFalse(filter.estRoutePublique("/app/people"));
        assertFalse(filter.estRoutePublique("/api/users"));
        assertFalse(filter.estRoutePublique("/login/extra"));
    }

    @Test
    void nullAndEmptyPathsAreProtected()
    {
        assertFalse(filter.estRoutePublique(""));
        assertFalse(filter.estRoutePublique(null));
    }

    @Test
    void applicationPagesAskTheBrowserNotToCacheThem() throws Exception
    {
        AtomicReference<String> cacheControl = new AtomicReference<>();

        filter.doFilter(request("/app/app", "/app"), response(cacheControl),
                noOpChain());

        assertEquals("no-store", cacheControl.get());
    }

    @Test
    void staticAssetsKeepTheirNormalCaching() throws Exception
    {
        AtomicReference<String> cacheControl = new AtomicReference<>();

        filter.doFilter(request("/app/assets/css/tokens.css", "/app"),
                response(cacheControl), noOpChain());

        assertNull(cacheControl.get());
    }

    private static HttpServletRequest request(String uri, String context)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> context;
                    case "getSession" -> null;
                    case "getQueryString" -> null;
                    default -> null;
                });
    }

    private static HttpServletResponse response(AtomicReference<String> cacheControl)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("setHeader".equals(method.getName())
                            && "Cache-Control".equals(args[0]))
                    {
                        cacheControl.set((String) args[1]);
                    }
                    return null;
                });
    }

    private static FilterChain noOpChain()
    {
        return (request, response) ->
        {
        };
    }

    @Test
    void institutionWritesAreDetectedOnRootEditorAndAliases()
    {
        assertTrue(filter.estEcritureInstitution("/", "POST"));
        assertTrue(filter.estEcritureInstitution("", "POST"));
        assertTrue(filter.estEcritureInstitution("/index.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("/", "post"));
        assertTrue(filter.estEcritureInstitution("/index.jsp;foo", "POST"));
        assertTrue(filter.estEcritureInstitution("/%69ndex.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("//index.jsp", "POST"));
        assertTrue(filter.estEcritureInstitution("/;x", "POST"));
    }

    @Test
    void institutionReadsAndKnownWriteAreasAreNotInstitutionWrites()
    {
        assertFalse(filter.estEcritureInstitution("/", "GET"));
        assertFalse(filter.estEcritureInstitution("/index.jsp", "HEAD"));
        assertFalse(filter.estEcritureInstitution("/", "OPTIONS"));
        assertFalse(filter.estEcritureInstitution("/app/people", "POST"));
        assertFalse(filter.estEcritureInstitution("/api/users", "POST"));
        assertFalse(filter.estEcritureInstitution("/login", "POST"));
        assertFalse(filter.estEcritureInstitution("/logout", "POST"));
        assertFalse(filter.estEcritureInstitution("/assets/css/tokens.css", "POST"));
        assertFalse(filter.estEcritureInstitution("/favicon.ico", "POST"));
        assertFalse(filter.estEcritureInstitution(null, "POST"));
        assertFalse(filter.estEcritureInstitution("/", null));
    }
}
