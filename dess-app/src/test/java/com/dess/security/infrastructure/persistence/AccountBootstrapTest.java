package com.dess.security.infrastructure.persistence;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.infrastructure.password.Pbkdf2PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the first-start account seeding.
 */
class AccountBootstrapTest
{
    private InMemoryUserAccountRepository accounts;
    private AccountBootstrap bootstrap;

    @BeforeEach
    void setUp()
    {
        accounts = new InMemoryUserAccountRepository(new Pbkdf2PasswordEncoder(), null, null);
        bootstrap = new AccountBootstrap(accounts, new Pbkdf2PasswordEncoder());
    }

    @Test
    void seedsTheAdministratorAndTheProfessorOnAnEmptyStore()
    {
        bootstrap.seed("admin-pass", "professor-pass");

        List<UserAccount> stored = accounts.findAll();
        assertEquals(2, stored.size());

        UserAccount admin = accounts.findByUsername("admin").orElseThrow();
        assertEquals("System Administrator", admin.displayName());
        assertTrue(admin.active());
        assertTrue(admin.roles().stream()
                .anyMatch(role -> RoleCatalog.ADMIN.equals(role.code())));
        assertNotEquals("admin-pass", admin.passwordHash());
        assertTrue(new Pbkdf2PasswordEncoder().matches("admin-pass", admin.passwordHash()));

        UserAccount professor = accounts.findByUsername("professor").orElseThrow();
        assertTrue(professor.roles().stream()
                .anyMatch(role -> RoleCatalog.PROFESSOR.equals(role.code())));
        assertTrue(new Pbkdf2PasswordEncoder().matches("professor-pass",
                professor.passwordHash()));
    }

    @Test
    void keepsAnExistingAccountAndItsPassword()
    {
        bootstrap.seed("first-pass", null);
        String storedHash = accounts.findByUsername("admin").orElseThrow().passwordHash();

        bootstrap.seed("second-pass", "professor-pass");

        UserAccount admin = accounts.findByUsername("admin").orElseThrow();
        assertEquals(storedHash, admin.passwordHash(),
                "a restart must not reset a stored password");
        assertTrue(accounts.findByUsername("professor").isEmpty(),
                "the store is seeded once, on the empty state");
    }

    @Test
    void startsWithoutAccountsWhenTheEnvironmentIsEmpty()
    {
        bootstrap.seed(null, null);

        assertTrue(accounts.findAll().isEmpty());
    }

    @Test
    void skipsBlankPasswords()
    {
        bootstrap.seed("   ", "professor-pass");

        assertTrue(accounts.findByUsername("admin").isEmpty());
        assertTrue(accounts.findByUsername("professor").isPresent());
    }
}
