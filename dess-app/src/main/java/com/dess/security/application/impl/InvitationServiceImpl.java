package com.dess.security.application.impl;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import com.dess.security.application.InvitationService;
import com.dess.security.application.ScopedAccountManagementException;
import com.dess.security.application.UserManagementService;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.AccountInvitationRepository;
import com.dess.security.domain.EmailAddress;
import com.dess.security.domain.InvitationStatus;
import com.dess.security.domain.PasswordPolicy;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * Creates, revokes and accepts email invitations.
 *
 * <p>Accepting the invitation is one transaction: the invitation is claimed and
 * the account is created together, so a failure while creating the account
 * leaves the link usable. The conditional repository update also stops two
 * concurrent requests from accepting the same link twice.</p>
 */
@ApplicationScoped
public class InvitationServiceImpl implements InvitationService
{
    /** Number of days a join link stays valid. */
    public static final int VALIDITY_DAYS = 7;

    private static final int MAX_EMAIL_LENGTH = 254;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountInvitationRepository invitations;
    private final UserManagementService users;
    private final Supplier<OffsetDateTime> clock;

    /**
     * Creates the service used by the container.
     *
     * @param invitations invitation store
     * @param users account service
     */
    @Inject
    public InvitationServiceImpl(AccountInvitationRepository invitations,
                                 UserManagementService users)
    {
        this(invitations, users, () -> OffsetDateTime.now(ZoneOffset.UTC));
    }

    InvitationServiceImpl(AccountInvitationRepository invitations,
                          UserManagementService users,
                          Supplier<OffsetDateTime> clock)
    {
        this.invitations = Objects.requireNonNull(invitations, "invitations");
        this.users = Objects.requireNonNull(users, "users");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public List<AccountInvitation> findAll()
    {
        return invitations.findAll();
    }

    @Override
    public Optional<AccountInvitation> findById(String id)
    {
        return invitations.findById(id);
    }

    @Override
    public boolean delete(String invitationId)
    {
        if (invitationId == null)
        {
            throw new IllegalArgumentException("Invitation not found");
        }

        AccountInvitation invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found"));
        return invitations.delete(invitation.id());
    }
    @Override
    public Optional<AccountInvitation> findByToken(String token)
    {
        return invitations.findByToken(token);
    }

    @Override
    public AccountInvitation invite(String email, String roleCode, String invitedBy)
    {
        return invite(email, roleCode, invitedBy, null);
    }

    @Override
    public AccountInvitation invite(String email, String roleCode, String invitedBy,
                                    String scopeUnitId)
    {
        String address = normalizeEmail(email);
        String role = requireRole(roleCode);
        String author = requireText(invitedBy, "The inviting administrator is required");
        OffsetDateTime now = clock.get();

        // The invited address becomes the account username, and that column is
        // shorter than the RFC limit for an address. Refuse the invitation now
        // instead of failing when the person opens the link.
        if (address.length() > UserAccount.MAX_USERNAME_LENGTH)
        {
            throw new IllegalArgumentException(
                    "Use an email address of 100 characters or fewer");
        }

        if (users.findByUsername(address).isPresent())
        {
            throw new IllegalArgumentException(
                    "An account already uses this email address");
        }

        Optional<AccountInvitation> open = invitations.findOpenByEmail(address);
        if (open.isPresent())
        {
            if (open.get().status(now) == InvitationStatus.PENDING)
            {
                throw new IllegalArgumentException(
                        "An invitation is already pending for this email address");
            }

            // An expired row still occupies the partial unique index. Revoke it
            // before inserting the replacement.
            invitations.revoke(open.get().id(), now);
        }

        String scope = scopeUnitId == null || scopeUnitId.isBlank() ? null : scopeUnitId.trim();
        Set<Role> resolvedRoles = Arrays.stream(role.split(","))
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .map(RoleCatalog::byCode)
                .flatMap(Optional::stream)
                .collect(java.util.stream.Collectors.toSet());
        if (scope != null && UserAccount.grantsAccountManagement(resolvedRoles))
        {
            throw new ScopedAccountManagementException();
        }

        AccountInvitation invitation = new AccountInvitation(
                UUID.randomUUID().toString(),
                address,
                role,
                author,
                newToken(),
                now,
                now.plusDays(VALIDITY_DAYS),
                null,
                null,
                scope);

        invitations.save(invitation);
        return invitation;
    }

    @Override
    public void revoke(String id)
    {
        AccountInvitation invitation = invitations.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found"));
        OffsetDateTime now = clock.get();

        if (invitation.status(now) == InvitationStatus.ACCEPTED)
        {
            throw new IllegalArgumentException("An accepted invitation cannot be revoked");
        }

        invitations.revoke(id, now);
    }

    @Override
    @Transactional
    public UserAccount accept(String token, String displayName, String password)
    {
        String value = requireText(token, "This invitation link is not valid");
        AccountInvitation invitation = invitations.findByToken(value)
                .orElseThrow(() -> new IllegalArgumentException(
                        "This invitation link is not valid"));
        OffsetDateTime now = clock.get();

        switch (invitation.status(now))
        {
            case ACCEPTED -> throw new IllegalArgumentException(
                    "This invitation has already been used");
            case REVOKED -> throw new IllegalArgumentException(
                    "This invitation was revoked");
            case EXPIRED -> throw new IllegalArgumentException(
                    "This invitation has expired");
            case PENDING -> { }
        }

        String name = requireText(displayName, "A display name is required");

        if (name.length() > UserAccount.MAX_DISPLAY_NAME_LENGTH)
        {
            throw new IllegalArgumentException(
                    "Use a display name of 255 characters or fewer");
        }

        PasswordPolicy.requireValid(password);

        if (users.findByUsername(invitation.email()).isPresent())
        {
            throw new IllegalArgumentException(
                    "An account already uses this email address");
        }

        if (!invitations.markAccepted(value, now))
        {
            throw new IllegalArgumentException("This invitation is no longer available");
        }

        Set<String> roleCodes = Arrays.stream(invitation.roleCode().split(","))
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));

        UserAccount account = users.create(invitation.email(), password, name, roleCodes);
        // PPL-4: the account starts with the scope of its invitation, never wider.
        return invitation.scopeUnitId() == null ? account
                : users.assignScope(account.id(), invitation.scopeUnitId());
    }

    /**
     * @param email raw email address
     * @return the trimmed lower-case address
     * @throws IllegalArgumentException when the address is missing or malformed
     */
    public static String normalizeEmail(String email)
    {
        String value = EmailAddress.normalize(email);

        if (value.length() > MAX_EMAIL_LENGTH)
        {
            throw new IllegalArgumentException("Enter a valid email address");
        }

        return value;
    }

    /**
     * @param roleCode role code
     * @return the canonical role code
     * @throws IllegalArgumentException when the role is unknown
     */
    public static String requireRole(String roleCode)
    {
        if (roleCode == null || roleCode.isBlank())
        {
            throw new IllegalArgumentException("Choose a valid role");
        }

        // One main role (STUDENT, PROFESSOR or ADMIN) may carry supplementary
        // per-module permissions, stored as extra module role codes such as
        // ACADEMIC_EDITOR. RoleCatalog.byCode resolves both kinds; invented
        // codes such as ACADEMIC_ADMIN stay unknown and are refused.
        Set<String> canonical = Arrays.stream(roleCode.split(","))
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .map(code -> RoleCatalog.byCode(code)
                        .map(Role::code)
                        .orElseThrow(() -> new IllegalArgumentException("Choose a valid role")))
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));

        if (canonical.isEmpty())
        {
            throw new IllegalArgumentException("Choose a valid role");
        }
        return String.join(",", canonical);
    }

    private static String newToken()
    {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String requireText(String value, String message)
    {
        if (value == null || value.trim().isBlank())
        {
            throw new IllegalArgumentException(message);
        }

        return value.trim();
    }
}
