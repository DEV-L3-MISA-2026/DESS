package com.dess.security.web.servlet;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

import com.dess.platform.web.Web;
import com.dess.platform.web.view.JoinView;
import com.dess.security.application.InvitationService;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.PasswordPolicy;
import com.dess.security.web.RoleLabels;
import com.dess.security.domain.UserAccount;
import com.dess.shared.i18n.Messages;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Public join page reached from an invitation link.
 *
 * <p>The link carries a secret token. A usable invitation shows a form for the
 * display name and the password; submitting it creates the account, whose
 * username is the invited email address. The page never reveals whether an
 * email address exists outside the token.</p>
 */
@WebServlet("/join")
public class JoinServlet extends HttpServlet
{
    private static final String JOIN_VIEW = "/WEB-INF/views/auth/join.jsp";
    private static final String LOGIN_PATH = "/login";

    @Inject
    private InvitationService invitationService;

    /**
     * @brief Shows the join page for the token parameter with an empty form, delegating invalid or expired tokens to the unavailable view in show.
     * @param request current request, carrying the token parameter
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        show(request, response, Web.param(request, "token"),
                Web.form(), Map.of(), HttpServletResponse.SC_OK);
    }

    /**
     * @brief Validates display name and password, accepts the invitation to create the account and redirects to login with the joined flag, otherwise re-renders the form or unavailable view.
     * @param request current request, carrying token, display name and password fields
     * @param response current response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        String token = Web.param(request, "token");
        Map<String, String> form = Web.form();
        form.put("displayName", Web.param(request, "displayName"));
        String password = request.getParameter("password");
        String confirmation = request.getParameter("confirmPassword");
        Map<String, String> errors = new LinkedHashMap<>();

        if (form.get("displayName").isBlank())
        {
            errors.put("displayName", Messages.get("join.displayNameRequired"));
        }
        else if (form.get("displayName").trim().length() > UserAccount.MAX_DISPLAY_NAME_LENGTH)
        {
            errors.put("displayName", Messages.get("join.max255"));
        }

        if (password == null || password.isBlank())
        {
            errors.put("password", Messages.get("join.passwordRequired"));
        }
        else if (password.length() < PasswordPolicy.MINIMUM_LENGTH)
        {
            errors.put("password", Messages.get("join.passwordMin",
                    PasswordPolicy.MINIMUM_LENGTH));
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
            show(request, response, token, form, errors,
                    HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try
        {
            UserAccount account = invitationService.accept(token, form.get("displayName"),
                    password);
            String target = request.getContextPath() + LOGIN_PATH
                    + "?joined=1&username="
                    + URLEncoder.encode(account.username(), StandardCharsets.UTF_8);
            response.sendRedirect(target);
        }
        catch (IllegalArgumentException exception)
        {
            AccountInvitation invitation = invitationService.findByToken(token).orElse(null);

            if (invitation == null)
            {
                showUnavailable(request, response, token, null,
                        HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            if (!invitation.isPending(now()))
            {
                showUnavailable(request, response, token, invitation,
                        HttpServletResponse.SC_GONE);
                return;
            }

            errors.put("form", Messages.get("join.accountFailed"));
            show(request, response, token, form, errors,
                    HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    /**
     * @brief Looks up the invitation by token and renders the join form when it is pending, or the unavailable view when it is unknown, blank or no longer pending.
     * @param request current request
     * @param response current response
     * @param token invitation token, may be blank
     * @param form form values to preserve in the view
     * @param errors validation errors to show in the view
     * @param status initial HTTP status, replaced by 410 when the invitation is not pending
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void show(HttpServletRequest request, HttpServletResponse response,
                      String token, Map<String, String> form,
                      Map<String, String> errors, int status)
            throws ServletException, IOException
    {
        AccountInvitation invitation = invitationService.findByToken(token).orElse(null);

        if (invitation == null)
        {
            // A missing token is a malformed link; an unknown token is a link that
            // never existed. Neither is a server error.
            showUnavailable(request, response, token, null,
                    token.isBlank()
                            ? HttpServletResponse.SC_BAD_REQUEST
                            : HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        JoinView view;
        if (invitation.isPending(now()))
        {
            view = JoinView.form(invitation.token(), invitation.email(),
                    roleLabel(invitation.roleCode()), invitation.invitedBy(),
                    Web.moment(invitation.expiresAt()) + " UTC", form, errors);
        }
        else
        {
            view = JoinView.unavailable(invitation.token(), reason(invitation));
            status = HttpServletResponse.SC_GONE;
        }

        render(request, response, view, status);
    }

    /**
     * @brief Renders the unavailable join view with the reason for a missing invitation or the invitation status, at the given status.
     * @param request current request
     * @param response current response
     * @param token token echoed in the view
     * @param invitation known invitation, or null when the token is unknown
     * @param status HTTP status to set on the response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void showUnavailable(HttpServletRequest request, HttpServletResponse response,
                                 String token, AccountInvitation invitation, int status)
            throws ServletException, IOException
    {
        String reason = invitation == null
                ? Messages.get("join.invalidLink")
                : reason(invitation);
        render(request, response, JoinView.unavailable(token, reason), status);
    }

    /**
     * @brief Sets the status and no-store header, exposes the page model, and forwards to the join view.
     * @param request current request
     * @param response current response
     * @param view page model to expose
     * @param status HTTP status to set on the response
     * @throws ServletException when forwarding to the view fails
     * @throws IOException when the response cannot be written
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
                        JoinView view, int status)
            throws ServletException, IOException
    {
        response.setStatus(status);
        response.setHeader("Cache-Control", "no-store");
        request.setAttribute("page", view);
        request.getRequestDispatcher(JOIN_VIEW).forward(request, response);
    }

    /**
     * @brief Returns the localized unavailable reason matching the current invitation status.
     * @param invitation invitation whose status determines the reason
     * @return localized reason message
     */
    private static String reason(AccountInvitation invitation)
    {
        return switch (invitation.status(now()))
        {
            case ACCEPTED -> Messages.get("join.used");
            case REVOKED -> Messages.get("join.revoked");
            case EXPIRED -> Messages.get("join.expired");
            case PENDING -> Messages.get("join.invalidLink");
        };
    }

    /**
     * @brief Returns the localized label of the invitation role code.
     * @param roleCode role code from the invitation
     * @return localized role label
     */
    private static String roleLabel(String roleCode)
    {
        return RoleLabels.of(roleCode);
    }

    /**
     * @brief Returns the current UTC timestamp used for invitation pending and status checks.
     * @return current UTC time
     */
    private static OffsetDateTime now()
    {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
