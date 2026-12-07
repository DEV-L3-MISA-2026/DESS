package com.dess.platform.web.view;

import java.util.Map;
import java.util.Objects;

/**
 * The public join page shown from an invitation link.
 *
 * <p>The page has two states: a form for a usable invitation, and an explanation
 * when the link is unknown, expired, revoked or already used.</p>
 */
public final class JoinView
{
    private final boolean valid;
    private final String token;
    private final String email;
    private final String roleLabel;
    private final String invitedBy;
    private final String expiresAt;
    private final String unavailableReason;
    private final Map<String, String> form;
    private final Map<String, String> errors;

    private JoinView(boolean valid, String token, String email, String roleLabel,
                     String invitedBy, String expiresAt, String unavailableReason,
                     Map<String, String> form, Map<String, String> errors)
    {
        this.valid = valid;
        this.token = token;
        this.email = email;
        this.roleLabel = roleLabel;
        this.invitedBy = invitedBy;
        this.expiresAt = expiresAt;
        this.unavailableReason = unavailableReason;
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
    }

    /**
     * @param token invitation token
     * @param email invited address
     * @param roleLabel role the account will receive
     * @param invitedBy administrator username
     * @param expiresAt formatted expiry instant
     * @param form submitted values
     * @param errors field errors
     * @return a usable join form
     */
    public static JoinView form(String token, String email, String roleLabel,
                                String invitedBy, String expiresAt,
                                Map<String, String> form, Map<String, String> errors)
    {
        return new JoinView(true, Objects.requireNonNull(token, "token"),
                Objects.requireNonNull(email, "email"),
                Objects.requireNonNull(roleLabel, "roleLabel"),
                Objects.requireNonNull(invitedBy, "invitedBy"),
                Objects.requireNonNull(expiresAt, "expiresAt"), "",
                form == null ? Map.of() : form,
                errors == null ? Map.of() : errors);
    }

    /**
     * @param token token from the link, possibly blank
     * @param reason why the link cannot be used
     * @return an explanation instead of the form
     */
    public static JoinView unavailable(String token, String reason)
    {
        return new JoinView(false, token == null ? "" : token, "", "", "", "",
                Objects.requireNonNull(reason, "reason"), Map.of(), Map.of());
    }

    public boolean isValid()
    {
        return valid;
    }

    public String getToken()
    {
        return token;
    }

    public String getEmail()
    {
        return email;
    }

    public String getRoleLabel()
    {
        return roleLabel;
    }

    public String getInvitedBy()
    {
        return invitedBy;
    }

    public String getExpiresAt()
    {
        return expiresAt;
    }

    public String getUnavailableReason()
    {
        return unavailableReason;
    }

    public Map<String, String> getForm()
    {
        return form;
    }

    public Map<String, String> getErrors()
    {
        return errors;
    }
}
