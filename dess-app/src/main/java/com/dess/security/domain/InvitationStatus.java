package com.dess.security.domain;

/**
 * Lifecycle of an email invitation.
 *
 * <p>{@code EXPIRED} is derived from the expiry date; it is not stored. The other
 * states are stored through the acceptance and revocation instants.</p>
 */
public enum InvitationStatus
{
    PENDING,
    ACCEPTED,
    REVOKED,
    EXPIRED
}
