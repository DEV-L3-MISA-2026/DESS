package com.dess.platform.web;

import com.dess.security.application.LastAdministratorException;
import com.dess.security.application.ScopedAccountManagementException;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.Badge;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.academic.domain.GroupEnrollment;
import com.dess.academic.domain.StudentGroup;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.Person;
import com.dess.platform.web.view.AccountRow;
import com.dess.platform.web.view.InvitationRow;
import com.dess.platform.web.view.SecurityView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.application.InvitationService;
import com.dess.security.application.SendMailService;
import com.dess.security.application.UserManagementService;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.EmailAddress;
import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.InvitationStatus;
import com.dess.security.domain.PasswordPolicy;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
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
 * Account administration.
 *
 * <p>Only the administrator role may open this page. Password hashes are never
 * sent to the view. The page supports invitations, account creation, role
 * assignment, and account activation changes.</p>
 */
@WebServlet("/app/security")
public class SecurityServlet extends HttpServlet
{
    private static final String LIST_PATH = "/app/security";

    @Inject
    private GroupEnrollmentService groupEnrollmentService;

    @Inject
    private StudentGroupService studentGroupService;

    @Inject
    private PeopleService peopleService;

    @Inject
    private SendMailService sendMailService;

    @Inject
    private UserManagementService userManagementService;

    @Inject
    private InvitationService invitationService;

    @Inject
    private AuthorizationService authorizationService;

    @Inject
    private HierarchyService hierarchyService;

    /**
     * @brief Exposes flash messages and renders the security page with empty invitation and account forms.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Web.exposeFlash(request);
        render(request, response, Web.form(), Map.of(), Web.form(), Map.of());
    }

    /**
     * @brief Dispatches account-administration actions after checking security:manage; unknown actions get 400.
     * @param request HTTP request carrying the action and form fields
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SECURITY_MANAGE))
        {
            return;
        }

        String action = Web.param(request, "action");

        switch (action)
        {
            case "", "createAccount" -> createAccount(request, response);
            case "invite" -> invite(request, response);
            case "revoke" -> revoke(request, response);
            case "delete" -> delete(request, response);
            case "assignRoles" -> assignRoles(request, response);
            case "assignScope" -> assignScope(request, response);
            case "deactivate" -> setActive(request, response, false);
            case "reactivate" -> setActive(request, response, true);
            case "propagande" -> propagande(request,response);
            case "activateAccount" -> setAccountActive(request, response, true);
            case "deactivateAccount" -> setAccountActive(request, response, false);
            case "deleteAccount" -> deleteAccount(request, response);
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("security.unknownAction"));
        }
    }

    /**
     * @brief Batch-invites every active enrolled student of a group: creates an invitation and sends its email per person, flashes sent, unsent and skipped counts, then redirects to the list; sends 400 for an invalid group, role or scope.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void propagande(HttpServletRequest request,
                            HttpServletResponse response)
            throws ServletException, IOException
    {
        String groupIdValue = Web.param(request, "groupId");

        if (groupIdValue.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "The group identifier is missing.");
            return;
        }

        UUID groupId;
        try
        {
            groupId = UUID.fromString(groupIdValue);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "The group identifier is malformed.");
            return;
        }

        // One role for the whole batch, as in the individual invite form.
        // A missing role keeps the previous behaviour: STUDENT.
        String role = Web.param(request, "role").trim();
        if (role.isBlank())
        {
            role = RoleCatalog.STUDENT;
        }
        else if (!RoleCatalog.assignableCodes().contains(
                role.toUpperCase(java.util.Locale.ROOT)))
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("security.chooseRoleError"));
            return;
        }

        Set<String> roleCodes = selectedRoleCodes(request, role);
        String roleCode = String.join(",", roleCodes);
        String scope = Web.param(request, "scopeUnitId").trim();
        if (!scope.isEmpty() && unitName(scope) == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("security.scopeUnknown"));
            return;
        }
        Set<Role> resolvedRoles = roleCodes.stream()
                .map(RoleCatalog::byCode)
                .flatMap(java.util.Optional::stream)
                .collect(Collectors.toSet());
        if (!scope.isEmpty() && UserAccount.grantsAccountManagement(resolvedRoles))
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("security.scopeNotForManagers"));
            return;
        }

        StudentGroup group = studentGroupService.findById(groupId)
                .orElse(null);

        if (group == null)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "The selected group was not found.");
            return;
        }

        List<GroupEnrollment> enrollments =
                groupEnrollmentService.listByGroupAndPeriod(
                        group.id(),
                        group.academicPeriodId());

        int invitationCount = 0;
        int mailCount = 0;
        int skippedCount = 0;

        for (GroupEnrollment enrollment : enrollments)
        {
            Person person = peopleService.findById(enrollment.studentId()).orElse(null);

            if (person == null || !person.active())
            {
                skippedCount++;
                continue;
            }

            try
            {
                AccountInvitation invitation = invitationService.invite(
                        person.email(),
                        roleCode,
                        Web.currentUser(request).getUsername(),
                        scope);

                invitationCount++;
                if (sendInvitationEmail(request, invitation))
                {
                    mailCount++;
                }
            }
            catch (IllegalArgumentException exception)
            {
                skippedCount++;
            }
        }

        if (mailCount > 0)
        {
            Web.flash(request, "success",
                    mailCount + " invitation email(s) sent.");
        }
        else
        {
            Web.flash(request, "warning",
                    "No invitation email was sent.");
        }

        if (invitationCount > mailCount)
        {
            Web.flash(request, "warning",
                    (invitationCount - mailCount)
                            + " invitation(s) created but could not be sent.");
        }

        if (skippedCount > 0)
        {
            Web.flash(request, "warning",
                    skippedCount + " student(s) skipped.");
        }

        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @brief Validates email, role and scope, creates an invitation, emails its join link, flashes the result and redirects with the invitation id; re-renders with errors on failure.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void invite(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "email", "role", "scopeUnitId");
        Map<String, String> errors = Web.errors();
        String email = form.get("email").trim();
        String scope = form.get("scopeUnitId").trim();
        if (!scope.isEmpty() && unitName(scope) == null)
        {
            errors.put("invite-scope", Messages.get("security.scopeUnknown"));
        }

        if (email.isEmpty())
        {
            errors.put("invite-email", Messages.get("security.emailRequired"));
        }
        else if (email.length() > UserAccount.MAX_USERNAME_LENGTH)
        {
            errors.put("invite-email", Messages.get("security.max100"));
        }
        else if (!EmailAddress.isValid(email))
        {
            errors.put("invite-email", Messages.get("security.emailInvalid"));
        }

        if (form.get("role").isBlank())
        {
            errors.put("invite-role", Messages.get("security.chooseRoleError"));
        }

        if (!errors.isEmpty())
        {
            renderError(request, response, form, errors, Web.form(), Map.of());
            return;
        }

        try
        {
            AccountInvitation invitation = invitationService.invite(
                    form.get("email"), selectedRoleCode(request, form.get("role")),
                    Web.currentUser(request).getUsername(), scope);
            if (sendInvitationEmail(request, invitation))
            {
                Web.flash(request, "success",
                        Messages.get("security.mailSent", invitation.email()));
            }
            else
            {
                Web.flash(request, "warning", Messages.get("security.mailFailed"));
            }
            Web.redirect(request, response, LIST_PATH + "?invite=" + invitation.id());
        }
        catch (ScopedAccountManagementException exception)
        {
            errors.put("invite-scope", Messages.get("security.scopeNotForManagers"));
            renderError(request, response, form, errors, Web.form(), Map.of());
        }
        catch (IllegalArgumentException exception)
        {
            errors.put("form", ErrorMessages.of(exception));
            renderError(request, response, form, errors, Web.form(), Map.of());
        }
    }

    /**
     * @brief Revokes the invitation named by invitationId, flashes the outcome and redirects to the list; sends 400 when the identifier is blank.
     * @param request HTTP request carrying invitationId
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void revoke(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        String id = Web.param(request, "invitationId");

        if (id.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    Messages.get("security.missingInvitationId"));
            return;
        }

        try
        {
            invitationService.revoke(id);
            Web.flash(request, "success", Messages.get("security.invitationRevoked"));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "warning", Messages.get("security.revokeFailed"));
            Web.redirect(request, response, LIST_PATH);
        }
    }

    /**
     * @brief Creates an account through UserManagementService; flashes success and redirects, or re-renders the page with username, display name, password and role field errors.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void createAccount(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        Map<String, String> form = Web.form(request, "username", "displayName");
        String password = request.getParameter("password");
        String role = Web.param(request, "role");
        // Keep the submitted role so the select stays on the user's choice when
        // the form comes back with an error.
        form.put("role", role);
        Map<String, String> errors = Web.errors();

        try
        {
            userManagementService.create(form.get("username"), password,
                    form.get("displayName"), selectedRoleCodes(request, role));
            Web.flash(request, "success",
                    Messages.get("security.accountCreated", form.get("username")));
            Web.redirect(request, response, LIST_PATH);
        }
        catch (IllegalArgumentException exception)
        {
            if (form.get("username").isBlank())
            {
                errors.put("account-username", Messages.get("security.usernameRequired"));
            }
            else if (form.get("username").trim().length() > UserAccount.MAX_USERNAME_LENGTH)
            {
                errors.put("account-username", Messages.get("security.max100"));
            }
            if (form.get("displayName").isBlank())
            {
                errors.put("account-displayName", Messages.get("security.displayNameRequired"));
            }
            else if (form.get("displayName").trim().length()
                    > UserAccount.MAX_DISPLAY_NAME_LENGTH)
            {
                errors.put("account-displayName", Messages.get("security.max255"));
            }
            if (password == null || password.isBlank())
            {
                errors.put("account-password", Messages.get("security.passwordRequired"));
            }
            else if (password.length() < PasswordPolicy.MINIMUM_LENGTH)
            {
                errors.put("account-password",
                        Messages.get("security.passwordMin", PasswordPolicy.MINIMUM_LENGTH));
            }
            if (role.isBlank())
            {
                errors.put("account-role", Messages.get("security.chooseRoleError"));
            }
            if (errors.isEmpty())
            {
                errors.put("form", ErrorMessages.of(exception));
            }
            renderError(request, response, Web.form(), Map.of(), form, errors);
        }
    }

    /**
     * @brief Builds the account and invitation rows, including a freshly created pending invitation, sets Cache-Control to no-store and renders the SecurityView.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param inviteForm invitation form values to redisplay
     * @param inviteErrors invitation form errors to display
     * @param accountForm account form values to redisplay
     * @param accountErrors account form errors to display
     */
    private void render(HttpServletRequest request, HttpServletResponse response,
                        Map<String, String> inviteForm, Map<String, String> inviteErrors,
                        Map<String, String> accountForm, Map<String, String> accountErrors)
            throws ServletException, IOException
    {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        String currentId = Web.currentUser(request).getId();
        List<AccountRow> accounts = userManagementService.findAll().stream()
                .map(account -> new AccountRow(
                        account.id(),
                        account.username(),
                        account.displayName(),
                        account.roles().stream()
                                .sorted(Comparator.comparing(Role::code))
                                .map(role -> roleLabel(role.code()))
                                .collect(Collectors.joining(", ")),
                        Badge.active(account.active()),
                        account.active(),
                        account.id().equals(currentId),
                        mainRoleOf(account),
                        supplementaryRolesOf(account),
                        account.scoped() ? scopeLabel(account.scopeUnitId()) : "",
                        !UserAccount.grantsAccountManagement(account.roles()),
                        unitOptions(account.scopeUnitId())))
                .toList();

        List<InvitationRow> invitations = invitationService.findAll().stream()
                .map(invitation -> toRow(request, invitation, now))
                .toList();

        InvitationRow newInvite = invitationService.findById(
                        Web.param(request, "invite"))
                .filter(invitation -> invitation.status(now) == InvitationStatus.PENDING)
                .map(invitation -> toRow(request, invitation, now))
                .orElse(null);

        SecurityView view = new SecurityView(accounts, invitations, inviteForm, inviteErrors,
                accountForm, accountErrors, newInvite, studentGroupService.listAll())
                .withInviteScopes(unitOptions(inviteForm.getOrDefault("scopeUnitId", "")))
                .withGroupInviteScopes(unitOptions(""));

        response.setHeader("Cache-Control", "no-store");
        Views.render(request, response, view);
    }

    /**
     * @brief Sends the invitation email containing the join link for the invitation token through SendMailService.
     * @param request HTTP request used to build the absolute join URL
     * @param invitation invitation whose email address and token are used
     * @return true when the email was sent
     */
    private boolean sendInvitationEmail(HttpServletRequest request, AccountInvitation invitation)
    {
        String link = joinUrl(request, invitation.token());
        EmailMessage message = new EmailMessage(
                invitation.email(),
                Messages.get("security.inviteMailSubject"),
                Messages.get("security.inviteMailBody", link));
        return sendMailService.sendEmail(message);
    }

    /**
     * @brief Replaces the roles of an account with the checked ones.
     *
     * <p>An administrator cannot take the administrator role from their own account, and the
     * service refuses to take it from the last active administrator.</p>
     */
    private void assignRoles(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String id = Web.param(request, "accountId");
        // Main role from the select, plus supplementary module permissions in custom mode.
        Set<String> codes = selectedRoleCodes(request, Web.param(request, "role"));
        UserAccount account = userManagementService.findById(id).orElse(null);

        if (account == null)
        {
            Web.flash(request, "error", Messages.get("security.accountNotFound"));
        }
        else if (codes.isEmpty())
        {
            Web.flash(request, "error", Messages.get("security.chooseOneRole"));
        }
        else if (isSelf(request, account) && !codes.contains(RoleCatalog.ADMIN))
        {
            Web.flash(request, "error", Messages.get("security.cannotDropOwnAdmin"));
        }
        else
        {
            try
            {
                userManagementService.assignRoles(id, codes);
                Web.flash(request, "success",
                        Messages.get("security.rolesChanged", account.username()));
            }
            catch (LastAdministratorException exception)
            {
                Web.flash(request, "error", Messages.get("security.lastAdministrator"));
            }
            catch (IllegalArgumentException exception)
            {
                Web.flash(request, "error", Messages.get("security.chooseOneRole"));
            }
        }
        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @brief Deactivates or reactivates an account. A deactivated account cannot sign in;
     *        its history stays.
     */
    private void setActive(HttpServletRequest request, HttpServletResponse response,
                           boolean active) throws IOException
    {
        String id = Web.param(request, "accountId");
        UserAccount account = userManagementService.findById(id).orElse(null);

        if (account == null)
        {
            Web.flash(request, "error", Messages.get("security.accountNotFound"));
        }
        else if (!active && isSelf(request, account))
        {
            Web.flash(request, "error", Messages.get("security.cannotDeactivateSelf"));
        }
        else
        {
            try
            {
                userManagementService.setActive(id, active);
                Web.flash(request, "success", Messages.get(active
                        ? "security.accountReactivated" : "security.accountDeactivated",
                        account.username()));
            }
            catch (LastAdministratorException exception)
            {
                Web.flash(request, "error", Messages.get("security.lastAdministrator"));
            }
        }
        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @brief Limits an account to one unit of the institution, or lifts the limit (PPL-4).
     *
     * <p>An empty choice means the whole institution. The unit must exist in the current
     * configuration. Accounts that manage accounts cannot be limited.</p>
     */
    private void assignScope(HttpServletRequest request, HttpServletResponse response)
            throws IOException
    {
        String id = Web.param(request, "accountId");
        String scope = Web.param(request, "scopeUnitId").trim();
        UserAccount account = userManagementService.findById(id).orElse(null);

        if (account == null)
        {
            Web.flash(request, "error", Messages.get("security.accountNotFound"));
        }
        else if (!scope.isEmpty() && unitName(scope) == null)
        {
            Web.flash(request, "error", Messages.get("security.scopeUnknown"));
        }
        else
        {
            try
            {
                userManagementService.assignScope(id, scope);
                Web.flash(request, "success", scope.isEmpty()
                        ? Messages.get("security.scopeCleared", account.username())
                        : Messages.get("security.scopeChanged", account.username(),
                        scopeLabel(scope)));
            }
            catch (ScopedAccountManagementException exception)
            {
                Web.flash(request, "error", Messages.get("security.scopeNotForManagers"));
            }
        }
        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @param selected unit identifier to select, or empty for the whole institution
     * @return the whole institution, then every unit in tree order, labelled with its path
     */
    private List<Option> unitOptions(String selected)
    {
        String current = selected == null ? "" : selected;
        List<Option> options = new ArrayList<>();
        options.add(Option.of("", Messages.get("security.scopeWhole"), current.isEmpty()));
        try
        {
            for (OrganizationalUnit root : hierarchyService.getRoots())
            {
                for (OrganizationalUnit unit : hierarchyService.getSubtree(root.id()))
                {
                    options.add(Option.of(unit.id(), scopeLabel(unit.id()),
                            unit.id().equals(current)));
                }
            }
        }
        catch (RuntimeException exception)
        {
            // No institution configured yet: only the whole institution can be chosen.
            return List.of(options.get(0));
        }
        return options;
    }

    /**
     * @return the unit path such as "Université › Faculté des sciences", or the identifier
     *         when the configuration no longer has the unit
     */
    private String scopeLabel(String unitId)
    {
        String name = unitName(unitId);
        if (name == null)
        {
            return unitId;
        }
        try
        {
            return hierarchyService.getPath(unitId).stream().map(OrganizationalUnit::name)
                    .collect(Collectors.joining(" › "));
        }
        catch (RuntimeException exception)
        {
            return name;
        }
    }

    /**
     * @return the unit name, or null when the unit does not exist
     */
    private String unitName(String unitId)
    {
        try
        {
            return hierarchyService.getById(unitId).map(OrganizationalUnit::name).orElse(null);
        }
        catch (RuntimeException exception)
        {
            return null;
        }
    }

    /**
     * @brief Checks whether the given account is the signed-in user of the request.
     * @param request HTTP request carrying parameters and session
     * @param account account to compare with the current user
     * @return true when both identifiers match
     */
    private static boolean isSelf(HttpServletRequest request, UserAccount account)
    {
        return account.id().equals(Web.currentUser(request).getId());
    }

    /** The account's main role code (ADMIN, PROFESSOR or STUDENT), or empty when it has none. */
    private static String mainRoleOf(UserAccount account)
    {
        Set<String> held = account.roles().stream().map(Role::code)
                .collect(Collectors.toSet());
        if (held.contains(RoleCatalog.ADMIN))
        {
            return RoleCatalog.ADMIN;
        }
        if (held.contains(RoleCatalog.PROFESSOR))
        {
            return RoleCatalog.PROFESSOR;
        }
        return held.contains(RoleCatalog.STUDENT) ? RoleCatalog.STUDENT : "";
    }

    /** Module role codes beyond the main role, comma-separated for the manage form fragment. */
    private static String supplementaryRolesOf(UserAccount account)
    {
        return account.roles().stream().map(Role::code)
                .filter(code -> !code.equals(RoleCatalog.ADMIN)
                        && !code.equals(RoleCatalog.PROFESSOR)
                        && !code.equals(RoleCatalog.STUDENT))
                .sorted()
                .collect(Collectors.joining(","));
    }

    /**
     * @brief Deletes the invitation named by invitationId and redirects to the security list page.
     * @param request HTTP request carrying invitationId
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    public void delete(HttpServletRequest request,HttpServletResponse response) throws IOException{
        String invitationId = Web.param(request,"invitationId");
        invitationService.delete(invitationId);

        response.sendRedirect(request.getContextPath() + "/app/security");
    }
    /**
     * @brief Sets status 400 and re-renders the security page preserving both forms and their errors.
     * @param request HTTP request carrying parameters and session
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param inviteForm invitation form values to preserve
     * @param inviteErrors invitation form errors to display
     * @param accountForm account form values to preserve
     * @param accountErrors account form errors to display
     */
    private void renderError(HttpServletRequest request, HttpServletResponse response,
                             Map<String, String> inviteForm, Map<String, String> inviteErrors,
                             Map<String, String> accountForm, Map<String, String> accountErrors)
            throws ServletException, IOException
    {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, inviteForm, inviteErrors, accountForm, accountErrors);
    }

    /**
     * @brief Maps an invitation to its display row with role and scope label, formatted dates, status at the given time and join URL.
     * @param request HTTP request used to build the join URL
     * @param invitation invitation to map
     * @param now reference time for status and dates
     * @return the invitation display row
     */
    private InvitationRow toRow(HttpServletRequest request,
                                AccountInvitation invitation, OffsetDateTime now)
    {
        String role = roleLabel(invitation.roleCode());
        return new InvitationRow(
                invitation.id(),
                invitation.email(),
                invitation.scopeUnitId() == null ? role
                        : Messages.get("security.roleInUnit", role,
                        scopeLabel(invitation.scopeUnitId())),
                invitation.invitedBy(),
                Web.moment(invitation.createdAt()),
                Web.moment(invitation.expiresAt()),
                invitation.status(now),
                joinUrl(request, invitation.token()));
    }

    /**
     * @brief Returns the localized display label for a role code through RoleLabels.
     * @param roleCode role code to label
     * @return the role label
     */
    private static String roleLabel(String roleCode)
    {
        return RoleLabels.of(roleCode);
    }

    /**
     * @brief Builds the absolute join URL for a token from the request scheme, host, port and context path, omitting default ports.
     * @param request HTTP request carrying parameters and session
     * @param token invitation token
     * @return the absolute join URL
     */
    private static String joinUrl(HttpServletRequest request, String token)
    {
        String scheme = request.getScheme();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80)
                || ("https".equals(scheme) && port == 443);
        String authority = request.getServerName()
                + (defaultPort ? "" : ":" + port);

        return scheme + "://" + authority + request.getContextPath()
                + "/join?token=" + token;
    }

    /**
     * @brief Collects the selected role codes: the uppercased base role plus, in custom mode, every resolvable permission checkbox value.
     * @param request HTTP request carrying permissionMode and permission parameters
     * @param baseRole main role from the select, may be blank or null
     * @return the ordered set of selected role codes
     */
    private static Set<String> selectedRoleCodes(HttpServletRequest request, String baseRole)
    {
        Set<String> roleCodes = new LinkedHashSet<>();
        if (baseRole != null && !baseRole.isBlank())
        {
            roleCodes.add(baseRole.trim().toUpperCase(java.util.Locale.ROOT));
        }

        if ("custom".equals(Web.param(request, "permissionMode")))
        {
            String[] permissions = request.getParameterValues("permission");
            if (permissions != null)
            {
                for (String permission : permissions)
                {
                    if (permission != null && !permission.isBlank())
                    {
                        RoleCatalog.byCode(permission).ifPresent(role -> roleCodes.add(role.code()));
                    }
                }
            }
        }

        return roleCodes;
    }

    /**
     * @brief Joins the selected role codes with commas for storage in an invitation or account form.
     * @param request HTTP request carrying permissionMode and permission parameters
     * @param baseRole main role from the select, may be blank or null
     * @return the comma-joined role codes
     */
    private static String selectedRoleCode(HttpServletRequest request, String baseRole)
    {
        return String.join(",", selectedRoleCodes(request, baseRole));
    }

    /**
     * @brief Activates or deactivates the account named by accountId, flashes the outcome and redirects to the list; sends 400 when the identifier is blank.
     * @param request HTTP request carrying accountId
     * @param response HTTP response receiving the rendered view, error or redirect
     * @param active true to activate, false to deactivate
     */
    private void setAccountActive(HttpServletRequest request,
                                  HttpServletResponse response,
                                  boolean active)
            throws IOException
    {
        String id = Web.param(request, "accountId");
        if (id.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "The account identifier is missing.");
            return;
        }

        try
        {
            userManagementService.setActive(id, active);
            Web.flash(request, "success", active
                    ? Messages.get("security.accountActivated")
                    : Messages.get("security.accountDeactivated"));
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "warning", Messages.get("security.accountUpdateFailed"));
        }
        Web.redirect(request, response, LIST_PATH);
    }

    /**
     * @brief Deletes the account named by accountId, flashes the outcome and redirects to the list; sends 400 when the identifier is blank.
     * @param request HTTP request carrying accountId
     * @param response HTTP response receiving the rendered view, error or redirect
     */
    private void deleteAccount(HttpServletRequest request,
                               HttpServletResponse response)
            throws IOException
    {
        String id = Web.param(request, "accountId");
        if (id.isBlank())
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "The account identifier is missing.");
            return;
        }

        try
        {
            userManagementService.delete(id);
            Web.flash(request, "success", Messages.get("security.accountDeleted"));
        }
        catch (IllegalArgumentException exception)
        {
            Web.flash(request, "warning", Messages.get("security.accountDeleteFailed"));
        }
        Web.redirect(request, response, LIST_PATH);
    }
}
