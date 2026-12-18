package com.dess.security.domain;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence port for email invitations.
 *
 * <p>The application layer depends on this interface. The JPA adapter stores the
 * rows in {@code security_account_invitation}.</p>
 */
public interface AccountInvitationRepository
{
    /**
     * Finds an invitation by identifier.
     *
     * @param id invitation identifier
     * @return the invitation, or an empty result
     */
    Optional<AccountInvitation> findById(String id);

    /**
     * Finds an invitation by its secret token.
     *
     * @param token token from the join link
     * @return the invitation, or an empty result
     */
    Optional<AccountInvitation> findByToken(String token);

    /**
     * Finds the invitation for an email that is neither accepted nor revoked.
     *
     * @param email email address
     * @return the open invitation, or an empty result
     */
    Optional<AccountInvitation> findOpenByEmail(String email);

    /**
     * Returns every invitation, newest first.
     *
     * @return all invitations
     */
    List<AccountInvitation> findAll();

    /**
     * Saves a new invitation or updates an existing one.
     *
     * @param invitation invitation to save
     */
    void save(AccountInvitation invitation);

    /**
     * Marks an invitation accepted if it is still open and not expired.
     *
     * @param token invitation token
     * @param acceptedAt acceptance instant
     * @return true when this call moved the invitation to accepted
     */
    boolean markAccepted(String token, OffsetDateTime acceptedAt);

    /**
     * Marks an invitation revoked if it is still open.
     *
     * @param id invitation identifier
     * @param revokedAt revocation instant
     * @return true when this call moved the invitation to revoked
     */
    boolean revoke(String id, OffsetDateTime revokedAt);

    boolean delete(String id);
}
