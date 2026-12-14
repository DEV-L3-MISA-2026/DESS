package com.dess.security.application;

import java.util.List;
import java.util.Optional;

import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.UserAccount;

/**
 * Invites people by email and turns an invitation into an account.
 *
 * <p>An invitation carries the email address, the role to grant and a secret
 * token. There is no mail server in the project: the administrator copies the
 * join link and sends it through any channel. The invited person chooses a
 * display name and a password, and the account username becomes the email
 * address.</p>
 */
public interface InvitationService
{
    /**
     * Returns every invitation, newest first.
     *
     * @return all invitations
     */
    List<AccountInvitation> findAll();

    /**
     * Finds an invitation by identifier.
     *
     * @param id invitation identifier
     * @return the invitation, or an empty result
     */
    Optional<AccountInvitation> findById(String id);

    /**
     * Finds an invitation by token.
     *
     * @param token secret from the join link
     * @return the invitation, or an empty result
     */
    Optional<AccountInvitation> findByToken(String token);

    /**
     * Creates an invitation for an email address and a role.
     *
     * @param email invited address
     * @param roleCode role to grant when the invitation is accepted
     * @param invitedBy username of the administrator who sends the invitation
     * @return the new invitation, including its token
     */
    AccountInvitation invite(String email, String roleCode, String invitedBy);

    /**
     * Revokes an invitation that has not been accepted yet.
     *
     * @param id invitation identifier
     */
    void revoke(String id);

    /**
     * Accepts an invitation and creates the account.
     *
     * @param token secret from the join link
     * @param displayName name shown in the interface
     * @param password plain password chosen by the invited person
     * @return the new account
     */
    UserAccount accept(String token, String displayName, String password);

    /**
     * Supprimer et revoker une invitation 
     * pourque celle ci ne s'affiche pas dans colonne
     * 
     */
    boolean delete(String invitationId);
}
