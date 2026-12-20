package com.dess.security.application;

import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.security.application.impl.UserManagementServiceImpl;
import com.dess.security.domain.Role;
import com.dess.security.domain.RoleCatalog;
import com.dess.security.domain.UserAccount;
import com.dess.security.infrastructure.password.Pbkdf2PasswordEncoder;
import com.dess.security.infrastructure.persistence.InMemoryUserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for account management.
 */
class UserManagementServiceImplTest
{
    private InMemoryUserAccountRepository repository;
    private UserManagementService service;

    @BeforeEach
    void setUp()
    {
        Pbkdf2PasswordEncoder encoder = new Pbkdf2PasswordEncoder();
        repository = new InMemoryUserAccountRepository(encoder, null, null);
        service = new UserManagementServiceImpl(repository, encoder);
    }

    @Test
    void createsAnAccountWithAHashedPassword()
    {
        UserAccount account = service.create("secretary", "initial-pass", "Department Secretary",
                Set.of(RoleCatalog.PROFESSOR));

        assertEquals("secretary", account.username());
        assertTrue(account.active());
        assertNotEquals("initial-pass", account.passwordHash());
        assertTrue(account.passwordHash().startsWith("pbkdf2-sha256$"));
        assertTrue(account.roles().stream()
                .anyMatch(role -> RoleCatalog.PROFESSOR.equals(role.code())));
    }

    @Test
    void createsAnAdministratorAProfessorAndAStudent()
    {
        UserAccount admin = service.create("admin-two", "admin-pass", "Second Administrator",
                Set.of(RoleCatalog.ADMIN));
        UserAccount professor = service.create("professor-two", "prof-pass", "Second Professor",
                Set.of(RoleCatalog.PROFESSOR));
        UserAccount student = service.create("student-one", "student-pass", "First Student",
                Set.of(RoleCatalog.STUDENT));

        assertTrue(admin.roles().stream()
                .anyMatch(role -> RoleCatalog.ADMIN.equals(role.code())));
        assertTrue(professor.roles().stream()
                .anyMatch(role -> RoleCatalog.PROFESSOR.equals(role.code())));
        assertTrue(student.roles().stream()
                .anyMatch(role -> RoleCatalog.STUDENT.equals(role.code())));

        assertEquals(3, service.findAll().size());
    }

    @Test
    void theGeneratedIdFitsTheDatabaseColumn()
    {
        UserAccount account = service.create("id-check", "secret123", "Id Check",
                Set.of(RoleCatalog.STUDENT));

        assertEquals(36, account.id().length(),
                "security_account.id is VARCHAR(36)");
    }

    @Test
    void refusesValuesPastTheAccountColumnLimits()
    {
        IllegalArgumentException longUsername = assertThrows(IllegalArgumentException.class,
                () -> service.create("u".repeat(101), "secret123", "Long Username",
                        Set.of(RoleCatalog.STUDENT)));
        assertEquals("A username must be 100 characters or fewer",
                longUsername.getMessage());

        IllegalArgumentException longDisplayName = assertThrows(IllegalArgumentException.class,
                () -> service.create("long-display-name", "secret123", "N".repeat(256),
                        Set.of(RoleCatalog.STUDENT)));
        assertEquals("A display name must be 255 characters or fewer",
                longDisplayName.getMessage());
    }

    @Test
    void refusesAPasswordShorterThanThePolicy()
    {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.create("short-pass-user", "12345", "Short Password",
                        Set.of(RoleCatalog.STUDENT)));

        assertEquals("A password must be at least 6 characters", exception.getMessage());
    }

    @Test
    void refusessDuplicateUsernames()
    {
        service.create("secretary", "initial-pass", "Department Secretary",
                Set.of(RoleCatalog.PROFESSOR));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                "SECRETARY", "another-pass", "Another Person", Set.of(RoleCatalog.PROFESSOR)));
    }

    @Test
    void refusesUnknownRolesAndBlankInput()
    {
        assertThrows(IllegalArgumentException.class, () -> service.create(
                "user", "pass", "User", Set.of("UNKNOWN")));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                " ", "pass", "User", Set.of(RoleCatalog.PROFESSOR)));
    }

    @Test
    void changesPasswordAndDeactivatesTheAccount()
    {
        UserAccount account = service.create("user", "first-pass", "User",
                Set.of(RoleCatalog.PROFESSOR));

        service.changePassword(account.id(), "second-pass");
        UserAccount updated = service.findById(account.id()).orElseThrow();

        assertNotEquals(account.passwordHash(), updated.passwordHash());

        service.setActive(account.id(), false);
        assertFalse(service.findById(account.id()).orElseThrow().active());
    }

    @Test
    void listsAccountsSortedByUsername()
    {
        service.create("zoe", "pass123", "Zoe", Set.of(RoleCatalog.PROFESSOR));
        service.create("alice", "pass123", "Alice", Set.of(RoleCatalog.PROFESSOR));

        assertEquals("alice", service.findAll().get(0).username());
        assertEquals("zoe", service.findAll().get(1).username());
    }

    @Test
    void changeOwnPasswordSucceedsWithCorrectCurrentPassword()
    {
        UserAccount account = service.create("user-change", "old-pass123", "User",
                Set.of(RoleCatalog.PROFESSOR));

        service.changeOwnPassword(account.id(), "old-pass123", "new-pass456");
        UserAccount updated = service.findById(account.id()).orElseThrow();

        assertNotEquals(account.passwordHash(), updated.passwordHash());
    }

    @Test
    void changeOwnPasswordRefusesIncorrectCurrentPassword()
    {
        UserAccount account = service.create("user-wrong-pass", "old-pass123", "User",
                Set.of(RoleCatalog.PROFESSOR));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.changeOwnPassword(account.id(), "wrong-pass", "new-pass456"));
        assertEquals("Current password is incorrect", ex.getMessage());
    }

    @Test
    void changeOwnPasswordRefusesShortNewPassword()
    {
        UserAccount account = service.create("user-short-pass", "old-pass123", "User",
                Set.of(RoleCatalog.PROFESSOR));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.changeOwnPassword(account.id(), "old-pass123", "12345"));
        assertEquals("A password must be at least 6 characters", ex.getMessage());
    }

    @Test
    void aModuleEditorCanBeLimitedToAUnitAndKeepsItThroughOtherChanges()
    {
        UserAccount editor = service.create("faculty-editor", "editor-pass", "Faculty Editor",
                Set.of("PEOPLE_EDITOR"));

        UserAccount scoped = service.assignScope(editor.id(), " unit-sciences ");
        service.updateProfile(editor.id(), "Faculty Editor (Sciences)");
        service.changePassword(editor.id(), "another-pass");
        service.setActive(editor.id(), false);
        service.assignRoles(editor.id(), Set.of("PEOPLE_EDITOR", "ACADEMIC_EDITOR"));

        assertEquals("unit-sciences", scoped.scopeUnitId());
        assertEquals("unit-sciences", service.findById(editor.id()).orElseThrow().scopeUnitId(),
                "every later change keeps the unit");
        assertNull(service.assignScope(editor.id(), "").scopeUnitId(), "blank lifts the limit");
    }

    @Test
    void anAccountThatManagesAccountsCannotBeLimited()
    {
        UserAccount admin = service.create("admin-scope", "admin-pass", "Administrator",
                Set.of(RoleCatalog.ADMIN));
        UserAccount manager = service.create("security-scope", "manager-pass", "Manager",
                Set.of("SECURITY_MANAGER"));
        UserAccount editor = service.create("editor-scope", "editor-pass", "Editor",
                Set.of("PEOPLE_EDITOR"));
        service.assignScope(editor.id(), "unit-sciences");

        assertThrows(ScopedAccountManagementException.class,
                () -> service.assignScope(admin.id(), "unit-sciences"));
        assertThrows(ScopedAccountManagementException.class,
                () -> service.assignScope(manager.id(), "unit-sciences"));
        assertThrows(ScopedAccountManagementException.class,
                () -> service.assignRoles(editor.id(), Set.of("PEOPLE_EDITOR", RoleCatalog.ADMIN)),
                "a limited account cannot become an administrator");
        assertNull(service.findById(admin.id()).orElseThrow().scopeUnitId());
        assertEquals(Set.of("PEOPLE_EDITOR"), service.findById(editor.id()).orElseThrow()
                .roles().stream().map(Role::code).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void creatingAProfessorAccountCreatesATeacherPerson()
    {
        final CreateTeacherCommand[] created = new CreateTeacherCommand[1];
        PeopleService people = (PeopleService) Proxy.newProxyInstance(
                PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findByEmail" -> Optional.empty();
                    case "createTeacher" -> {
                        created[0] = (CreateTeacherCommand) args[0];
                        yield new TeacherProfile(101L, created[0].academicRank());
                    }
                    default -> null;
                });

        Pbkdf2PasswordEncoder encoder = new Pbkdf2PasswordEncoder();
        UserManagementServiceImpl serviceWithPeople =
                new UserManagementServiceImpl(repository, encoder, people);

        serviceWithPeople.create(" PROF@DESS.ORG ", "prof-pass", "Ada Lovelace",
                Set.of(RoleCatalog.PROFESSOR));

        assertEquals("Ada Lovelace", created[0].firstName() + " " + created[0].lastName());
        assertEquals("À définir", created[0].academicRank());
        assertEquals("prof@dess.org", created[0].email());
    }

    @Test
    void creatingAStudentAccountCreatesAStudentPerson()
    {
        final CreateStudentCommand[] created = new CreateStudentCommand[1];
        PeopleService people = (PeopleService) Proxy.newProxyInstance(
                PeopleService.class.getClassLoader(),
                new Class<?>[]{PeopleService.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "findByEmail" -> Optional.empty();
                    case "createStudent" -> {
                        created[0] = (CreateStudentCommand) args[0];
                        yield new StudentProfile(102L, created[0].registrationNumber());
                    }
                    default -> null;
                });

        Pbkdf2PasswordEncoder encoder = new Pbkdf2PasswordEncoder();
        UserManagementServiceImpl serviceWithPeople =
                new UserManagementServiceImpl(repository, encoder, people);

        serviceWithPeople.create("student@dess.org", "student-pass", "Alan Turing",
                Set.of(RoleCatalog.STUDENT, "ACADEMIC_EDITOR"));

        assertTrue(created[0].registrationNumber().startsWith("SEC-"));
        assertEquals("student@dess.org", created[0].email());
    }
}
