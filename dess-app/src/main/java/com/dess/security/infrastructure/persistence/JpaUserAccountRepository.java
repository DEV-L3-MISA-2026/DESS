package com.dess.security.infrastructure.persistence;

import com.dess.security.domain.Permission;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.domain.UserAccountRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @brief Repository JPA qui sauvegarde les comptes dans PostgreSQL.
 *
 */
@ApplicationScoped
public class JpaUserAccountRepository implements UserAccountRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaUserAccountRepository()
    {
    }

    public JpaUserAccountRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<UserAccount> findByUsername(String username)
    {
        if (username == null || username.isBlank())
        {
            return Optional.empty();
        }

        TypedQuery<SecurityAccountEntity> query = entityManager.createQuery(
                "SELECT a FROM SecurityAccountEntity a WHERE lower(a.username) = :username",
                SecurityAccountEntity.class);

        query.setParameter("username", username.trim().toLowerCase(Locale.ROOT));

        return query.getResultStream()
                .findFirst()
                .map(this::toUserAccount);
    }

    @Override
    public List<UserAccount> findAll()
    {
        TypedQuery<SecurityAccountEntity> query = entityManager.createQuery(
                "SELECT a FROM SecurityAccountEntity a ORDER BY a.username",
                SecurityAccountEntity.class);

        return query.getResultStream()
                .map(this::toUserAccount)
                .toList();
    }

    @Override
    @Transactional
    public void save(UserAccount account)
    {
        if (account == null)
        {
            return;
        }

        SecurityAccountEntity existing = entityManager.find(SecurityAccountEntity.class, account.id());

        if (existing == null)
        {
            entityManager.persist(toEntity(account));
        }
        else
        {
            existing.setDisplayName(account.displayName());
            existing.setPasswordHash(account.passwordHash());
            existing.setActive(account.active());
            existing.setRoles(rolesToString(account.roles()));
            existing.setScopeUnitId(account.scopeUnitId());
            entityManager.merge(existing);
        }
    }

    @Override
    @Transactional
    public void delete(String id)
    {
        if (id == null)
        {
            return;
        }

        SecurityAccountEntity entity = entityManager.find(SecurityAccountEntity.class, id);

        if (entity != null)
        {
            entityManager.remove(entity);
        }
    }

    // -------------------------------------------------------------------------
    // Conversion entité ↔ domaine
    // -------------------------------------------------------------------------

    /**
     * Convertit une entité JPA (table) en objet domaine (métier).
     *
     * @param entity ligne lue depuis la base
     * @return objet UserAccount utilisé par les services
     */
    private UserAccount toUserAccount(SecurityAccountEntity entity)
    {
        Set<Role> roles = rolesFromString(entity.getRoles());

        return new UserAccount(
                entity.getId(),
                entity.getUsername(),
                entity.getDisplayName(),
                entity.getPasswordHash(),
                entity.isActive(),
                roles,
                entity.getScopeUnitId()
        );
    }

    /**
     * Convertit un objet domaine en entité JPA pour la sauvegarde.
     *
     * @param account compte métier
     * @return entité prête à être persistée
     */
    private SecurityAccountEntity toEntity(UserAccount account)
    {
        return new SecurityAccountEntity(
                account.id(),
                account.username(),
                account.displayName(),
                account.passwordHash(),
                account.active(),
                rolesToString(account.roles()),
                account.scopeUnitId()
        );
    }

    /**
     * Convertit les rôles en chaîne séparée par virgules : "ADMIN,PROFESSOR".
     *
     * @param roles ensemble de rôles
     * @return chaîne de codes de rôles
     */
    private String rolesToString(Set<Role> roles)
    {
        if (roles == null || roles.isEmpty())
        {
            return "";
        }

        return roles.stream()
                .map(Role::code)
                .sorted()
                .collect(Collectors.joining(","));
    }

    /**
     * Convertit une chaîne "ADMIN,PROFESSOR" en ensemble de rôles.
     *
     * <p>On utilise RoleCatalog pour retrouver les permissions de chaque rôle.</p>
     *
     * @param rolesString chaîne stockée en base
     * @return ensemble de rôles avec leurs permissions
     */
    private Set<Role> rolesFromString(String rolesString)
    {
        if (rolesString == null || rolesString.isBlank())
        {
            return Set.of();
        }

        return Arrays.stream(rolesString.split(","))
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                // Un rôle inconnu garde son code mais n'accorde aucune permission.
                // Cela évite de faire échouer la connexion sur une ancienne ligne.
                .map(code -> RoleCatalog.byCode(code)
                        .orElseGet(() -> new Role(code, code, Set.of())))
                .collect(Collectors.toSet());
    }
}
