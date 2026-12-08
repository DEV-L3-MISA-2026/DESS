package com.dess.platform.web.view;

import java.util.Objects;

import com.dess.security.domain.InvitationStatus;

/** One invitation row on the security page. */
public record InvitationRow(String id, String email, String roleLabel, String invitedBy, String createdAt, String expiresAt, InvitationStatus status, Badge badge, String joinUrl)
{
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
    public InvitationRow(String id, String email, String roleLabel, String invitedBy, String createdAt, String expiresAt, InvitationStatus status, String joinUrl)
    {
        this(id, email, roleLabel, invitedBy, createdAt, expiresAt, status,
                switch (status)
                {
                    case PENDING -> Badge.of("info", "Pending");
                    case ACCEPTED -> Badge.of("ok", "Accepted");
                    case REVOKED -> Badge.of("off", "Revoked");
                    case EXPIRED -> Badge.of("warn", "Expired");
                }, joinUrl);
    }

    public InvitationRow
    {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(email, "email is required");
        Objects.requireNonNull(roleLabel, "roleLabel is required");
        Objects.requireNonNull(invitedBy, "invitedBy is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
        Objects.requireNonNull(expiresAt, "expiresAt is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(badge, "badge is required");
        Objects.requireNonNull(joinUrl, "joinUrl is required");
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

    /** @return true when the link still works */
    public boolean isPending()
    {
        return status == InvitationStatus.PENDING;
    }
}
