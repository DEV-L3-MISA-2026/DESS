package com.dess.security.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

/**
 * Tests d'intégration du repository JPA de sécurité avec PostgreSQL réel via Testcontainers.
 *
 * <p>Ces tests s'exécutent uniquement quand Docker est disponible (disabledWithoutDocker = true).</p>
 */
@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class SecurityJpaRepositoryIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PostgresTestImage.NAME)
            .withDatabaseName("dess_test")
            .withUsername("dess")
            .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    private EntityManager entityManager;
    private JpaUserAccountRepository repository;

    @BeforeAll
    static void migrateAndStartJpa()
    {
        // Exécute toutes les migrations Flyway dont notre V20261129_1200__security_create_account.sql
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("filesystem:../db-migration/src/main/resources/db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url", POSTGRES.getJdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", POSTGRES.getUsername());
        properties.put("jakarta.persistence.jdbc.password", POSTGRES.getPassword());
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        entityManagerFactory = Persistence.createEntityManagerFactory("securityTestPU", properties);
    }

    @AfterAll
    static void closeJpa()
    {
        if (entityManagerFactory != null)
        {
            entityManagerFactory.close();
        }
    }

    @BeforeEach
    void open()
    {
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        repository = new JpaUserAccountRepository(entityManager);
    }

    @AfterEach
    void close()
    {
        if (entityManager != null)
        {
            if (entityManager.getTransaction().isActive())
            {
                entityManager.getTransaction().rollback();
            }
            entityManager.close();
        }
    }

    @Test
    void savesAndFindsUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-1", "it-admin", "IT Admin", "hash-secret", true, Set.of(RoleCatalog.admin()));

        repository.save(account);
        entityManager.flush();

        Optional<UserAccount> found = repository.findByUsername("it-admin");
        assertTrue(found.isPresent());
        assertEquals("usr-it-1", found.get().id());
        assertEquals("it-admin", found.get().username());
        assertEquals("IT Admin", found.get().displayName());
        assertTrue(found.get().active());
        assertTrue(found.get().roles().stream().anyMatch(r -> "ADMIN".equals(r.code())));
    }

    @Test
    void updatesExistingUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-2", "it-prof", "IT Prof", "hash-1", true, Set.of(RoleCatalog.professor()));
        repository.save(account);
        entityManager.flush();

        UserAccount updated = new UserAccount(
                "usr-it-2", "it-prof", "IT Prof Renamed", "hash-2", false, Set.of(RoleCatalog.admin()));
        repository.save(updated);
        entityManager.flush();

        Optional<UserAccount> found = repository.findByUsername("it-prof");
        assertTrue(found.isPresent());
        assertEquals("IT Prof Renamed", found.get().displayName());
        assertEquals("hash-2", found.get().passwordHash());
        assertFalse(found.get().active());
    }

    @Test
    void deletesUserAccount()
    {
        UserAccount account = new UserAccount(
                "usr-it-3", "it-delete", "To Delete", "hash", true, Set.of());
        repository.save(account);
        entityManager.flush();

        repository.delete("usr-it-3");
        entityManager.flush();

        assertTrue(repository.findByUsername("it-delete").isEmpty());
    }

    @Test
    void anAccountKeepsItsUnitScopeAndCanLoseIt()
    {
        repository.save(new UserAccount("usr-it-scope", "it-scope", "Faculty Editor", "hash",
                true, Set.of(RoleCatalog.forModule("people", true)), "fac-sci"));
        entityManager.flush();
        entityManager.clear();

        assertEquals("fac-sci", repository.findByUsername("it-scope").orElseThrow().scopeUnitId());

        repository.save(repository.findByUsername("it-scope").orElseThrow().withScope(null));
        entityManager.flush();
        entityManager.clear();

        assertNull(repository.findByUsername("it-scope").orElseThrow().scopeUnitId());
    }

    @Test
    void anInvitationKeepsItsUnitScope()
    {
        JpaAccountInvitationRepository invitations = new JpaAccountInvitationRepository(entityManager);
        java.time.OffsetDateTime now = java.time.OffsetDateTime.now();
        invitations.save(new com.dess.security.domain.AccountInvitation("inv-scope",
                "scope@example.org", "PEOPLE_EDITOR", "admin", "token-scope", now,
                now.plusDays(7), null, null, "fac-sci"));
        entityManager.flush();
        entityManager.clear();

        assertEquals("fac-sci", invitations.findByToken("token-scope").orElseThrow().scopeUnitId());
    }

    @Test
    void theDatabaseRefusesABlankUnitScope()
    {
        assertThrows(jakarta.persistence.PersistenceException.class, () -> entityManager
                .createNativeQuery("insert into security_account"
                        + " (id, username, display_name, password_hash, scope_unit_id)"
                        + " values ('usr-blank', 'blank', 'Blank', 'hash', '  ')")
                .executeUpdate());
    }

    @Test
    void anInvitationMayCarryAModuleRole()
    {
        insertInvitation("ACADEMIC_EDITOR");

        Object stored = entityManager.createNativeQuery(
                "select role_code from security_account_invitation where email = 'module@example.org'")
                .getSingleResult();
        assertEquals("ACADEMIC_EDITOR", stored);
    }

    @Test
    void theDatabaseRefusesAnInvitationWithAnInventedRole()
    {
        assertThrows(jakarta.persistence.PersistenceException.class,
                () -> insertInvitation("ACADEMIC_ADMIN"));
    }

    @Test
    void anAccountKeepsItsModuleRoleAndItsPermissions()
    {
        repository.save(new UserAccount("u-sched", "planner", "Planner",
                "hash", true, java.util.Set.of(RoleCatalog.byCode("SCHEDULING_EDITOR").orElseThrow())));
        entityManager.flush();
        entityManager.clear();

        UserAccount read = repository.findByUsername("planner").orElseThrow();
        assertEquals("u-sched", read.id());
        assertTrue(read.roles().stream().flatMap(role -> role.permissions().stream())
                .anyMatch(permission -> RoleCatalog.SCHEDULING_WRITE.equals(permission.code())));
    }

    private void insertInvitation(String roleCode)
    {
        entityManager.createNativeQuery("insert into security_account_invitation"
                        + " (id, email, role_code, invited_by, token, created_at, expires_at)"
                        + " values (:id, 'module@example.org', :role, 'admin', :token, now(),"
                        + " now() + interval '7 days')")
                .setParameter("id", java.util.UUID.randomUUID().toString())
                .setParameter("role", roleCode)
                .setParameter("token", java.util.UUID.randomUUID().toString().replace("-", ""))
                .executeUpdate();
    }

    @Test
    void theMigrationListsEveryAssignableRole() throws Exception
    {
        String sql = java.nio.file.Files.readString(java.nio.file.Path.of(
                "../db-migration/src/main/resources/db/migration/V20261219_1000__security_module_roles.sql"));
        for (String code : RoleCatalog.assignableCodes())
        {
            assertTrue(sql.contains("'" + code + "'"), code + " is missing from the check");
        }
    }
}
