package com.dess.security.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.dess.security.domain.AccountInvitation;
import com.dess.security.domain.AccountInvitationRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

/**
 * JPA adapter for email invitations.
 *
 * <p>The conditional updates in {@link #markAccepted} and {@link #revoke} make the
 * transition safe when two requests try to use the same link: only one update
 * changes a row, and the other caller sees {@code false}.</p>
 */
@ApplicationScoped
public class JpaAccountInvitationRepository implements AccountInvitationRepository
{
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaAccountInvitationRepository()
    {
    }

    /**
     * Creates the adapter with an explicit entity manager. Tests use this constructor.
     *
     * @param entityManager entity manager
     */
    public JpaAccountInvitationRepository(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<AccountInvitation> findById(String id)
    {
        if (id == null || id.isBlank())
        {
            return Optional.empty();
        }

        return Optional.ofNullable(entityManager.find(SecurityAccountInvitationEntity.class, id))
                .map(this::toDomain);
    }

    @Override
    public Optional<AccountInvitation> findByToken(String token)
    {
        if (token == null || token.isBlank())
        {
            return Optional.empty();
        }

        TypedQuery<SecurityAccountInvitationEntity> query = entityManager.createQuery(
                "SELECT i FROM SecurityAccountInvitationEntity i WHERE i.token = :token",
                SecurityAccountInvitationEntity.class);
        query.setParameter("token", token.trim());

        return query.getResultStream().findFirst().map(this::toDomain);
    }

    @Override
    public Optional<AccountInvitation> findOpenByEmail(String email)
    {
        if (email == null || email.isBlank())
        {
            return Optional.empty();
        }

        TypedQuery<SecurityAccountInvitationEntity> query = entityManager.createQuery(
                "SELECT i FROM SecurityAccountInvitationEntity i"
                        + " WHERE lower(i.email) = :email"
                        + " AND i.acceptedAt IS NULL AND i.revokedAt IS NULL"
                        + " ORDER BY i.createdAt DESC",
                SecurityAccountInvitationEntity.class);
        query.setParameter("email", email.trim().toLowerCase(Locale.ROOT));

        return query.getResultStream().findFirst().map(this::toDomain);
    }

    @Override
    public List<AccountInvitation> findAll()
    {
        TypedQuery<SecurityAccountInvitationEntity> query = entityManager.createQuery(
                "SELECT i FROM SecurityAccountInvitationEntity i ORDER BY i.createdAt DESC",
                SecurityAccountInvitationEntity.class);

        return query.getResultStream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public void save(AccountInvitation invitation)
    {
        if (invitation == null)
        {
            return;
        }

        SecurityAccountInvitationEntity existing =
                entityManager.find(SecurityAccountInvitationEntity.class, invitation.id());

        if (existing == null)
        {
            entityManager.persist(new SecurityAccountInvitationEntity(
                    invitation.id(), invitation.email(), invitation.roleCode(),
                    invitation.invitedBy(), invitation.token(), invitation.createdAt(),
                    invitation.expiresAt(), invitation.acceptedAt(), invitation.revokedAt()));
        }
        else
        {
            entityManager.merge(new SecurityAccountInvitationEntity(
                    invitation.id(), invitation.email(), invitation.roleCode(),
                    invitation.invitedBy(), invitation.token(), invitation.createdAt(),
                    invitation.expiresAt(), invitation.acceptedAt(), invitation.revokedAt()));
        }
    }

    @Override
    @Transactional
    public boolean markAccepted(String token, OffsetDateTime acceptedAt)
    {
        if (token == null || token.isBlank() || acceptedAt == null)
        {
            return false;
        }

        int updated = entityManager.createQuery(
                        "UPDATE SecurityAccountInvitationEntity i"
                                + " SET i.acceptedAt = :acceptedAt"
                                + " WHERE i.token = :token"
                                + " AND i.acceptedAt IS NULL AND i.revokedAt IS NULL"
                                + " AND i.expiresAt > :acceptedAt")
                .setParameter("acceptedAt", acceptedAt)
                .setParameter("token", token.trim())
                .executeUpdate();

        return updated == 1;
    }

    @Override
    @Transactional
    public boolean delete(String id)
    {
        if (id == null || id.isBlank())
        {
            return false;
        }

        SecurityAccountInvitationEntity invitation =
                entityManager.find(SecurityAccountInvitationEntity.class, id);

        if (invitation == null)
        {
            return false;
        }

        entityManager.remove(invitation);
        return true;
    }
    
    @Override
    @Transactional
    public boolean revoke(String id, OffsetDateTime revokedAt)
    {
        if (id == null || id.isBlank() || revokedAt == null)
        {
            return false;
        }

        int updated = entityManager.createQuery(
                        "UPDATE SecurityAccountInvitationEntity i"
                                + " SET i.revokedAt = :revokedAt"
                                + " WHERE i.id = :id"
                                + " AND i.acceptedAt IS NULL AND i.revokedAt IS NULL")
                .setParameter("revokedAt", revokedAt)
                .setParameter("id", id)
                .executeUpdate();

        return updated == 1;
    }

    private AccountInvitation toDomain(SecurityAccountInvitationEntity entity)
    {
        return new AccountInvitation(entity.getId(), entity.getEmail(), entity.getRoleCode(),
                entity.getInvitedBy(), entity.getToken(), entity.getCreatedAt(),
                entity.getExpiresAt(), entity.getAcceptedAt(), entity.getRevokedAt());
    }
}
