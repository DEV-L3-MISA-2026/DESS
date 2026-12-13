package com.dess.security.web.filter;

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
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Requires a signed-in user for application pages and the REST API.
 *
 * <p>API callers receive JSON errors; browser requests are redirected to the login page
 * with a safe return path. The security area also requires the administrator role, and
 * changing the institution structure requires the {@code institution:write} permission.</p>
 */
public class SecurityFilter implements Filter {

    private static final String LOGIN_PATH = "/login";
    private static final String LOGIN_API_PATH = "/api/auth/login";
    private static final String JOIN_PATH = "/join";
    private static final String LOGOUT_PATH = "/logout";
    private static final String HEALTH_PATH = "/api/health";
    private static final String LANGUAGE_PATH = "/language";
    private static final String SETUP_PATH = "/setup";
    private static final String SECURITY_AREA = "/app/security";
    private static final String JSON_401 =
        "{\"code\":\"UNAUTHORIZED\",\"message\":\"Authentication required\"}";
    private static final String JSON_403 =
        "{\"code\":\"FORBIDDEN\",\"message\":\"Access denied\"}";

    @Inject
    private UserManagementService userManagementService;

    @Override
    public void doFilter(
        ServletRequest req,
        ServletResponse res,
        FilterChain chain
    ) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = RequestPaths.path(request);

        addSecurityHeaders(response);

        // Authenticated pages must not come back from the browser cache after
        // sign-out. Static assets keep their normal caching.
        if (!RequestPaths.isStaticAsset(path)) {
            response.setHeader("Cache-Control", "no-store");
        }

        HttpSession session = request.getSession(false);
        SessionUser user =
            session == null
                ? null
                : (SessionUser) session.getAttribute(
                      SessionUser.SESSION_ATTRIBUTE
                  );

        // A fresh database has no account. Every browser request goes to the
        // first-start page until the administrator account exists.
        if (user == null && !setupPageOrAsset(path) && accountsMissing()) {
            redirectToSetup(request, response);
            return;
        }

        if (estRoutePublique(path)) {
            chain.doFilter(req, res);
            return;
        }

        if (user == null) {
            denyUnauthenticated(request, response);
            return;
        }

        String requiredPermission = requiredPermission(
            path,
            request.getMethod()
        );
        if (
            requiredPermission != null && !user.isPermitted(requiredPermission)
        ) {
            denyForbidden(request, response);
            return;
        }

        // The raw URI can hide the target behind encoded or dot segments, so the decoded servlet
        // path is checked as well. Either one naming the editor is enough to require the permission.
        if (
            (estEcritureInstitution(path, request.getMethod()) ||
                estEcritureInstitution(
                    servletPath(request),
                    request.getMethod()
                )) &&
            !user.isPermitted(RoleCatalog.INSTITUTION_WRITE)
        ) {
            denyForbidden(request, response);
            return;
        }

        chain.doFilter(req, res);
    }

    /**
     * Returns the permission code required for a request path and HTTP method,
     * or {@code null} when only authentication is required.
     *
     * @param path normalized path inside the context
     * @param method HTTP method
     * @return required permission code, or {@code null}
     */
    public String requiredPermission(String path, String method) {
        if (path == null) {
            return null;
        }

        if (matchesArea(path, SECURITY_AREA)) {
            return RoleCatalog.SECURITY_MANAGE;
        }

        boolean readOnly = isReadMethod(method);
        if (matchesArea(path, "/app/people")) {
            return readOnly
                ? RoleCatalog.PEOPLE_READ
                : RoleCatalog.PEOPLE_WRITE;
        }
        if (matchesArea(path, "/app/academic")) {
            return readOnly
                ? RoleCatalog.ACADEMIC_READ
                : RoleCatalog.ACADEMIC_WRITE;
        }
        if (matchesArea(path, "/app/scheduling")) {
            return readOnly
                ? RoleCatalog.SCHEDULING_READ
                : RoleCatalog.SCHEDULING_WRITE;
        }
        if (
            matchesArea(path, "/app/assessments") ||
            matchesArea(path, "/app/exam-sessions") ||
            matchesArea(path, "/app/examinations") ||
            matchesArea(path, "/app/results")
        ) {
            return readOnly
                ? RoleCatalog.ASSESSMENT_READ
                : RoleCatalog.ASSESSMENT_WRITE;
        }
        if (estEcritureInstitution(path, method)) {
            return RoleCatalog.INSTITUTION_WRITE;
        }
        if (readOnly && isInstitutionPage(path)) {
            return RoleCatalog.INSTITUTION_READ;
        }

        return null;
    }

    private static boolean matchesArea(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private static boolean isReadMethod(String method) {
        return (
            method == null ||
            "GET".equalsIgnoreCase(method) ||
            "HEAD".equalsIgnoreCase(method) ||
            "OPTIONS".equalsIgnoreCase(method)
        );
    }

    private static boolean isInstitutionPage(String path) {
        return path.isEmpty() || "/".equals(path) || "/index.jsp".equals(path);
    }

    /**
     * Checks whether a request tries to change the institution structure.
     */
    public boolean estEcritureInstitution(String path, String method) {
        if (path == null || method == null) {
            return false;
        }

        if (
            "GET".equalsIgnoreCase(method) ||
            "HEAD".equalsIgnoreCase(method) ||
            "OPTIONS".equalsIgnoreCase(method)
        ) {
            return false;
        }

        return (
            !path.equals(LOGIN_PATH) &&
            !path.equals(LOGOUT_PATH) &&
            !path.equals(SETUP_PATH) &&
            !path.startsWith("/api/") &&
            !path.startsWith("/app/") &&
            !path.startsWith("/assets/") &&
            !path.equals("/favicon.ico")
        );
    }

    /**
     * Checks whether a path is available without a session.
     */
    public boolean estRoutePublique(String path) {
        if (path == null) {
            return false;
        }

        return (
            path.equals(LOGIN_PATH) ||
            path.equals(LOGIN_API_PATH) ||
            path.equals(JOIN_PATH) ||
            path.equals(SETUP_PATH) ||
            path.equals(LANGUAGE_PATH) ||
            path.equals(HEALTH_PATH) ||
            path.startsWith("/assets/") ||
            path.equals("/favicon.ico")
        );
    }

    /**
     * @param path application-relative request path
     * @return {@code true} when the first-start redirect must leave the request alone
     */
    private static boolean setupPageOrAsset(String path) {
        return (
            path != null &&
            (path.equals(SETUP_PATH) ||
                path.equals(LANGUAGE_PATH) ||
                path.equals(HEALTH_PATH) ||
                path.startsWith("/assets/") ||
                path.equals("/favicon.ico"))
        );
    }

    /**
     * @return {@code true} when the account table is empty and the setup page is required
     */
    private boolean accountsMissing() {
        // The filter is also used in unit tests without CDI injection.
        return (
            userManagementService != null &&
            userManagementService.findAll().isEmpty()
        );
    }

    private static void redirectToSetup(
        HttpServletRequest request,
        HttpServletResponse response
    ) throws IOException {
        if (RequestPaths.isApi(request)) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, JSON_401);
            return;
        }

        response.sendRedirect(request.getContextPath() + SETUP_PATH);
    }

    /** Alias for compatibility with existing tests. */
    public boolean isRoutePublic(String chemin) {
        return estRoutePublique(chemin);
    }

    /**
     * Returns the decoded and normalized path that the container resolved for the request.
     *
     * @param request current request
     * @return the servlet path followed by the path info, or {@code null} when both are absent
     */
    private static String servletPath(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();

        if (servletPath == null && pathInfo == null) {
            return null;
        }

        return (
            (servletPath == null ? "" : servletPath) +
            (pathInfo == null ? "" : pathInfo)
        );
    }

    private static void denyUnauthenticated(
        HttpServletRequest request,
        HttpServletResponse response
    ) throws IOException {
        if (RequestPaths.isApi(request)) {
            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, JSON_401);
            return;
        }

        String target = request.getRequestURI();
        String query = request.getQueryString();

        if (query != null && !query.isBlank()) {
            target = target + "?" + query;
        }

        String login = request.getContextPath() + LOGIN_PATH;
        response.sendRedirect(
            login + "?next=" + URLEncoder.encode(target, StandardCharsets.UTF_8)
        );
    }

    private static void denyForbidden(
        HttpServletRequest request,
        HttpServletResponse response
    ) throws IOException {
        if (RequestPaths.isApi(request)) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN, JSON_403);
            return;
        }

        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    private static void writeJson(
        HttpServletResponse response,
        int status,
        String body
    ) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(body);
    }

    private static void addSecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "same-origin");
        response.setHeader(
            "Content-Security-Policy",
            "default-src 'self'; script-src 'self' 'unsafe-inline'; " +
                "style-src 'self' 'unsafe-inline'; img-src 'self' data:; " +
                "font-src 'self' data:; base-uri 'self'; form-action 'self'"
        );
    }
}
