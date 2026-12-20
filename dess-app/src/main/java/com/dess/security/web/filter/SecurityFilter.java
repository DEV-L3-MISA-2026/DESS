package com.dess.security.web.filter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.dess.security.application.UserManagementService;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.RequestPaths;
import com.dess.security.web.SessionUser;

import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Exige un utilisateur connecté pour les pages de l'application et l'API REST.
 *
 * <p>Les appels API reçoivent des erreurs JSON ; les requêtes du navigateur sont redirigées vers
 * la page de connexion avec un chemin de retour sécurisé. La zone de sécurité exige également le
 * rôle administrateur, et toute modification de la structure de l'établissement nécessite la
 * permission {@code institution:write}.</p>
 */
public class SecurityFilter implements Filter
{
    private static final String LOGIN_PATH = "/login";
    private static final String LOGIN_API_PATH = "/api/auth/login";
    private static final String JOIN_PATH = "/join";
    private static final String LOGOUT_PATH = "/logout";
    private static final String HEALTH_PATH = "/api/health";
    private static final String LANGUAGE_PATH = "/language";
    private static final String SETUP_PATH = "/setup";
    private static final String SECURITY_AREA = "/app/security";
    private static final String STUDENT_AREA = "/app/student";
    private static final String PROFESSOR_AREA = "/app/professor";
    private static final String JSON_401 =
            "{\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication required\"}";
    private static final String JSON_403 =
            "{\"code\":\"FORBIDDEN\",\"message\":\"Access denied\"}";

    @Inject
    private UserManagementService userManagementService;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = RequestPaths.path(request);

        addSecurityHeaders(response);

        // Les pages authentifiées ne doivent pas être récupérées depuis le cache du navigateur
        // après une déconnexion. Les ressources statiques conservent leur mise en cache normale.
        if (!RequestPaths.isStaticAsset(path))
        {
            response.setHeader("Cache-Control", "no-store");
        }

        HttpSession session = request.getSession(false);
        SessionUser user = session == null
                ? null
                : (SessionUser) session.getAttribute(SessionUser.SESSION_ATTRIBUTE);

        // Une base neuve n'a aucun compte : toute requête du navigateur va à la page de
        // premier démarrage tant que le compte administrateur n'existe pas.
        if (user == null && !setupPageOrAsset(path) && accountsMissing())
        {
            redirectToSetup(request, response);
            return;
        }

        if (estRoutePublique(path))
        {
            chain.doFilter(req, res);
            return;
        }

        if (user == null)
        {
            denyUnauthenticated(request, response);
            return;
        }

        // The student and professor roles are read-only spaces. A
        // non-administrator student may only open the student pages, and a
        // non-administrator professor only the professor exam pages, plus
        // signing out or changing their own password. Every administrative
        // route, including the full people list, stays refused even though
        // those roles carry the broad read permissions used by the service
        // layer. An account holding both roles may open both spaces.
        if (isRestricted(user))
        {
            String method = request.getMethod();
            String resolved = servletPath(request);

            if (!allowedForRestricted(user, path, method)
                    || (resolved != null && !allowedForRestricted(user, resolved, method)))
            {
                denyForbidden(request, response);
                return;
            }
        }

        if (matchesArea(path, STUDENT_AREA) && !user.hasRole(RoleCatalog.STUDENT))
        {
            denyForbidden(request, response);
            return;
        }

        if (matchesArea(path, PROFESSOR_AREA) && !user.hasRole(RoleCatalog.PROFESSOR))
        {
            denyForbidden(request, response);
            return;
        }

        String requiredPermission = requiredPermission(path, request.getMethod());
        if (requiredPermission != null && !user.isPermitted(requiredPermission))
        {
            denyForbidden(request, response);
            return;
        }

        // L'URI brute peut dissimuler la cible derrière des segments encodés ou avec des points,
        // donc le chemin servlet décodé est aussi vérifié. Chaque chemin nommant l'éditeur exige
        // la permission correspondante.
        if ((estEcritureInstitution(path, request.getMethod())
                || estEcritureInstitution(servletPath(request), request.getMethod()))
                && !user.isPermitted(RoleCatalog.INSTITUTION_WRITE))
        {
            denyForbidden(request, response);
            return;
        }

        chain.doFilter(req, res);
    }

    /**
     * Retourne le code de permission requis pour un chemin de requête et une méthode HTTP,
     * ou {@code null} lorsque seule l'authentification est requise.
     *
     * @param path chemin normalisé à l'intérieur du contexte
     * @param method méthode HTTP
     * @return code de permission requis, ou {@code null}
     */
    public String requiredPermission(String path, String method)
    {
        if (path == null)
        {
            return null;
        }

        if (matchesArea(path, SECURITY_AREA))
        {
            return RoleCatalog.SECURITY_MANAGE;
        }

        boolean readOnly = isReadMethod(method);
        if (matchesArea(path, "/app/people"))
        {
            return readOnly ? RoleCatalog.PEOPLE_READ : RoleCatalog.PEOPLE_WRITE;
        }
        if (matchesArea(path, "/app/academic"))
        {
            return readOnly ? RoleCatalog.ACADEMIC_READ : RoleCatalog.ACADEMIC_WRITE;
        }
        if (matchesArea(path, "/app/scheduling"))
        {
            return readOnly ? RoleCatalog.SCHEDULING_READ : RoleCatalog.SCHEDULING_WRITE;
        }
        if (matchesArea(path, "/app/assessments")
                || matchesArea(path, "/app/exam-sessions")
                || matchesArea(path, "/app/examinations")
                || matchesArea(path, "/app/results"))
        {
            return readOnly ? RoleCatalog.ASSESSMENT_READ : RoleCatalog.ASSESSMENT_WRITE;
        }
        if (estEcritureInstitution(path, method))
        {
            return RoleCatalog.INSTITUTION_WRITE;
        }
        if (readOnly && isInstitutionPage(path))
        {
            return RoleCatalog.INSTITUTION_READ;
        }

        return null;
    }

    private static boolean matchesArea(String path, String prefix)
    {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    /**
     * @param user signed-in user
     * @return true when the account is a student without the administrator role
     */
    private static boolean isStudentOnly(SessionUser user)
    {
        return user.hasRole(RoleCatalog.STUDENT) && !user.isAdmin();
    }

    private static boolean isProfessorOnly(SessionUser user)
    {
        return user.hasRole(RoleCatalog.PROFESSOR) && !user.isAdmin();
    }

    /**
     * A restricted account stays in its space, unless a supplementary permission
     * (granted beyond its main role) opens that exact administrative route:
     * e.g. a STUDENT or PROFESSOR account given {@code security:manage} through
     * a module role may open {@code /app/security}, and nothing else changes.
     */
    private boolean allowedForRestricted(SessionUser user, String path, String method)
    {
        return estCheminRestreint(user, path, method)
                || opensBySupplementaryPermission(user, path, method);
    }

    private boolean opensBySupplementaryPermission(SessionUser user, String path, String method)
    {
        String required = requiredPermission(path, method);
        return required != null && user.isPermitted(required)
                && !mainRolePermissions(user).contains(required);
    }

    private static java.util.Set<String> mainRolePermissions(SessionUser user)
    {
        java.util.Set<String> codes = new java.util.HashSet<>();
        if (user.hasRole(RoleCatalog.STUDENT))
        {
            RoleCatalog.student().permissions().forEach(p -> codes.add(p.code()));
        }
        if (user.hasRole(RoleCatalog.PROFESSOR))
        {
            RoleCatalog.professor().permissions().forEach(p -> codes.add(p.code()));
        }
        return codes;
    }

    private static boolean isRestricted(SessionUser user)
    {
        return isStudentOnly(user) || isProfessorOnly(user);
    }

    /**
     * Tells whether a restricted account may call a path with a method,
     * according to the spaces its roles open.
     */
    public boolean estCheminRestreint(SessionUser user, String path, String method)
    {
        if (user == null)
        {
            return false;
        }
        if (isStudentOnly(user) && estCheminEtudiant(path, method))
        {
            return true;
        }
        return isProfessorOnly(user) && estCheminProfesseur(path, method);
    }

    /**
     * Tells whether a professor-only account may call a path with a method.
     *
     * <p>Reads are limited to the overview redirect and the professor exam
     * space. The only writes allowed are signing out and changing the
     * account password.</p>
     *
     * @param path application-relative path
     * @param method HTTP method
     * @return true when a professor-only account may continue
     */
    public boolean estCheminProfesseur(String path, String method)
    {
        if (path == null
                || path.contains("/../")
                || path.endsWith("/..")
                || path.contains("/./")
                || path.endsWith("/."))
        {
            return false;
        }

        if (isReadMethod(method))
        {
            return path.equals("/app") || path.equals("/app/")
                    || path.equals("/app/index.jsp")
                    || matchesArea(path, PROFESSOR_AREA)
                    || path.equals("/app/results/entry")
                    || path.equals("/api/search/rooms-available");
        }

        // Professor writes are narrow: attendance for a session they
        // invigilate, assessment creation for a course they teach, and a
        // session request for a course they teach. The servlets check the
        // person and the teaching assignment again.
        return path.equals(LOGOUT_PATH)
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/password")
                || path.equals("/app/professor/attendance")
                || path.equals("/app/professor/request-session")
                || path.equals("/app/professor/create-exam")
                || path.equals("/app/results/entry");
    }

    /**
     * Tells whether a student-only account may call a path with a method.
     *
     * <p>Reads are limited to the overview redirect and the student space. The
     * only writes allowed are signing out and changing the account password.</p>
     *
     * @param path application-relative path
     * @param method HTTP method
     * @return true when a student-only account may continue
     */
    public boolean estCheminEtudiant(String path, String method)
    {
        if (path == null
                || path.contains("/../")
                || path.endsWith("/..")
                || path.contains("/./")
                || path.endsWith("/."))
        {
            return false;
        }

        if (isReadMethod(method))
        {
            return path.equals("/app") || path.equals("/app/")
                    || path.equals("/app/index.jsp")
                    || matchesArea(path, STUDENT_AREA);
        }

        return path.equals(LOGOUT_PATH)
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/password");
    }

    private static boolean isReadMethod(String method)
    {
        return method == null
                || "GET".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }

    private static boolean isInstitutionPage(String path)
    {
        return path.isEmpty() || "/".equals(path) || "/index.jsp".equals(path);
    }

    /**
     * Vérifie si une requête tente de modifier la structure de l'établissement.
     */
    public boolean estEcritureInstitution(String path, String method)
    {
        if (path == null || method == null)
        {
            return false;
        }

        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method))
        {
            return false;
        }

        return !path.equals(LOGIN_PATH)
                && !path.equals(LOGOUT_PATH)
                && !path.equals(SETUP_PATH)
                && !path.startsWith("/api/")
                && !path.startsWith("/app/")
                && !path.startsWith("/assets/")
                && !path.equals("/favicon.ico");
    }

    /**
     * Vérifie si un chemin est accessible sans session.
     */
    public boolean estRoutePublique(String path)
    {
        if (path == null)
        {
            return false;
        }

        return path.equals(LOGIN_PATH)
                || path.equals(LOGIN_API_PATH)
                || path.equals(JOIN_PATH)
                || path.equals(SETUP_PATH)
                || path.equals(LANGUAGE_PATH)
                || path.equals(HEALTH_PATH)
                || path.startsWith("/assets/")
                || path.equals("/favicon.ico");
    }

    /**
     * @param path chemin de requête relatif à l'application
     * @return {@code true} si la redirection de premier démarrage doit laisser passer la requête
     */
    private static boolean setupPageOrAsset(String path)
    {
        return path != null
                && (path.equals(SETUP_PATH)
                || path.equals(LANGUAGE_PATH)
                || path.equals(HEALTH_PATH)
                || path.startsWith("/assets/")
                || path.equals("/favicon.ico"));
    }

    /**
     * @return {@code true} si la table des comptes est vide et que la page de démarrage est requise
     */
    private boolean accountsMissing()
    {
        // Le filtre est aussi utilisé dans les tests unitaires sans injection CDI.
        return userManagementService != null && userManagementService.findAll().isEmpty();
    }

    private static void redirectToSetup(HttpServletRequest request,
                                        HttpServletResponse response) throws IOException
    {
        if (RequestPaths.isApi(request))
        {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, JSON_401);
            return;
        }

        response.sendRedirect(request.getContextPath() + SETUP_PATH);
    }

    /**
     * Retourne le chemin décodé et normalisé résolu par le conteneur pour la requête.
     *
     * @param request requête actuelle
     * @return le chemin servlet suivi des informations de chemin, ou {@code null} si les deux sont absents
     */
    private static String servletPath(HttpServletRequest request)
    {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        if (servletPath == null && pathInfo == null)
        {
            return null;
        }

        return (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
    }

    private static void denyUnauthenticated(HttpServletRequest request,
                                            HttpServletResponse response)
            throws IOException
    {
        if (RequestPaths.isApi(request))
        {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, JSON_401);
            return;
        }

        String target = request.getRequestURI();
        String query = request.getQueryString();

        if (query != null && !query.isBlank())
        {
            target = target + "?" + query;
        }

        String login = request.getContextPath() + LOGIN_PATH;
        response.sendRedirect(login + "?next="
                + URLEncoder.encode(target, StandardCharsets.UTF_8));
    }

    private static void denyForbidden(HttpServletRequest request,
                                      HttpServletResponse response)
            throws IOException
    {
        if (RequestPaths.isApi(request))
        {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN, JSON_403);
            return;
        }

        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    private static void writeJson(HttpServletResponse response, int status, String body)
            throws IOException
    {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(body);
    }

    private static void addSecurityHeaders(HttpServletResponse response)
    {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "same-origin");
        response.setHeader("Content-Security-Policy",
                "default-src 'self'; script-src 'self' 'unsafe-inline'; "
                        + "style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                        + "font-src 'self' data:; base-uri 'self'; form-action 'self'");
    }
}
