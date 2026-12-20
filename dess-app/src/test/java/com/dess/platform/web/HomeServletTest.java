package com.dess.platform.web;

import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.Test;

import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeServletTest
{
    @Test
    void studentIsSentToTheStudentDashboard() throws Exception
    {
        SessionUser student = SessionUser.from(new UserAccount("u-student",
                "student@example.com", "Student", "hash", true,
                Set.of(RoleCatalog.student())));
        AtomicReference<String> redirect = new AtomicReference<>();

        new HomeServlet().doGet(request(student), response(redirect));

        assertEquals("/dess-app/app/student", redirect.get());
    }

    @Test
    void professorIsSentToTheProfessorExamSpace() throws Exception
    {
        SessionUser professor = SessionUser.from(new UserAccount("u-prof",
                "prof@example.com", "Professor", "hash", true,
                Set.of(RoleCatalog.professor())));
        AtomicReference<String> redirect = new AtomicReference<>();

        new HomeServlet().doGet(request(professor), response(redirect));

        assertEquals("/dess-app/app/professor", redirect.get());
        assertTrue(Web.isProfessorOnly(professor));
        assertFalse(Web.isProfessorOnly(null));
    }

    @Test
    void onlyAStudentWithoutAdminRoleIsSentToTheStudentSpace()
    {
        SessionUser student = SessionUser.from(new UserAccount("u-student",
                "student@example.com", "Student", "hash", true,
                Set.of(RoleCatalog.student())));
        SessionUser admin = SessionUser.from(new UserAccount("u-admin", "admin",
                "Administrator", "hash", true, Set.of(RoleCatalog.admin())));
        SessionUser professor = SessionUser.from(new UserAccount("u-prof", "prof",
                "Professor", "hash", true, Set.of(RoleCatalog.professor())));

        assertTrue(Web.isStudentOnly(student));
        assertFalse(Web.isStudentOnly(admin));
        assertFalse(Web.isStudentOnly(professor));
        assertFalse(Web.isStudentOnly(null));
    }

    private static HttpServletRequest request(SessionUser user)
    {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getAttribute" -> SessionUser.SESSION_ATTRIBUTE.equals(args[0])
                            ? user : null;
                    default -> null;
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getSession" -> session;
                    case "getContextPath" -> "/dess-app";
                    case "setAttribute", "removeAttribute" -> null;
                    default -> null;
                });
    }

    private static HttpServletResponse response(AtomicReference<String> redirect)
    {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("sendRedirect".equals(method.getName()))
                    {
                        redirect.set((String) args[0]);
                    }
                    return null;
                });
    }
}
