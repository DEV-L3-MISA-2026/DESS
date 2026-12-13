package com.dess.security.infrastructure.persistence;

import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory account repository used as a test double.
 *
 * <p>The application stores accounts in {@code security_account} through
 * {@code JpaUserAccountRepository}. This class is an unselected CDI alternative, so
 * unit tests use it as a fast store with no database.</p>
 */
@Alternative
@ApplicationScoped
public class InMemoryUserAccountRepository implements UserAccountRepository {
    private final Map<String, UserAccount> usersByUsername =
        new ConcurrentHashMap<>();

    /**
     * Creates the repository with explicit passwords. Tests use this constructor; the
     * environment is read only by the no-argument constructor.
     *
     * @param encoder password encoder
     * @param adminPassword administrator password, or {@code null} to skip the account
     * @param professorPassword professor password, or {@code null} to skip the account
     */
    public InMemoryUserAccountRepository(
        PasswordEncoder encoder,
        String adminPassword,
        String professorPassword
    ) {
        if (adminPassword != null && !adminPassword.isBlank()) {
            save(
                new UserAccount(
                    "usr-admin",
                    "admin",
                    "System Administrator",
                    encoder.encode(adminPassword),
                    true,
                    Set.of(RoleCatalog.admin())
                )
            );
        }

        if (professorPassword != null && !professorPassword.isBlank()) {
            save(
                new UserAccount(
                    "usr-prof",
                    "professor",
                    "Principal Professor",
                    encoder.encode(professorPassword),
                    true,
                    Set.of(RoleCatalog.professor())
                )
            );
        }
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return Optional.ofNullable(username)
            .map(this::normalize)
            .map(usersByUsername::get);
    }

    @Override
    public List<UserAccount> findAll() {
        return usersByUsername
            .values()
            .stream()
            .sorted(Comparator.comparing(UserAccount::username))
            .toList();
    }

    @Override
    public void save(UserAccount account) {
        if (account == null || account.username() == null) {
            return;
        }
        usersByUsername.put(normalize(account.username()), account);
    }

    @Override
    public void delete(String id) {
        usersByUsername.values().removeIf(account -> account.id().equals(id));
    }

    private String normalize(String username) {
        return username.trim().toLowerCase();
    }
}
