package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinViewTest
{
    @Test
    void aUsableInvitationShowsTheFormWithTheInvitedIdentity()
    {
        JoinView view = JoinView.form("token-1", "alice@example.org", "Student",
                "admin", "2026-12-08 09:00 UTC", Map.of("displayName", "Alice"),
                Map.of("password", "Choose a password."));

        assertTrue(view.isValid());
        assertEquals("alice@example.org", view.getEmail());
        assertEquals("Student", view.getRoleLabel());
        assertEquals("Alice", view.getForm().get("displayName"));
        assertEquals("Choose a password.", view.getErrors().get("password"));
    }

    @Test
    void anUnusableLinkExplainsWhyInsteadOfShowingTheForm()
    {
        JoinView view = JoinView.unavailable("token-2", "This invitation has expired.");

        assertFalse(view.isValid());
        assertEquals("token-2", view.getToken());
        assertEquals("This invitation has expired.", view.getUnavailableReason());
        assertTrue(view.getForm().isEmpty());
    }

    @Test
    void aMissingTokenIsStillCarriedForTheView()
    {
        JoinView view = JoinView.unavailable(null, "This invitation link is not valid.");

        assertEquals("", view.getToken());
    }

    @Test
    void theFormValuesAreCopied()
    {
        Map<String, String> form = new java.util.HashMap<>();
        form.put("displayName", "Alice");
        JoinView view = JoinView.form("token-1", "alice@example.org", "Student",
                "admin", "2026-12-08 09:00 UTC", form, Map.of());

        form.put("displayName", "Changed");

        assertEquals("Alice", view.getForm().get("displayName"));
    }

}
