package com.dess.security.infrastructure.persistence;

import java.util.Set;
import java.util.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.Startup;
import jakarta.inject.Inject;

import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;
import com.dess.security.infrastructure.password.Pbkdf2PasswordEncoder;

/**
 * Creates the first accounts from the environment when the account table is empty.
 *
 * <p>Accounts are stored in {@code security_account} now, so the seeding that the
 * in-memory repository used to do on every start has to happen once against the
 * database. Without it a fresh schema has no account and nobody can sign in. The
 * accounts are created only when the table is empty, so changing the environment
 * later never overwrites an account that is already stored, and a password changed
 * from the security page survives a restart.</p>
 *
 * <p>The store stores each account in its own transaction, so the emptiness check
 * and the inserts are not one atomic step. That is enough here: seeding only runs
 * once, at startup, before any request is served.</p>
 *
 * <p>No default password ships in the code. When neither
 * {@code DESS_ADMIN_PASSWORD} nor {@code DESS_PROFESSOR_PASSWORD} is set, the
 * application starts without accounts and the login page explains how to create
 * them.</p>
 */
@ApplicationScoped
public class AccountBootstrap
{
    static final String ADMIN_PASSWORD_ENV = "DESS_ADMIN_PASSWORD";
    static final String PROFESSOR_PASSWORD_ENV = "DESS_PROFESSOR_PASSWORD";

    private static final Logger LOGGER = Logger.getLogger(AccountBootstrap.class.getName());

    private final UserAccountRepository accounts;
    private final PasswordEncoder encoder;

    /**
     * Creates the bootstrap used by the container.
     * @param accounts the account store that receives the first accounts
     */
    @Inject
    public AccountBootstrap(UserAccountRepository accounts)
    {
        this(accounts, new Pbkdf2PasswordEncoder());
    }

    /**
     * Creates the bootstrap with an explicit encoder. Tests use this constructor.
     * @param accounts the account store that receives the first accounts
     * @param encoder password encoder
     */
    AccountBootstrap(UserAccountRepository accounts, PasswordEncoder encoder)
    {
        this.accounts = accounts;
        this.encoder = encoder;
    }

    /**
     * Seeds the store from the environment when the application starts.
     * @param event startup event published by the container
     */
    public void onStart(@Observes Startup event)
    {
        seed(System.getenv(ADMIN_PASSWORD_ENV), System.getenv(PROFESSOR_PASSWORD_ENV));
    }

    /**
     * Stores the administrator and professor accounts when the store is empty.
     * @param adminPassword administrator password, or {@code null} to skip the account
     * @param professorPassword professor password, or {@code null} to skip the account
     */
    void seed(String adminPassword, String professorPassword)
    {
        if (!accounts.findAll().isEmpty())
        {
            return;
        }

        if (adminPassword != null && !adminPassword.isBlank())
        {
            accounts.save(new UserAccount("usr-admin", "admin", "System Administrator",
                    encoder.encode(adminPassword), true, Set.of(RoleCatalog.admin())));
        }

        if (professorPassword != null && !professorPassword.isBlank())
        {
            accounts.save(new UserAccount("usr-prof", "professor", "Principal Professor",
                    encoder.encode(professorPassword), true, Set.of(RoleCatalog.professor())));
        }

        if (accounts.findAll().isEmpty())
        {
            LOGGER.warning("No user accounts were seeded. Set " + ADMIN_PASSWORD_ENV
                    + " and/or " + PROFESSOR_PASSWORD_ENV
                    + " before starting the application to create the initial accounts.");
        }
    }
}
