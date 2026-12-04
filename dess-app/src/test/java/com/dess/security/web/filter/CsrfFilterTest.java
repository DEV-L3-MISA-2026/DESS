package com.dess.security.web.filter;

import com.dess.security.web.CsrfTokens;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour l'Issue #66 :
 * - Vérifie que CsrfFilter rejette les POST sans token CSRF valide
 * - Vérifie que les GET passent toujours
 * - Vérifie que /api/auth/login est exempté (login REST n'a pas de formulaire)
 */
class CsrfFilterTest
{
    // Stocke l'état simulé de notre fausse requête HTTP
    private Map<String, Object> sessionAttributes;
    private Map<String, Object> requestAttributes;
    private Map<String, String> requestParams;
    private Map<String, String> requestHeaders;
    private AtomicReference<String> requestEncoding;
    private AtomicBoolean parameterReadBeforeEncoding;

    // Ces variables enregistrent ce qui s'est passé pendant le test
    private AtomicBoolean chainCalled;        // est-ce que la requête a continué ?
    private AtomicInteger responseStatus;     // quel code HTTP a été envoyé ?
    private AtomicReference<String> responseBody; // quel corps a été envoyé ?

    private HttpSession fakeSession;
    private HttpServletRequest fakeRequest;
    private HttpServletResponse fakeResponse;
    private FilterChain fakeChain;

    // Méthode et chemin configurables pour chaque test
    private String method;
    private String path;

    @BeforeEach
    void setUp() throws Exception
    {
        sessionAttributes = new HashMap<>();
        requestAttributes = new HashMap<>();
        requestParams = new HashMap<>();
        requestHeaders = new HashMap<>();
        requestEncoding = new AtomicReference<>();
        parameterReadBeforeEncoding = new AtomicBoolean(false);
        chainCalled = new AtomicBoolean(false);
        responseStatus = new AtomicInteger(200);
        responseBody = new AtomicReference<>("");

        // Fausse session HTTP
        fakeSession = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getAttribute" -> sessionAttributes.get((String) args[0]);
                        case "setAttribute" -> {
                            sessionAttributes.put((String) args[0], args[1]);
                            yield null;
                        }
                        default -> null;
                    };
                }
        );

        // Fausse réponse HTTP
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        fakeResponse = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "setStatus", "sendError" -> {
                            responseStatus.set((int) args[0]);
                            yield null;
                        }
                        case "setContentType", "setCharacterEncoding" -> null;
                        case "getWriter" -> pw;
                        default -> null;
                    };
                }
        );

        // Fausse requête HTTP — method et path sont définis par chaque test
        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getMethod" -> method;
                        case "getRequestURI" -> "/app" + path;
                        case "getContextPath" -> "/app";
                        case "getSession" -> fakeSession;
                        case "setCharacterEncoding" -> {
                            requestEncoding.set((String) args[0]);
                            yield null;
                        }
                        case "getParameter" -> {
                            if (requestEncoding.get() == null)
                            {
                                parameterReadBeforeEncoding.set(true);
                            }
                            yield requestParams.get(args[0]);
                        }
                        case "getHeader" -> requestHeaders.get(args[0]);
                        case "setAttribute" -> {
                            requestAttributes.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "getAttribute" -> requestAttributes.get(args[0]);
                        default -> null;
                    };
                }
        );

        // Fausse chaîne de filtres : on enregistre juste qu'elle a été appelée
        fakeChain = (FilterChain) Proxy.newProxyInstance(
                FilterChain.class.getClassLoader(),
                new Class<?>[]{FilterChain.class},
                (proxy, m, args) -> {
                    if ("doFilter".equals(m.getName()))
                    {
                        chainCalled.set(true);
                    }
                    return null;
                }
        );
    }

    @Test
    void get_passe_toujours_sans_token() throws Exception
    {
        // Les GET sont "sûrs" : ils ne modifient pas de données, donc pas besoin de CSRF
        method = "GET";
        path = "/people";

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "Un GET doit toujours passer");
    }

    @Test
    void form_values_are_read_as_utf8() throws Exception
    {
        // Le conteneur décode le corps au premier getParameter. L'encodage doit
        // donc être posé avant que le filtre ne lise le jeton CSRF.
        method = "POST";
        path = "/join";

        String token = "token-utf8";
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, token);
        requestParams.put(CsrfTokens.PARAMETER, token);

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertEquals("UTF-8", requestEncoding.get());
        assertFalse(parameterReadBeforeEncoding.get(),
                "Le corps ne doit pas être lu avant d'avoir choisi UTF-8");
    }

    @Test
    void post_sans_token_est_rejete() throws Exception
    {
        // Un POST sans token CSRF doit être bloqué par le filtre
        method = "POST";
        path = "/logout";

        // La session a déjà un token (sinon pas de protection possible)
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, "token-valide");

        // La requête ne fournit PAS le token
        // requestParams reste vide

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertFalse(chainCalled.get(), "Un POST sans token CSRF ne doit pas passer");
        assertEquals(403, responseStatus.get(), "Le statut doit être 403 Forbidden");
    }

    @Test
    void post_avec_bon_token_passe() throws Exception
    {
        // Un POST avec le bon token CSRF doit passer
        method = "POST";
        path = "/logout";

        String token = "mon-token-csrf-valide";
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, token);
        requestParams.put(CsrfTokens.PARAMETER, token); // le formulaire envoie le token

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "Un POST avec le bon token CSRF doit passer");
    }

    @Test
    void post_valide_expose_le_token_pour_le_formulaire_reaffiche() throws Exception
    {
        // Après une erreur de validation, le servlet réaffiche la page depuis le POST.
        // Le formulaire doit retrouver le même token, sinon la seconde soumission est rejetée.
        method = "POST";
        path = "/app/security";

        String token = "token-pour-le-reaffichage";
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, token);
        requestParams.put(CsrfTokens.PARAMETER, token);

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get());
        assertEquals(token, requestAttributes.get(CsrfTokens.REQUEST_ATTRIBUTE));
    }

    @Test
    void post_avec_mauvais_token_est_rejete() throws Exception
    {
        // Un POST avec un token différent de celui de la session doit être bloqué
        method = "POST";
        path = "/logout";

        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, "bon-token");
        requestParams.put(CsrfTokens.PARAMETER, "mauvais-token");

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertFalse(chainCalled.get(), "Un POST avec un mauvais token CSRF ne doit pas passer");
        assertEquals(403, responseStatus.get());
    }

    @Test
    void post_vers_api_auth_login_est_exempt() throws Exception
    {
        // /api/auth/login est exempté : le premier login n'a pas encore de session CSRF
        method = "POST";
        path = "/api/auth/login";

        // Pas de session, pas de token : ça doit quand même passer
        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getMethod" -> "POST";
                        case "getRequestURI" -> "/app/api/auth/login";
                        case "getContextPath" -> "/app";
                        case "getSession" -> null; // pas de session
                        case "getParameter", "getHeader", "setAttribute" -> null;
                        default -> null;
                    };
                }
        );

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "POST /api/auth/login doit être exempté du CSRF");
    }

    @Test
    void post_avec_token_dans_header_passe() throws Exception
    {
        // Les appels JavaScript (fetch) envoient le token dans le header X-CSRF-Token
        method = "POST";
        path = "/api/people";

        String token = "token-pour-javascript";
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, token);
        requestHeaders.put(CsrfTokens.HEADER, token); // header, pas formulaire

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "Un POST avec le token dans le header doit passer");
    }

    @Test
    void post_sans_session_est_delegue_au_security_filter() throws Exception
    {
        // Sans session, il n'y a rien à protéger contre le CSRF, on laisse passer vers SecurityFilter (qui renverra 401)
        method = "POST";
        path = "/app/people";

        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getMethod" -> "POST";
                        case "getRequestURI" -> "/app/people";
                        case "getContextPath" -> "/app";
                        case "getSession" -> null;
                        case "getParameter", "getHeader", "setAttribute" -> null;
                        default -> null;
                    };
                }
        );

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "Sans session, CsrfFilter doit déléguer à SecurityFilter");
    }

    @Test
    void post_join_sans_session_est_rejete() throws Exception
    {
        // Le formulaire de rejoindre est public, mais il doit porter un token :
        // le GET /join crée la session, un POST sans session n'en a donc pas.
        method = "POST";
        path = "/join";

        fakeRequest = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, m, args) -> {
                    return switch (m.getName())
                    {
                        case "getMethod" -> "POST";
                        case "getRequestURI" -> "/app/join";
                        case "getContextPath" -> "/app";
                        case "getSession" -> null;
                        case "getParameter", "getHeader", "setAttribute" -> null;
                        default -> null;
                    };
                }
        );

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertFalse(chainCalled.get(), "POST /join sans token doit être rejeté");
        assertEquals(403, responseStatus.get());
    }

    @Test
    void post_join_avec_bon_token_passe() throws Exception
    {
        method = "POST";
        path = "/join";

        String token = "token-join";
        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, token);
        requestParams.put(CsrfTokens.PARAMETER, token);

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertTrue(chainCalled.get(), "POST /join avec le bon token doit passer");
    }

    @Test
    void post_api_sans_token_retourne_erreur_json_403() throws Exception
    {
        // Une route /api/ rejetée doit retourner un format d'erreur JSON avec le statut 403
        method = "POST";
        path = "/api/users";

        sessionAttributes.put(CsrfTokens.SESSION_ATTRIBUTE, "token-session");
        // aucun token envoyé

        new CsrfFilter().doFilter(fakeRequest, fakeResponse, fakeChain);

        assertFalse(chainCalled.get());
        assertEquals(403, responseStatus.get());
    }
}

