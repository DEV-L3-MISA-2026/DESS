package com.dess.platform.web.view;

import com.dess.security.domain.InvitationStatus;

import java.util.Objects;

/** One invitation row on the security page. */
public final class InvitationRow
{
    private final String id;
    private final String email;
    private final String roleLabel;
    private final String invitedBy;
    private final String createdAt;
    private final String expiresAt;
    private final InvitationStatus status;
    private final Badge badge;
    private final String joinUrl;

    /**
     * @param id invitation identifier
     * @param email invited address
     * @param roleLabel human-readable role
     * @param invitedBy administrator username
     * @param createdAt formatted creation instant
     * @param expiresAt formatted expiry instant
     * @param status invitation state
     * @param joinUrl absolute link the invited person opens
     */
    public InvitationRow(String id, String email, String roleLabel, String invitedBy,
                         String createdAt, String expiresAt, InvitationStatus status,
                         String joinUrl)
    {
        this.id = Objects.requireNonNull(id, "id is required");
        this.email = Objects.requireNonNull(email, "email is required");
        this.roleLabel = Objects.requireNonNull(roleLabel, "roleLabel is required");
        this.invitedBy = Objects.requireNonNull(invitedBy, "invitedBy is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.joinUrl = Objects.requireNonNull(joinUrl, "joinUrl is required");
        this.badge = switch (status)
        {
            case PENDING -> Badge.of("info", "Pending");
            case ACCEPTED -> Badge.of("ok", "Accepted");
            case REVOKED -> Badge.of("off", "Revoked");
            case EXPIRED -> Badge.of("warn", "Expired");
        };
    }

    public String getId()
    {
        return id;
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

    public String getCreatedAt()
    {
        return createdAt;
    }

    public String getExpiresAt()
    {
        return expiresAt;
    }

    public InvitationStatus getStatus()
    {
        return status;
    }

    public Badge getBadge()
    {
        return badge;
    }

    public String getJoinUrl()
    {
        return joinUrl;
    }

    /**
     * @return true when the link still works
     */
    public boolean isPending()
    {
        return status == InvitationStatus.PENDING;
    }
}
