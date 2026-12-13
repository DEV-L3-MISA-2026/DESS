package com.dess.security.application.impl;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.LoginResult;
import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Locale;
import java.util.Optional;

/**
 * Checks a username and password against the account repository.
 *
 * <p>A failed login never reveals whether the username exists: unknown, inactive and
 * wrong-password accounts all return an empty result.</p>
 *
 * <p>The throttle lives here, not in the page and API callers, so both entry points
 * apply the same lockout rule.</p>
 */
@ApplicationScoped
public class AuthenticationServiceImpl implements AuthenticationService
{
    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final LoginThrottle loginThrottle;

    @Inject
    public AuthenticationServiceImpl(UserAccountRepository repository,
                                     PasswordEncoder passwordEncoder,
                                     LoginThrottle loginThrottle)
    {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.loginThrottle = loginThrottle;
    }

    @Override
    public Optional<UserAccount> authenticate(String username, String rawPassword)
    {
        if (username == null || rawPassword == null || repository == null)
        {
            return Optional.empty();
        }

        return repository.findByUsername(username)
                .filter(UserAccount::active)
                .filter(account -> passwordEncoder.matches(rawPassword, account.passwordHash()));
    }

    @Override
    public LoginResult login(String username, String rawPassword, String clientAddress)
    {
        if (username == null || username.isBlank()
                || rawPassword == null || rawPassword.isBlank())
        {
            return LoginResult.missing();
        }

        String key = throttleKey(username, clientAddress);

        if (loginThrottle.isBlocked(key))
        {
            return LoginResult.blocked();
        }

        Optional<UserAccount> account = authenticate(username.trim(), rawPassword);

        if (account.isEmpty())
        {
            loginThrottle.recordFailure(key);

            return LoginResult.invalid();
        }

        loginThrottle.recordSuccess(key);

        return LoginResult.success(account.get());
    }

    private static String throttleKey(String username, String clientAddress)
    {
        String name = username.trim().toLowerCase(Locale.ROOT);
        String address = clientAddress == null ? "" : clientAddress;

        return name + "|" + address;
    }
}
