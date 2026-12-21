package com.dess.security.infrastructure.persistence;

import com.dess.security.domain.AccountInvitation;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA mapping of {@code security_account_invitation}.
 *
 * <p>The row keeps the token, the role to grant and the invitation lifecycle.
 * Password values are never stored here; the invited person chooses one when
 * they open the link.</p>
 */
@Entity
@Table(name = "security_account_invitation")
public class SecurityAccountInvitationEntity
{
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "role_code", nullable = false, length = 500)
    private String roleCode;

    @Column(name = "invited_by", nullable = false, length = 100)
    private String invitedBy;

    @Column(nullable = false, length = 64)
    private String token;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    @Column(name = "scope_unit_id", length = 100)
    private String scopeUnitId;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;

    protected SecurityAccountInvitationEntity()
    {
    }

    /**
     * Creates a row.
     *
     * @param id identifier
     * @param email invited address
     * @param roleCode role to grant
     * @param invitedBy administrator username
     * @param token join-link secret
     * @param createdAt creation instant
     * @param expiresAt expiry instant
     * @param acceptedAt acceptance instant, or {@code null}
     * @param revokedAt revocation instant, or {@code null}
     */
    public SecurityAccountInvitationEntity(String id, String email, String roleCode,
                                           String invitedBy, String token,
                                           OffsetDateTime createdAt, OffsetDateTime expiresAt,
                                           OffsetDateTime acceptedAt, OffsetDateTime revokedAt)
    {
        this.id = id;
        this.email = email;
        this.roleCode = roleCode;
        this.invitedBy = invitedBy;
        this.token = token;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.acceptedAt = acceptedAt;
        this.revokedAt = revokedAt;
    }

    /**
     * @param invitation domain invitation, scope included (PPL-4)
     * @return the entity holding every value of the invitation
     */
    public static SecurityAccountInvitationEntity of(
            AccountInvitation invitation)
    {
        SecurityAccountInvitationEntity entity = new SecurityAccountInvitationEntity(
                invitation.id(), invitation.email(), invitation.roleCode(),
                invitation.invitedBy(), invitation.token(), invitation.createdAt(),
                invitation.expiresAt(), invitation.acceptedAt(), invitation.revokedAt());
        entity.scopeUnitId = invitation.scopeUnitId();
        return entity;
    }

    public String getScopeUnitId()
    {
        return scopeUnitId;
    }

    public String getId()
    {
        return id;
    }

    public String getEmail()
    {
        return email;
    }

    public String getRoleCode()
    {
        return roleCode;
    }

    public String getInvitedBy()
    {
        return invitedBy;
    }

    public String getToken()
    {
        return token;
    }

    public OffsetDateTime getCreatedAt()
    {
        return createdAt;
    }

    public OffsetDateTime getExpiresAt()
    {
        return expiresAt;
    }

    public OffsetDateTime getAcceptedAt()
    {
        return acceptedAt;
    }

    public OffsetDateTime getRevokedAt()
    {
        return revokedAt;
    }
}
