package com.dess.platform.web;

import com.dess.security.application.UserManagementService;
import com.dess.security.domain.PasswordPolicy;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * @brief First-start page that creates the administrator account.
 *
 * <p>It replaces the environment-based seeding. The page is public because no account
 * exists yet, and it stays available until the first account is created. Anyone can
 * reach it before that moment; once an account exists the page only redirects to the
 * sign-in page.</p>
 *
 * <p>After the account is created the administrator is signed in and sent to the
 * institution setup page, which is the second step of the first run.</p>
 */
@WebServlet("/setup")
public class SetupAccountServlet extends HttpServlet
{
    static final String SETUP_VIEW = "/WEB-INF/views/auth/setup.jsp";
    static final String INSTITUTION_SETUP_PATH = "/app/institution/setup";
    static final String LOGIN_PATH = "/login";

    private static final String DEFAULT_USERNAME = "admin";

    @Inject
    private UserManagementService userManagementService;

    /**
     * @brief Redirects to login when the first account already exists, otherwise renders the setup form prefilled with the default admin username.
     * @param request current request
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (setupDone())
        {
            Web.redirect(request, response, LOGIN_PATH);
            return;
        }

        Map<String, String> form = Web.form();
        form.put("username", DEFAULT_USERNAME);
        render(request, response, form, Map.of(), HttpServletResponse.SC_OK);
    }

    /**
     * @brief Validates the setup form, creates the ADMIN account, establishes the session and redirects to institution setup, re-rendering the form with errors on failure.
     * @param request current request, carrying username, display name and password fields
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (setupDone())
        {
            Web.redirect(request, response, LOGIN_PATH);
            return;
        }

        Map<String, String> form = Web.form(request, "username", "displayName");
        String password = request.getParameter("password");
        String confirmation = request.getParameter("confirmPassword");
        Map<String, String> errors = Web.errors();

        if (form.get("username").isBlank())
        {
            errors.put("username", Messages.get("security.usernameRequired"));
        }
        else if (form.get("username").length() > UserAccount.MAX_USERNAME_LENGTH)
        {
            errors.put("username", Messages.get("security.max100"));
        }

        if (form.get("displayName").isBlank())
        {
            errors.put("displayName", Messages.get("join.displayNameRequired"));
        }
        else if (form.get("displayName").length() > UserAccount.MAX_DISPLAY_NAME_LENGTH)
        {
            errors.put("displayName", Messages.get("join.max255"));
        }

        if (password == null || password.isBlank())
        {
            errors.put("password", Messages.get("join.passwordRequired"));
        }
        else if (password.length() < PasswordPolicy.MINIMUM_LENGTH)
        {
            errors.put("password", Messages.get("join.passwordMin", PasswordPolicy.MINIMUM_LENGTH));
        }

        if (confirmation == null || confirmation.isBlank())
        {
            errors.put("confirmPassword", Messages.get("join.confirmRequired"));
        }
        else if (password != null && !password.equals(confirmation))
        {
            errors.put("confirmPassword", Messages.get("join.passwordMismatch"));
        }

        if (!errors.isEmpty())
        {
            render(request, response, form, errors, HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        UserAccount account;

        try
        {
            account = userManagementService.create(form.get("username"), password,
                    form.get("displayName"), Set.of(RoleCatalog.ADMIN));
        }
        catch (IllegalArgumentException exception)
        {
            // A parallel request may have created the first account already, so the
            // service can still refuse the username after the emptiness check above.
            errors.put("form", Messages.get("auth.setupFailed"));
            render(request, response, form, errors, HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        SessionUser.establish(request, account);
        Web.redirect(request, response, INSTITUTION_SETUP_PATH);
    }

    /**
     * @brief Returns whether any user account already exists, which closes the public setup page.
     * @return true when the account list is not empty
     */
    private boolean setupDone()
    {
        return !userManagementService.findAll().isEmpty();
    }

    /**
     * @brief Sets the status and no-store header, exposes form and errors as attributes, and forwards to the setup view.
     * @param request current request
     * @param response current response
     * @param form form values to preserve in the view
     * @param errors validation errors to show in the view
     * @param status HTTP status to set on the response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
                        Map<String, String> form, Map<String, String> errors, int status)
            throws ServletException, IOException
    {
        response.setStatus(status);
        response.setHeader("Cache-Control", "no-store");
        request.setAttribute("form", form);
        request.setAttribute("errors", errors);
        request.getRequestDispatcher(SETUP_VIEW).forward(request, response);
    }
}
