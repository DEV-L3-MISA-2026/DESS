package com.dess.security.application.impl;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.security.application.LastAdministratorException;
import com.dess.security.application.ScopedAccountManagementException;
import com.dess.security.application.UserManagementService;
import com.dess.security.application.spi.PasswordEncoder;
import com.dess.security.domain.PasswordPolicy;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Creates and manages accounts.
 *
 * <p>The service keeps usernames unique, hashes every password through the encoder and
 * never returns a plain password.</p>
 */
@ApplicationScoped
public class UserManagementServiceImpl implements UserManagementService
{
    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final PeopleService peopleService;

    public UserManagementServiceImpl(UserAccountRepository repository,
                                     PasswordEncoder passwordEncoder)
    {
        this(repository, passwordEncoder, null);
    }

    @Inject
    public UserManagementServiceImpl(UserAccountRepository repository,
                                     PasswordEncoder passwordEncoder,
                                     PeopleService peopleService)
    {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.peopleService = peopleService;
    }

    @Override
    public List<UserAccount> findAll()
    {
        return repository.findAll();
    }

    @Override
    public Optional<UserAccount> findById(String id)
    {
        if (id == null)
        {
            return Optional.empty();
        }

        return repository.findAll().stream()
                .filter(account -> id.equals(account.id()))
                .findFirst();
    }

    @Override
    public Optional<UserAccount> findByUsername(String username)
    {
        return repository.findByUsername(username);
    }

    @Override
    public UserAccount create(String username, String rawPassword, String displayName,
                              Set<String> roleCodes)
    {
        String normalizedUsername = requireText(username, "A username is required");
        String normalizedName = requireText(displayName, "A display name is required");
        PasswordPolicy.requireValid(rawPassword);

        if (repository.findByUsername(normalizedUsername).isPresent())
        {
            throw new IllegalArgumentException("This username is already in use");
        }

        Set<Role> roles = resolveRoles(roleCodes);
        // The identifier column is 36 characters, so it holds a bare UUID.
        UserAccount account = new UserAccount(
                UUID.randomUUID().toString(),
                normalizedUsername,
                normalizedName,
                passwordEncoder.encode(rawPassword),
                true,
                roles);

        repository.save(account);
        synchronizePeopleProfile(account);
        return account;
    }

    @Override
    public UserAccount updateProfile(String id, String displayName)
    {
        UserAccount account = requireAccount(id);
        UserAccount updated = new UserAccount(account.id(), account.username(),
                requireText(displayName, "A display name is required"),
                account.passwordHash(), account.active(), account.roles(),
                account.scopeUnitId());
        repository.save(updated);
        return updated;
    }

    @Override
    public UserAccount assignRoles(String id, Set<String> roleCodes)
    {
        UserAccount account = requireAccount(id);
        Set<Role> roles = resolveRoles(roleCodes);
        boolean staysAdmin = roles.stream().anyMatch(role -> RoleCatalog.ADMIN.equals(role.code()));
        if (!staysAdmin)
        {
            requireAnotherActiveAdmin(account);
        }
        if (account.scoped() && UserAccount.grantsAccountManagement(roles))
        {
            throw new ScopedAccountManagementException();
        }
        UserAccount updated = new UserAccount(account.id(), account.username(),
                account.displayName(), account.passwordHash(), account.active(), roles,
                account.scopeUnitId());
        repository.save(updated);
        return updated;
    }

    @Override
    public UserAccount assignScope(String id, String scopeUnitId)
    {
        UserAccount account = requireAccount(id);
        UserAccount updated = account.withScope(scopeUnitId);
        if (updated.scoped() && UserAccount.grantsAccountManagement(account.roles()))
        {
            throw new ScopedAccountManagementException();
        }
        repository.save(updated);
        return updated;
    }

    @Override
    public void changePassword(String id, String rawPassword)
    {
        UserAccount account = requireAccount(id);
        PasswordPolicy.requireValid(rawPassword);

        repository.save(new UserAccount(account.id(), account.username(),
                account.displayName(), passwordEncoder.encode(rawPassword),
                account.active(), account.roles(), account.scopeUnitId()));
    }

    @Override
    public void changeOwnPassword(String id, String currentPassword, String newPassword)
    {
        UserAccount account = requireAccount(id);
        requireText(currentPassword, "Current password is required");
        PasswordPolicy.requireValid(newPassword);

        if (!passwordEncoder.matches(currentPassword, account.passwordHash()))
        {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        repository.save(new UserAccount(account.id(), account.username(),
                account.displayName(), passwordEncoder.encode(newPassword),
                account.active(), account.roles(), account.scopeUnitId()));
    }

    @Override
    public void setActive(String id, boolean active)
    {
        UserAccount account = requireAccount(id);
        if (!active)
        {
            requireAnotherActiveAdmin(account);
        }
        repository.save(new UserAccount(account.id(), account.username(),
                account.displayName(), account.passwordHash(), active, account.roles(),
                account.scopeUnitId()));
    }

    /**
     * @brief Refuses to take the last active administrator away.
     *
     * @param account the account about to lose its administrator role or be deactivated
     * @throws LastAdministratorException when no other active administrator exists
     */
    private void requireAnotherActiveAdmin(UserAccount account)
    {
        if (!account.active() || !isAdmin(account))
        {
            return;
        }
        boolean another = repository.findAll().stream()
                .anyMatch(other -> !other.id().equals(account.id()) && other.active()
                        && isAdmin(other));
        if (!another)
        {
            throw new LastAdministratorException();
        }
    }

    private static boolean isAdmin(UserAccount account)
    {
        return account.roles().stream().anyMatch(role -> RoleCatalog.ADMIN.equals(role.code()));
    }

    @Override
    public void delete(String id)
    {
        requireAccount(id);
        repository.delete(id);
    }

    private UserAccount requireAccount(String id)
    {
        return findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private static Set<Role> resolveRoles(Set<String> roleCodes)
    {
        if (roleCodes == null || roleCodes.isEmpty())
        {
            throw new IllegalArgumentException("Select at least one role");
        }

        // A main role (STUDENT, PROFESSOR or ADMIN) plus optional supplementary
        // module roles carrying per-module permissions. RoleCatalog.byCode
        // resolves both kinds of code.
        return roleCodes.stream()
                .map(code -> RoleCatalog.byCode(code)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Unknown role: " + code)))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static String requireText(String value, String message)
    {
        if (value == null || value.trim().isBlank())
        {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private void synchronizePeopleProfile(UserAccount account)
    {
        if (peopleService == null)
        {
            return;
        }

        String email = account.username().trim().toLowerCase(Locale.ROOT);
        if (peopleService.findByEmail(email).isPresent())
        {
            return;
        }

        String[] names = account.displayName().trim().split("\\s+", 2);
        String firstName = names[0];
        String lastName = names.length == 2 ? names[1] : names[0];
        firstName = limitName(firstName, 100);
        lastName = limitName(lastName, 100);

        boolean student = account.roles().stream()
                .anyMatch(role -> RoleCatalog.STUDENT.equals(role.code()));
        boolean professor = account.roles().stream()
                .anyMatch(role -> RoleCatalog.PROFESSOR.equals(role.code()));

        try
        {
            if (professor)
            {
                peopleService.createTeacher(new CreateTeacherCommand(
                        email, lastName, firstName, "À définir"));
            }
            else if (student)
            {
                String registrationNumber = "SEC-" + UUID.randomUUID().toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase(Locale.ROOT);
                peopleService.createStudent(new CreateStudentCommand(
                        email, lastName, firstName, registrationNumber));
            }
        }
        catch (RuntimeException ignored)
        {
            // Account creation remains successful. An administrator can repair or complete
            // the People record later from the People page.
        }
    }

    private static String limitName(String value, int maximum)
    {
        String trimmed = value.trim();
        return trimmed.length() <= maximum ? trimmed : trimmed.substring(0, maximum).trim();
    }
}
