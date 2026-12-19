package com.dess.security.application;

import com.dess.security.domain.UserAccount;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Creates and manages user accounts.
 *
 * <p>The implementation keeps usernames unique, hashes every password and saves changes
 * through the account repository. Plain passwords never leave the service.</p>
 */
public interface UserManagementService
{
    /**
     * Returns every account.
     *
     * @return all accounts, including inactive ones
     */
    List<UserAccount> findAll();

    /**
     * Finds an account by identifier.
     *
     * @param id account identifier
     * @return the account, or an empty result when it does not exist
     */
    Optional<UserAccount> findById(String id);

    /**
     * Finds an account by login name.
     *
     * @param username login name
     * @return the account, or an empty result when it does not exist
     */
    Optional<UserAccount> findByUsername(String username);

    /**
     * Creates an account.
     *
     * @param username unique login name
     * @param rawPassword plain initial password; it must not be stored
     * @param displayName name shown in the interface
     * @param roleCodes codes of the roles to grant
     * @return the new account
     */
    UserAccount create(String username, String rawPassword, String displayName, Set<String> roleCodes);

    /**
     * Changes the display name of an account.
     *
     * @param id account identifier
     * @param displayName new name shown in the interface
     * @return the updated account
     */
    UserAccount updateProfile(String id, String displayName);

    /**
     * Replaces the roles granted to an account.
     *
     * @param id account identifier
     * @param roleCodes codes of the roles to grant
     * @return the updated account
     */
    UserAccount assignRoles(String id, Set<String> roleCodes);

    /**
     * @brief Limits an account to one unit of the institution tree, or lifts the limit (PPL-4).
     *
     * <p>The caller checks that the unit exists: units live in the institution module, which
     * the security module does not read. The new scope applies at the next sign-in.</p>
     *
     * @param id          account identifier
     * @param scopeUnitId unit identifier, or null or blank for the whole institution
     * @return the updated account
     * @throws ScopedAccountManagementException when the account manages accounts (ADMIN or
     *         SECURITY_MANAGER) and a unit is given
     */
    UserAccount assignScope(String id, String scopeUnitId);

    /**
     * Replaces the password of an account.
     *
     * @param id account identifier
     * @param rawPassword new plain password; it must not be stored
     */
    void changePassword(String id, String rawPassword);

    /**
     * Replaces the password of a signed-in account after verifying the current password (Issue #70).
     *
     * @param id account identifier
     * @param currentPassword current plain password to verify
     * @param newPassword new plain password
     */
    void changeOwnPassword(String id, String currentPassword, String newPassword);

    /**
     * Activates or deactivates an account.
     *
     * @param id account identifier
     * @param active new activation state
     */
    void setActive(String id, boolean active);

    /**
     * Deletes an account.
     *
     * @param id account identifier
     */
    void delete(String id);
}
