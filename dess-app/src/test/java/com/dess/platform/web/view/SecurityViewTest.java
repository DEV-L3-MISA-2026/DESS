package com.dess.platform.web.view;

import com.dess.security.domain.InvitationStatus;
import com.dess.security.domain.RoleCatalog;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityViewTest
{
    @Test
    void countLabelUsesTheSingularForOneAccount()
    {
        SecurityView view = new SecurityView(
                List.of(new AccountRow("admin", "Administrator", "ADMIN", true)),
                Map.of(), Map.of());

        assertEquals("1 account.", view.getCountLabel());
    }

    @Test
    void theSubmittedRoleIsSelected()
    {
        SecurityView view = new SecurityView(List.of(),
                Map.of("role", RoleCatalog.PROFESSOR), Map.of());

        assertEquals(RoleCatalog.PROFESSOR, selectedRole(view));
    }

    @Test
    void noRoleIsSelectedOnAFirstVisit()
    {
        SecurityView view = new SecurityView(List.of(), Map.of(), Map.of());

        assertEquals("", selectedRole(view));
    }

    @Test
    void theInviteFormDefaultsToStudent()
    {
        SecurityView view = new SecurityView(List.of(), List.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), null);

        assertEquals(RoleCatalog.STUDENT, selectedInviteRole(view));
    }

    @Test
    void theSubmittedInviteRoleIsKeptAfterAnError()
    {
        SecurityView view = new SecurityView(List.of(), List.of(),
                Map.of("role", RoleCatalog.PROFESSOR), Map.of("form", "An error."),
                Map.of(), Map.of(), null);

        assertEquals(RoleCatalog.PROFESSOR, selectedInviteRole(view));
    }

    @Test
    void onlyMainRolesAreOfferedForAccountCreationAndInvitations()
    {
        SecurityView view = new SecurityView(List.of(), List.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), null);

        assertTrue(view.getInviteRoles().stream()
                .anyMatch(option -> "STUDENT".equals(option.getValue())));
        assertTrue(view.getInviteRoles().stream()
                .noneMatch(option -> "ACADEMIC_EDITOR".equals(option.getValue())));
        assertTrue(view.getAccountRoles().stream()
                .anyMatch(option -> "PROFESSOR".equals(option.getValue())));
        assertTrue(view.getAccountRoles().stream()
                .noneMatch(option -> "ASSESSMENT_READER".equals(option.getValue())));
    }

    @Test
    void pendingInvitationsAreCountedInTheSummary()
    {
        SecurityView view = new SecurityView(
                List.of(new AccountRow("admin", "Administrator", "Administrator", true)),
                List.of(invitation("a@example.org"), invitation("b@example.org"),
                        new InvitationRow("inv-3", "c@example.org", "Student", "admin",
                                "2026-12-01 09:00 UTC", "2026-12-08 09:00 UTC",
                                InvitationStatus.ACCEPTED, "http://localhost/join?token=c")),
                Map.of(), Map.of(), Map.of(), Map.of(), null);

        assertEquals("2 pending invitations.", view.getPendingCountLabel());
        assertEquals("1 account · 2 pending invitations.", view.getSummaryLabel());
    }

    @Test
    void theNewInviteIsExposedForTheCopyPanel()
    {
        InvitationRow newInvite = invitation("alice@example.org");
        SecurityView view = new SecurityView(List.of(), List.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), newInvite);

        assertEquals(newInvite, view.getNewInvite());
    }

    @Test
    void groupInviteScopesAreExposedWhenSet()
    {
        List<Option> scopes = List.of(
                Option.of("", "Whole institution", true),
                Option.of("fac-sci", "Faculty of Sciences", false));
        SecurityView view = new SecurityView(List.of(), List.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), null).withGroupInviteScopes(scopes);

        assertEquals(2, view.getGroupInviteScopes().size());
        assertEquals("fac-sci", view.getGroupInviteScopes().get(1).getValue());
    }

    private static InvitationRow invitation(String email)
    {
        return new InvitationRow("inv-" + email, email, "Student", "admin",
                "2026-12-01 09:00 UTC", "2026-12-08 09:00 UTC",
                InvitationStatus.PENDING, "http://localhost/join?token=" + email);
    }

    private static String selectedInviteRole(SecurityView view)
    {
        for (Option option : view.getInviteRoles())
        {
            if ("selected".equals(option.getSelectedAttribute()))
            {
                return option.getValue();
            }
        }

        return "";
    }

    private static String selectedRole(SecurityView view)
    {
        for (Option option : view.getRoles())
        {
            if ("selected".equals(option.getSelectedAttribute()))
            {
                return option.getValue();
            }
        }

        return "";
    }
}
