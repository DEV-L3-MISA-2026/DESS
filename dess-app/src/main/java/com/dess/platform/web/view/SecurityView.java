package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;

import com.dess.academic.domain.StudentGroup;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.web.RoleLabels;
import com.dess.shared.i18n.Messages;

/**
 * Do not touch it
 */
public final class SecurityView implements PageView
{
    private final PageChrome chrome;
    private final List<AccountRow> accounts;
    private final List<InvitationRow> invitations;
    private final List<Option> inviteRoles;
    private final List<Option> accountRoles;
    private final List<StudentGroup> groups;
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
    private List<Option> inviteScopes = List.of();
    private List<Option> groupInviteScopes = List.of();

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
     * @param groups group enrollments available to the page
     */
    public SecurityView(List<AccountRow> accounts, List<InvitationRow> invitations, Map<String, String> inviteForm, Map<String, String> inviteErrors, Map<String, String> accountForm, Map<String, String> accountErrors, InvitationRow newInvite,List<StudentGroup> groups)
    {
        this.chrome = PageChrome.builder(Messages.get("security.title"),
                        Messages.get("security.context"), "security",
                        "/WEB-INF/views/security/index.jsp")
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .build();

        this.accounts = List.copyOf(accounts);
        this.invitations = List.copyOf(invitations);
        this.groups = List.copyOf(groups);
        this.inviteForm = Map.copyOf(inviteForm);
        this.inviteErrors = Map.copyOf(inviteErrors);
        this.accountForm = Map.copyOf(accountForm);
        this.accountErrors = Map.copyOf(accountErrors);
        this.newInvite = newInvite;
        this.inviteRoles = roleOptions(this.inviteForm.getOrDefault("role",RoleCatalog.STUDENT));
        this.accountRoles = roleOptions(this.accountForm.getOrDefault("role", ""));
        String accountsCount = Messages.count(accounts.size(), "security.account.one",
                "security.account.many");
        this.accountCountLabel = Messages.get("security.countSuffix", accountsCount);
        long pending = invitations.stream().filter(InvitationRow::isPending).count();
        this.pendingCountLabel = pending == 0
                ? Messages.get("security.noPending")
                : Messages.get("security.countSuffix",
                        Messages.count((int) pending, "security.pending.one",
                                "security.pending.many"));
        this.summaryLabel = Messages.get("security.summary", accountsCount,
                pending == 0
                        ? Messages.get("security.noPendingShort")
                        : Messages.count((int) pending, "security.pending.one",
                                "security.pending.many"));
        this.accountsEmpty = EmptyState.of(Messages.get("empty.accounts.title"),
                Messages.get("empty.accounts.message"));
        this.invitationsEmpty = EmptyState.of(Messages.get("empty.invitations.title"),
                Messages.get("empty.invitations.message"));
    }

    public SecurityView(List<AccountRow> accounts, List<InvitationRow> invitations,
                        Map<String, String> inviteForm, Map<String, String> inviteErrors,
                        Map<String, String> accountForm, Map<String, String> accountErrors,
                        InvitationRow newInvite)
    {
        this(accounts, invitations, inviteForm, inviteErrors, accountForm, accountErrors,
                newInvite, List.of());
    }

    /**
     * Compatibility constructor for the accounts table alone.
     *
     * @param accounts accounts
     * @param form submitted direct-creation values
     * @param errors field errors
     */
    public SecurityView(List<AccountRow> accounts, Map<String, String> form, Map<String, String> errors)
    {
        this(accounts, List.of(), Map.of(), Map.of(), form, errors, null, List.of());
    }

    /**
     * @brief Offers a unit scope on the invitation form (task PPL-4).
     * @param units units of the institution, labelled with their path; the first option is the
     *              whole institution
     * @return this view
     */
    public SecurityView withInviteScopes(List<Option> units)
    {
        this.inviteScopes = List.copyOf(units);
        return this;
    }

    /**
     * @return the scope choices of the invitation form; empty when no institution is set up
     */
    public List<Option> getInviteScopes()
    {
        return inviteScopes;
    }

    /**
     * @brief Offers a unit scope on the group invitation form.
     * @param units units of the institution, labelled with their path; the first option is the
     *              whole institution
     * @return this view
     */
    public SecurityView withGroupInviteScopes(List<Option> units)
    {
        this.groupInviteScopes = List.copyOf(units);
        return this;
    }

    /**
     * @return the scope choices of the group invitation form; empty when no institution is set up
     */
    public List<Option> getGroupInviteScopes()
    {
        return groupInviteScopes;
    }

    private static List<Option> roleOptions(String selectedCode)
    {
        List<Option> options = new java.util.ArrayList<>();
        options.add(Option.of("", Messages.get("security.chooseRole"), selectedCode.isBlank()));
        for (String code : RoleCatalog.assignableCodes())
        {
            options.add(Option.of(code, RoleLabels.of(code), code.equals(selectedCode)));
        }
        return List.copyOf(options);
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

    public List<StudentGroup> getGroups()
    {
        return groups;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }
}
