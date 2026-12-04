package com.dess.security.infrastructure.persistence;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * Tests unitaires pour JpaUserAccountRepository avec un faux EntityManager simple en mémoire.
 */
class JpaUserAccountRepositoryTest
{
    private Map<String, SecurityAccountEntity> database;
    private EntityManager fakeEntityManager;
    private JpaUserAccountRepository repository;

    @BeforeEach
    void setUp()
    {
        database = new HashMap<>();

        // On crée un faux EntityManager simple avec Proxy Java standard (pas de bibliothèque externe)
        fakeEntityManager = (EntityManager) Proxy.newProxyInstance(
                EntityManager.class.getClassLoader(),
                new Class<?>[]{EntityManager.class},
                (proxy, method, args) ->
                {
                    String methodName = method.getName();

                    if ("find".equals(methodName))
                    {
                        String id = (String) args[1];
                        return database.get(id);
                    }
                    if ("persist".equals(methodName))
                    {
                        SecurityAccountEntity entity = (SecurityAccountEntity) args[0];
                        database.put(entity.getId(), entity);
                        return null;
                    }
                    if ("merge".equals(methodName))
                    {
                        SecurityAccountEntity entity = (SecurityAccountEntity) args[0];
                        database.put(entity.getId(), entity);
                        return entity;
                    }
                    if ("remove".equals(methodName))
                    {
                        SecurityAccountEntity entity = (SecurityAccountEntity) args[0];
                        database.remove(entity.getId());
                        return null;
                    }
                    if ("createQuery".equals(methodName))
                    {
                        String ql = (String) args[0];
                        return createFakeQuery(ql);
                    }
                    return null;
                }
        );

        repository = new JpaUserAccountRepository(fakeEntityManager);
    }

    @SuppressWarnings("unchecked")
    private TypedQuery<SecurityAccountEntity> createFakeQuery(String ql)
    {
        Map<String, Object> parameters = new HashMap<>();

        return (TypedQuery<SecurityAccountEntity>) Proxy.newProxyInstance(
                TypedQuery.class.getClassLoader(),
                new Class<?>[]{TypedQuery.class},
                (proxy, method, args) ->
                {
                    String methodName = method.getName();

                    if ("setParameter".equals(methodName))
                    {
                        parameters.put((String) args[0], args[1]);
                        return proxy;
                    }
                    if ("getResultStream".equals(methodName))
                    {
                        String username = (String) parameters.get("username");
                        return database.values().stream()
                                .filter(e -> username == null
                                        || e.getUsername().equalsIgnoreCase(username));
                    }
                    if ("getResultList".equals(methodName))
                    {
                        return new ArrayList<>(database.values());
                    }
                    return null;
                }
        );
    }

    @Test
    void saveAndFindByUsername()
    {
        UserAccount account = new UserAccount(
                "usr-admin", "admin", "Administrator", "hashed-pw", true, Set.of(RoleCatalog.admin()));

        repository.save(account);

        Optional<UserAccount> found = repository.findByUsername("admin");
        assertTrue(found.isPresent());
        assertEquals("usr-admin", found.get().id());
        assertEquals("admin", found.get().username());
        assertEquals("Administrator", found.get().displayName());
        assertEquals("hashed-pw", found.get().passwordHash());
        assertTrue(found.get().active());
        assertTrue(found.get().roles().stream().anyMatch(r -> "ADMIN".equals(r.code())));
    }

    @Test
    void findByUsernameIsCaseInsensitive()
    {
        UserAccount account = new UserAccount(
                "usr-prof", "Professor", "Prof Name", "hashed-pw", true, Set.of(RoleCatalog.professor()));

        repository.save(account);

        assertTrue(repository.findByUsername("professor").isPresent());
        assertTrue(repository.findByUsername("PROFESSOR").isPresent());
        assertTrue(repository.findByUsername("Professor").isPresent());
    }

    @Test
    void findByUsernameReturnsEmptyWhenNotFound()
    {
        assertTrue(repository.findByUsername("unknown").isEmpty());
        assertTrue(repository.findByUsername(null).isEmpty());
        assertTrue(repository.findByUsername("   ").isEmpty());
    }

    @Test
    void findAllReturnsAllAccounts()
    {
        repository.save(new UserAccount("u1", "alice", "Alice", "h1", true, Set.of()));
        repository.save(new UserAccount("u2", "bob", "Bob", "h2", true, Set.of()));

        List<UserAccount> accounts = repository.findAll();
        assertEquals(2, accounts.size());
    }

    @Test
    void updateExistingAccount()
    {
        UserAccount account = new UserAccount(
                "u1", "alice", "Alice", "old-hash", true, Set.of());
        repository.save(account);

        UserAccount updated = new UserAccount(
                "u1", "alice", "Alice New", "new-hash", false, Set.of(RoleCatalog.admin()));
        repository.save(updated);

        Optional<UserAccount> found = repository.findByUsername("alice");
        assertTrue(found.isPresent());
        assertEquals("Alice New", found.get().displayName());
        assertEquals("new-hash", found.get().passwordHash());
        assertFalse(found.get().active());
        assertTrue(found.get().roles().stream().anyMatch(r -> "ADMIN".equals(r.code())));
    }

    @Test
    void deleteRemovesAccount()
    {
        UserAccount account = new UserAccount(
                "u1", "alice", "Alice", "h1", true, Set.of());
        repository.save(account);
        assertTrue(repository.findByUsername("alice").isPresent());

        repository.delete("u1");
        assertTrue(repository.findByUsername("alice").isEmpty());
    }

    @Test
    void deleteNullDoesNothing()
    {
        repository.delete(null);
        // Ne doit pas lever d'exception
    }

    @Test
    void saveNullDoesNothing()
    {
        repository.save(null);
        // Ne doit pas lever d'exception
    }
}
