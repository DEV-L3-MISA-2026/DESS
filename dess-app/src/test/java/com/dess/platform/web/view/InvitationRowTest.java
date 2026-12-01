package com.dess.platform.web.view;

import com.dess.security.domain.InvitationStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvitationRowTest
{
    @Test
    void aPendingInvitationIsTheOnlyOneWithActions()
    {
        assertTrue(row(InvitationStatus.PENDING).isPending());
        assertFalse(row(InvitationStatus.ACCEPTED).isPending());
        assertFalse(row(InvitationStatus.REVOKED).isPending());
        assertFalse(row(InvitationStatus.EXPIRED).isPending());
    }

    @Test
    void eachStatusHasItsOwnToneAndLabel()
    {
        assertBadge(InvitationStatus.PENDING, "info", "Pending");
        assertBadge(InvitationStatus.ACCEPTED, "ok", "Accepted");
        assertBadge(InvitationStatus.REVOKED, "off", "Revoked");
        assertBadge(InvitationStatus.EXPIRED, "warn", "Expired");
    }

    @Test
    void theJoinUrlIsExposedForTheCopyButton()
    {
        assertEquals("http://localhost/join?token=abc",
                row(InvitationStatus.PENDING).getJoinUrl());
    }

    private static void assertBadge(InvitationStatus status, String tone, String label)
    {
        Badge badge = row(status).getBadge();

        assertEquals(tone, badge.getTone());
        assertEquals(label, badge.getLabel());
    }

    private static InvitationRow row(InvitationStatus status)
    {
        return new InvitationRow("inv-1", "alice@example.org", "Student", "admin",
                "2026-12-01 09:00 UTC", "2026-12-08 09:00 UTC", status,
                "http://localhost/join?token=abc");
    }
}
