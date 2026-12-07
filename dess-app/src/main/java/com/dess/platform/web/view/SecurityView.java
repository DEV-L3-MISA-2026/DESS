package com.dess.platform.web.view;

import com.dess.security.domain.RoleCatalog;

import java.util.List;
import java.util.Map;

/**
 * Accounts, invitations and the two account-creation forms on the security page.
 *
 * <p>The invitation form is the primary workflow: an administrator enters an
 * email address and a role, then sends the generated link. Creating an account
 * with a password directly stays available as a secondary form for people who
 * cannot open the link.</p>
 */
public final class SecurityView implements PageView
{
    private final PageChrome chrome;
    private final List<AccountRow> accounts;
    private final List<InvitationRow> invitations;
    private final List<Option> inviteRoles;
    private final List<Option> accountRoles;
    private final Map<String, String> inviteForm;
    private final Map<String, String> inviteErrors;
    private final Map<String, String> accountForm;
    private final Map<String, String> accountErrors;
    private final InvitationRow newInvite;
    private final String accountCountLabel;
    private final String pendingCountLabel;
    private final String summaryLabel;
    private final EmptyState accountsEmpty;
    private final EmptyState invitationsEmpty;

    /**
     * Creates the page.
     *
     * @param accounts existing accounts
     * @param invitations invitations, newest first
     * @param inviteForm submitted invitation values
     * @param inviteErrors invitation field errors
     * @param accountForm submitted direct-creation values
     * @param accountErrors direct-creation field errors
     * @param newInvite invitation created by the last request, or {@code null}
     */
    public SecurityView(List<AccountRow> accounts, List<InvitationRow> invitations,
                        Map<String, String> inviteForm,
                        Map<String, String> inviteErrors,
                        Map<String, String> accountForm,
                        Map<String, String> accountErrors,
                        InvitationRow newInvite)
    {
        this.chrome = PageChrome.builder("Security", "Accounts and invitations", "security",
                        "/WEB-INF/views/security/index.jsp")
                .description("Invite people by email, and see who can sign in. Accounts are "
                        + "separate from people records, and passwords are never displayed.")
                .breadcrumb("Overview", "/app")
                .headerAction("Invite someone", "#invite")
                .build();
        this.accounts = List.copyOf(accounts);
        this.invitations = List.copyOf(invitations);
        this.inviteForm = Map.copyOf(inviteForm);
        this.inviteErrors = Map.copyOf(inviteErrors);
        this.accountForm = Map.copyOf(accountForm);
        this.accountErrors = Map.copyOf(accountErrors);
        this.newInvite = newInvite;
        this.inviteRoles = roleOptions(this.inviteForm.getOrDefault("role",
                RoleCatalog.STUDENT));
        this.accountRoles = roleOptions(this.accountForm.getOrDefault("role", ""));
        String accountsCount = Views.count(accounts.size(), "account", "accounts");
        this.accountCountLabel = accountsCount + ".";
        long pending = invitations.stream().filter(InvitationRow::isPending).count();
        this.pendingCountLabel = pending == 0
                ? "No pending invitation."
                : Views.count((int) pending, "pending invitation", "pending invitations") + ".";
        this.summaryLabel = accountsCount + " · "
                + (pending == 0
                        ? "no pending invitation"
                        : Views.count((int) pending, "pending invitation",
                                "pending invitations")) + ".";
        this.accountsEmpty = EmptyState.of("No account exists.",
                "Set DESS_ADMIN_PASSWORD before starting the application to seed the "
                        + "administrator account, or create one below.");
        this.invitationsEmpty = EmptyState.of("No invitation yet.",
                "Invite a person by email, then send them the generated link.");
    }

    /**
     * Compatibility constructor for the accounts table alone.
     *
     * @param accounts accounts
     * @param form submitted direct-creation values
     * @param errors field errors
     */
    public SecurityView(List<AccountRow> accounts, Map<String, String> form,
                        Map<String, String> errors)
    {
        this(accounts, List.of(), Map.of(), Map.of(), form, errors, null);
    }

    private static List<Option> roleOptions(String selectedCode)
    {
        return List.of(
                Option.of("", "Choose a role", selectedCode.isBlank()),
                Option.of(RoleCatalog.STUDENT, "Student",
                        RoleCatalog.STUDENT.equals(selectedCode)),
                Option.of(RoleCatalog.PROFESSOR, "Professor",
                        RoleCatalog.PROFESSOR.equals(selectedCode)),
                Option.of(RoleCatalog.ADMIN, "Administrator",
                        RoleCatalog.ADMIN.equals(selectedCode)));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<AccountRow> getAccounts()
    {
        return accounts;
    }

    public List<InvitationRow> getInvitations()
    {
        return invitations;
    }

    public List<Option> getInviteRoles()
    {
        return inviteRoles;
    }

    public List<Option> getAccountRoles()
    {
        return accountRoles;
    }

    /**
     * @return the role options for the direct-creation form, kept for older views
     */
    public List<Option> getRoles()
    {
        return accountRoles;
    }

    public Map<String, String> getInviteForm()
    {
        return inviteForm;
    }

    public Map<String, String> getInviteErrors()
    {
        return inviteErrors;
    }

    public Map<String, String> getAccountForm()
    {
        return accountForm;
    }

    /**
     * @return the direct-creation errors, kept for older views
     */
    public Map<String, String> getErrors()
    {
        return accountErrors;
    }

    public Map<String, String> getAccountErrors()
    {
        return accountErrors;
    }

    public InvitationRow getNewInvite()
    {
        return newInvite;
    }

    public String getAccountCountLabel()
    {
        return accountCountLabel;
    }

    /**
     * @return the account count, kept for older views
     */
    public String getCountLabel()
    {
        return accountCountLabel;
    }

    public String getPendingCountLabel()
    {
        return pendingCountLabel;
    }

    public String getSummaryLabel()
    {
        return summaryLabel;
    }

    public EmptyState getAccountsEmpty()
    {
        return accountsEmpty;
    }

    public EmptyState getInvitationsEmpty()
    {
        return invitationsEmpty;
    }
}
