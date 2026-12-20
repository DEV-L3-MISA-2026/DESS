package com.dess.security.application.impl;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.security.application.InvitationService;
import com.dess.security.application.UserManagementService;
import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.AccountInvitationRepository;
import com.dess.security.domain.InvitationStatus;
import com.dess.security.application.ScopedAccountManagementException;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.infrastructure.persistence.InMemoryUserAccountRepository;

/**
 * Unit tests for email invitations.
 */
class InvitationServiceImplTest
{
    private static final OffsetDateTime START =
            OffsetDateTime.parse("2026-12-01T09:00:00Z");
    private static final String ADMIN = "admin";

    private final AtomicReference<OffsetDateTime> now = new AtomicReference<>(START);
    private FakeInvitationRepository invitations;
    private InvitationService service;
    private UserManagementService users;

    @BeforeEach
    void setUp()
    {
        PasswordEncoder encoder = new PasswordEncoder()
        {
            @Override
            public String encode(String rawPassword)
            {
                return "hash:" + rawPassword;
            }

            @Override
            public boolean matches(String rawPassword, String encodedPassword)
            {
                return encodedPassword.equals("hash:" + rawPassword);
            }
        };

        invitations = new FakeInvitationRepository();
        users = new UserManagementServiceImpl(
                new InMemoryUserAccountRepository(encoder, null, null), encoder);
        service = new InvitationServiceImpl(invitations, users, now::get);
    }

    @Test
    void inviteCreatesAPendingLinkForSevenDays()
    {
        AccountInvitation invitation = service.invite("  Alice@Example.org ", "student", ADMIN);

        assertEquals("alice@example.org", invitation.email());
        assertEquals(RoleCatalog.STUDENT, invitation.roleCode());
        assertEquals(ADMIN, invitation.invitedBy());
        assertEquals(36, invitation.id().length(),
                "security_account_invitation.id is VARCHAR(36)");
        assertEquals(64, invitation.token().length());
        assertEquals(START.plusDays(InvitationServiceImpl.VALIDITY_DAYS),
                invitation.expiresAt());
        assertEquals(InvitationStatus.PENDING, invitation.status(START));
    }

    @Test
    void inviteRejectsMalformedAddressesAndUnknownRoles()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("", RoleCatalog.STUDENT, ADMIN));
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("alice", RoleCatalog.STUDENT, ADMIN));
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("alice@example", RoleCatalog.STUDENT, ADMIN));
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("alice@example.org", "MASTER", ADMIN));
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("alice@example.org", RoleCatalog.STUDENT, " "));
    }

    @Test
    void aModuleRoleTravelsFromTheInvitationToTheAccount()
    {
        AccountInvitation invitation = service.invite("bob@example.org", "academic_editor", ADMIN);

        assertEquals("ACADEMIC_EDITOR", invitation.roleCode());
        UserAccount account = service.accept(invitation.token(), "Bob", "secret123");
        assertTrue(account.roles().stream().anyMatch(role -> "ACADEMIC_EDITOR".equals(role.code())));
        assertTrue(account.roles().stream().flatMap(role -> role.permissions().stream())
                .anyMatch(permission -> RoleCatalog.ACADEMIC_WRITE.equals(permission.code())));
    }

    @Test
    void theUnitOfTheInvitationBecomesTheScopeOfTheAccount()
    {
        AccountInvitation invitation = service.invite("fac@example.org", "PEOPLE_EDITOR", ADMIN,
                "unit-sciences");

        UserAccount account = service.accept(invitation.token(), "Faculty", "secret123");

        assertEquals("unit-sciences", invitation.scopeUnitId());
        assertEquals("unit-sciences", account.scopeUnitId());
        assertEquals("unit-sciences", users.findById(account.id()).orElseThrow().scopeUnitId());
    }

    @Test
    void anAdministratorInvitationCannotBeLimitedToAUnit()
    {
        assertThrows(ScopedAccountManagementException.class, () -> service.invite(
                "boss@example.org", RoleCatalog.ADMIN, ADMIN, "unit-sciences"));
        assertThrows(ScopedAccountManagementException.class, () -> service.invite(
                "sec@example.org", "SECURITY_MANAGER", ADMIN, "unit-sciences"));
        assertThrows(ScopedAccountManagementException.class, () -> service.invite(
                "combo@example.org", "STUDENT,SECURITY_MANAGER", ADMIN, "unit-sciences"));
        assertNull(service.invite("plain@example.org", RoleCatalog.ADMIN, ADMIN, " ")
                .scopeUnitId(), "a blank unit means the whole institution");
    }

    @Test
    void anInventedModuleRoleIsRefused()
    {
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("bob@example.org", "ACADEMIC_ADMIN", ADMIN));
        assertThrows(IllegalArgumentException.class,
                () -> service.invite("bob@example.org", "SECURITY_READER", ADMIN));
    }

    @Test
    void inviteRejectsAnAddressTooLongToBecomeAUsername()
    {
        String longAddress = "a".repeat(95) + "@example.org";

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.invite(longAddress, RoleCatalog.STUDENT, ADMIN));

        assertEquals("Use an email address of 100 characters or fewer",
                exception.getMessage());
    }

    @Test
    void acceptRejectsADisplayNamePastTheColumnLimit()
    {
        AccountInvitation invitation = service.invite("alice@example.org",
                RoleCatalog.STUDENT, ADMIN);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.accept(invitation.token(), "N".repeat(256), "secret123"));

        assertEquals("Use a display name of 255 characters or fewer",
                exception.getMessage());
        assertEquals(InvitationStatus.PENDING, invitation.status(START));
    }

    @Test
    void inviteRejectsAnAddressThatAlreadyHasAnAccount()
    {
        users.create("alice@example.org", "secret123", "Alice",
                java.util.Set.of(RoleCatalog.STUDENT));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.invite("ALICE@example.org", RoleCatalog.STUDENT, ADMIN));

        assertEquals("An account already uses this email address", exception.getMessage());
    }

    @Test
    void inviteRejectsASecondPendingInvitationForTheSameAddress()
    {
        service.invite("alice@example.org", RoleCatalog.STUDENT, ADMIN);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.invite("ALICE@example.org", RoleCatalog.PROFESSOR, ADMIN));

        assertEquals("An invitation is already pending for this email address",
                exception.getMessage());
    }

    @Test
    void inviteReplacesAnExpiredInvitation()
    {
        AccountInvitation first = service.invite("alice@example.org",
                RoleCatalog.STUDENT, ADMIN);

        now.set(START.plusDays(InvitationServiceImpl.VALIDITY_DAYS + 1));
        AccountInvitation second = service.invite("alice@example.org",
                RoleCatalog.PROFESSOR, ADMIN);

        assertNotEquals(first.token(), second.token());
        assertEquals(InvitationStatus.REVOKED,
                invitations.findByToken(first.token()).orElseThrow().status(now.get()));
        assertEquals(InvitationStatus.PENDING,
                invitations.findByToken(second.token()).orElseThrow().status(now.get()));
    }

    @Test
    void acceptCreatesAnAccountWithTheEmailAsUsernameAndTheInvitedRole()
    {
        AccountInvitation invitation = service.invite("alice@example.org",
                RoleCatalog.STUDENT, ADMIN);

        UserAccount account = service.accept(invitation.token(), " Alice Martin ",
                "secret123");

        assertEquals("alice@example.org", account.username());
        assertEquals("Alice Martin", account.displayName());
        assertTrue(account.active());
        assertEquals("hash:secret123", account.passwordHash());
        assertTrue(account.roles().stream()
                .anyMatch(role -> RoleCatalog.STUDENT.equals(role.code())));
        assertEquals(InvitationStatus.ACCEPTED,
                invitations.findByToken(invitation.token()).orElseThrow().status(now.get()));

        assertThrows(IllegalArgumentException.class,
                () -> service.accept(invitation.token(), "Alice Again", "secret123"));
    }

    @Test
    void acceptRejectsExpiredRevokedAndUnknownLinks()
    {
        AccountInvitation expired = service.invite("expired@example.org",
                RoleCatalog.STUDENT, ADMIN);
        AccountInvitation revoked = service.invite("revoked@example.org",
                RoleCatalog.STUDENT, ADMIN);
        service.revoke(revoked.id());

        now.set(START.plusDays(InvitationServiceImpl.VALIDITY_DAYS + 1));

        IllegalArgumentException expiredError = assertThrows(IllegalArgumentException.class,
                () -> service.accept(expired.token(), "Expired Person", "secret123"));
        assertEquals("This invitation has expired", expiredError.getMessage());

        IllegalArgumentException revokedError = assertThrows(IllegalArgumentException.class,
                () -> service.accept(revoked.token(), "Revoked Person", "secret123"));
        assertEquals("This invitation was revoked", revokedError.getMessage());

        IllegalArgumentException unknownError = assertThrows(IllegalArgumentException.class,
                () -> service.accept("not-a-token", "Unknown Person", "secret123"));
        assertEquals("This invitation link is not valid", unknownError.getMessage());
    }

    @Test
    void acceptValidatesTheDisplayNameAndThePassword()
    {
        AccountInvitation invitation = service.invite("alice@example.org",
                RoleCatalog.STUDENT, ADMIN);

        assertThrows(IllegalArgumentException.class,
                () -> service.accept(invitation.token(), " ", "secret123"));
        assertThrows(IllegalArgumentException.class,
                () -> service.accept(invitation.token(), "Alice", "short"));
        assertEquals(InvitationStatus.PENDING,
                invitations.findByToken(invitation.token()).orElseThrow().status(now.get()));
    }

    @Test
    void revokeStopsTheLinkAndRefusesAnAcceptedInvitation()
    {
        AccountInvitation revoked = service.invite("alice@example.org",
                RoleCatalog.STUDENT, ADMIN);
        service.revoke(revoked.id());

        assertEquals(InvitationStatus.REVOKED,
                invitations.findById(revoked.id()).orElseThrow().status(now.get()));
        assertThrows(IllegalArgumentException.class,
                () -> service.accept(revoked.token(), "Alice", "secret123"));

        AccountInvitation accepted = service.invite("bob@example.org",
                RoleCatalog.PROFESSOR, ADMIN);
        service.accept(accepted.token(), "Bob", "secret123");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.revoke(accepted.id()));
        assertEquals("An accepted invitation cannot be revoked", exception.getMessage());
    }

    @Test
    void revokeRejectsAnUnknownInvitation()
    {
        assertThrows(IllegalArgumentException.class, () -> service.revoke("missing"));
    }

    @Test
    void inviteStoresNormalRoleAndCustomModuleRole()
    {
        AccountInvitation invitation = service.invite(
                "prof@example.org",
                "PROFESSOR,ACADEMIC_EDITOR",
                ADMIN);

        assertEquals("PROFESSOR,ACADEMIC_EDITOR", invitation.roleCode());
    }

    @Test
    void inviteStoresAndAcceptsAReadOnlyModuleRole()
    {
        AccountInvitation invitation = service.invite(
                "reader@example.org", "academic_reader", ADMIN);

        UserAccount account = service.accept(invitation.token(), "Academic reader", "secret1");

        assertEquals("ACADEMIC_READER", invitation.roleCode());
        assertTrue(account.roles().stream()
                .anyMatch(role -> "ACADEMIC_READER".equals(role.code())));
    }

    /** Minimal in-memory invitation store with the same conditional transitions. */
    private static final class FakeInvitationRepository
            implements AccountInvitationRepository
    {
        private final Map<String, AccountInvitation> rows = new LinkedHashMap<>();

        @Override
        public Optional<AccountInvitation> findById(String id)
        {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public Optional<AccountInvitation> findByToken(String token)
        {
            return rows.values().stream()
                    .filter(row -> row.token().equals(token))
                    .findFirst();
        }

        @Override
        public Optional<AccountInvitation> findOpenByEmail(String email)
        {
            return rows.values().stream()
                    .filter(row -> row.email().equalsIgnoreCase(email))
                    .filter(row -> row.acceptedAt() == null && row.revokedAt() == null)
                    .max(Comparator.comparing(AccountInvitation::createdAt));
        }

        @Override
        public List<AccountInvitation> findAll()
        {
            List<AccountInvitation> all = new ArrayList<>(rows.values());
            all.sort(Comparator.comparing(AccountInvitation::createdAt).reversed());
            return all;
        }

        @Override
        public void save(AccountInvitation invitation)
        {
            rows.put(invitation.id(), invitation);
        }

        @Override
        public boolean markAccepted(String token, OffsetDateTime acceptedAt)
        {
            for (Map.Entry<String, AccountInvitation> entry : rows.entrySet())
            {
                AccountInvitation row = entry.getValue();

                if (row.token().equals(token) && row.status(acceptedAt) == InvitationStatus.PENDING)
                {
                    entry.setValue(row.accepted(acceptedAt));
                    return true;
                }
            }

            return false;
        }

        @Override
        public boolean revoke(String id, OffsetDateTime revokedAt)
        {
            AccountInvitation row = rows.get(id);

            if (row == null || row.acceptedAt() != null || row.revokedAt() != null)
            {
                return false;
            }

            rows.put(id, row.revoked(revokedAt));
            return true;
        }

                @Override
                public boolean delete(String id)
                {
                        return rows.remove(id) != null;
                }
    }
}
