package com.dess.people.application;

import com.dess.people.application.PeopleService;
import com.dess.people.application.impl.PeopleServiceImpl;
import com.dess.people.application.spi.PersonRepository;
import com.dess.people.application.spi.StudentRepository;
import com.dess.people.application.spi.TeacherRepository;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.DuplicateRegistrationNumberException;
import com.dess.people.exception.PersonNotFoundException;
import com.dess.people.exception.StudentValidationException;
import com.dess.people.exception.TeacherValidationException;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires du service people avec ports en mémoire. */
class PeopleServiceImplTest {
    @Test
    void createsAndFindsStudent() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);

        StudentProfile student = service.createStudent(
                new CreateStudentCommand("student@dess.mg", "Rakoto", "Jean", "ETU001"));

        assertTrue(service.studentExists(student.personId()));
        assertEquals("student@dess.mg", service.findByEmail("student@dess.mg").orElseThrow().email());
        assertEquals(List.of(student), service.listStudents());
    }

    @Test
    void createsTeacher() {
        PeopleService service = service(new InMemoryPeopleRepositories());
        TeacherProfile teacher = service.createTeacher(
                new CreateTeacherCommand("teacher@dess.mg", "Rabe", "Paul", "Professeur"));

        assertEquals("Professeur", teacher.academicRank());
    }

    @Test
    void teacherExistsOnlyForTeachers() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        StudentProfile student = service.createStudent(
                new CreateStudentCommand("student@dess.mg", "Rakoto", "Jean", "ETU001"));
        TeacherProfile teacher = service.createTeacher(
                new CreateTeacherCommand("teacher@dess.mg", "Rabe", "Paul", "Professeur"));

        assertTrue(service.teacherExists(teacher.personId()));
        assertFalse(service.teacherExists(student.personId()));
        assertFalse(service.teacherExists(999L));
    }

    @Test
    void rejectsDuplicateEmail() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        service.createStudent(new CreateStudentCommand("same@dess.mg", "Rakoto", "Jean", "ETU001"));

        assertThrows(DuplicateEmailException.class,
                () -> service.createTeacher(new CreateTeacherCommand("same@dess.mg", "Rabe", "Paul", "Professeur")));
    }

    @Test
    void rejectsDuplicateRegistrationNumber() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        service.createStudent(new CreateStudentCommand("one@dess.mg", "Rakoto", "Jean", "ETU001"));

        assertThrows(DuplicateRegistrationNumberException.class,
                () -> service.createStudent(new CreateStudentCommand("two@dess.mg", "Rabe", "Paul", "ETU001")));
    }

    @Test
    void rejectsNullAndBlankCommands() {
        PeopleService service = service(new InMemoryPeopleRepositories());

        assertThrows(IllegalArgumentException.class, () -> service.createStudent(null));
        assertThrows(IllegalArgumentException.class,
                () -> service.createStudent(new CreateStudentCommand(" ", "Rakoto", "Jean", "ETU001")));
        assertThrows(IllegalArgumentException.class,
                () -> service.findByEmail(" "));
    }

    @Test
    void rejectsCaseDifferentDuplicateEmailAndPreservesOriginalCase() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);

        StudentProfile student = service.createStudent(
                new CreateStudentCommand("Ada@x", "Rakoto", "Jean", "ETU-CASE-1"));

        assertEquals("Ada@x", service.findByEmail(" ada@x ").orElseThrow().email());
        assertThrows(DuplicateEmailException.class,
                () -> service.createTeacher(new CreateTeacherCommand("ada@x", "Rabe", "Paul", "Professeur")));
        assertThrows(DuplicateEmailException.class,
                () -> service.createStudent(new CreateStudentCommand(" ADA@X ", "Rabe", "Paul", "ETU-CASE-2")));
        assertEquals("Ada@x", repositories.persons.get(student.personId()).email());
    }

    @Test
    void updatesStudentAndKeepsOriginalEmailCase() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        StudentProfile student = service.createStudent(
                new CreateStudentCommand("Ada@x", "Rakoto", "Jean", "ETU-UPDATE-1"));

        Person updated = service.updateStudent(student.personId(),
                new UpdateStudentCommand("Ada@Example.Mg", "Rabe", "Paul"));

        assertEquals("Ada@Example.Mg", updated.email());
        assertEquals("Rabe", updated.lastName());
        assertEquals("Paul", updated.firstName());
        assertEquals(updated, service.findById(student.personId()).orElseThrow());
    }

    @Test
    void rejectsAllStudentFieldViolationsInOneSummary() {
        PeopleService service = service(new InMemoryPeopleRepositories());

        StudentValidationException exception = assertThrows(StudentValidationException.class,
                () -> service.updateStudent(1L,
                        new UpdateStudentCommand("not-an-email", " ", " ")));

        assertEquals(3, exception.getFieldErrors().size());
        assertTrue(exception.getFieldErrors().containsKey("firstName"));
        assertTrue(exception.getFieldErrors().containsKey("lastName"));
        assertTrue(exception.getFieldErrors().containsKey("email"));
        assertTrue(exception.getMessage().contains("firstName"));
    }

    @Test
    void updateRejectsAnotherStudentsEmailButKeepsOwnEmail() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        StudentProfile first = service.createStudent(
                new CreateStudentCommand("first@dess.mg", "One", "Student", "ETU-DUP-1"));
        StudentProfile second = service.createStudent(
                new CreateStudentCommand("Second@dess.mg", "Two", "Student", "ETU-DUP-2"));

        assertThrows(DuplicateEmailException.class,
                () -> service.updateStudent(first.personId(),
                        new UpdateStudentCommand("SECOND@DESS.MG", "One", "Student")));

        Person unchanged = service.updateStudent(second.personId(),
                new UpdateStudentCommand(" second@dess.mg ", "Toto", "Toto"));
        assertEquals("second@dess.mg", unchanged.email());
    }

    @Test
    void deactivationIsIdempotentAndPreservesReadableRecord() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        StudentProfile student = service.createStudent(
                new CreateStudentCommand("inactive@dess.mg", "Rakoto", "Jean", "ETU-OFF-1"));

        service.deactivateStudent(student.personId());
        service.deactivateStudent(student.personId());

        assertTrue(service.findById(student.personId()).isPresent());
        assertTrue(service.listStudents().stream()
                .noneMatch(profile -> profile.personId() == student.personId()));
        assertTrue(service.listStudentsIncludingInactive().stream()
                .anyMatch(profile -> profile.personId() == student.personId()));
    }

    @Test
    void updatesTeacherAndRejectsAnotherPersonsEmail() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        TeacherProfile teacher = service.createTeacher(
                new CreateTeacherCommand("teacher.update@dess.mg", "Rabe", "Paul", "Professeur"));
        service.createStudent(
                new CreateStudentCommand("used@dess.mg", "Rakoto", "Jean", "ETU-TEACH-1"));

        assertThrows(DuplicateEmailException.class,
                () -> service.updateTeacher(teacher.personId(),
                        new UpdateTeacherCommand("USED@DESS.MG", "Rabe", "Paul", "Maître de conférences")));

        Person updated = service.updateTeacher(teacher.personId(),
                new UpdateTeacherCommand("Teacher.Updated@Dess.Mg", "Andry", "Lala", "Maître de conférences"));

        assertEquals("Teacher.Updated@Dess.Mg", updated.email());
        assertEquals("Andry", updated.lastName());
        assertEquals("Lala", updated.firstName());
        assertEquals("Maître de conférences",
                repositories.teachers.get(teacher.personId()).academicRank());
    }

    @Test
    void rejectsInvalidTeacherFieldsAsAFieldSummary() {
        PeopleService service = service(new InMemoryPeopleRepositories());

        assertThrows(TeacherValidationException.class,
                () -> service.createTeacher(
                        new CreateTeacherCommand("invalid", " ", " ", " ")));
    }

    @Test
    void teacherDeactivationIsIdempotentAndPreservesHistory() {
        InMemoryPeopleRepositories repositories = new InMemoryPeopleRepositories();
        PeopleService service = service(repositories);
        TeacherProfile teacher = service.createTeacher(
                new CreateTeacherCommand("inactive.teacher@dess.mg", "Rabe", "Paul", "Professeur"));

        service.deactivateTeacher(teacher.personId());
        service.deactivateTeacher(teacher.personId());

        assertFalse(service.findById(teacher.personId()).orElseThrow().active());
        assertTrue(service.listTeachers().stream()
                .noneMatch(profile -> profile.personId() == teacher.personId()));
        assertTrue(service.listTeachersIncludingInactive().stream()
                .anyMatch(profile -> profile.personId() == teacher.personId()));
        assertTrue(service.findById(teacher.personId()).isPresent());
    }

    private PeopleService service(InMemoryPeopleRepositories repositories) {
        return new PeopleServiceImpl(
                new InMemoryPersonRepository(repositories),
                new InMemoryStudentRepository(repositories),
                new InMemoryTeacherRepository(repositories));
    }

    private static class InMemoryPeopleRepositories {
        private final Map<Long, Person> persons = new HashMap<>();
        private final Map<Long, StudentProfile> students = new HashMap<>();
        private final Map<Long, TeacherProfile> teachers = new HashMap<>();
        private final Map<String, Long> emails = new HashMap<>();
        private final Map<String, Long> registrationNumbers = new HashMap<>();
        private long nextId = 1L;
    }

    private static class InMemoryPersonRepository implements PersonRepository {
        private final InMemoryPeopleRepositories data;

        private InMemoryPersonRepository(InMemoryPeopleRepositories data) {
            this.data = data;
        }

        @Override
        public Optional<Person> findById(long id) {
            return Optional.ofNullable(data.persons.get(id));
        }

        @Override
        public Optional<Person> findByEmail(String email) {
            Long id = data.emails.get(Person.normalizeEmail(email));
            return id == null ? Optional.empty() : Optional.ofNullable(data.persons.get(id));
        }
    }

    private static class InMemoryStudentRepository implements StudentRepository {
        private final InMemoryPeopleRepositories data;

        private InMemoryStudentRepository(InMemoryPeopleRepositories data) {
            this.data = data;
        }

        @Override
        public StudentProfile create(CreateStudentCommand command) {
            String email = command.email().trim();
            String normalizedEmail = Person.normalizeEmail(email);
            if (data.emails.containsKey(normalizedEmail)) throw new DuplicateEmailException(email);
            String registrationNumber = command.registrationNumber().trim();
            if (data.registrationNumbers.containsKey(registrationNumber)) {
                throw new DuplicateRegistrationNumberException(registrationNumber);
            }
            long id = data.nextId++;
            data.persons.put(id, new Person(id, email, command.lastName(), command.firstName(), true));
            StudentProfile profile = new StudentProfile(id, registrationNumber);
            data.students.put(id, profile);
            data.emails.put(normalizedEmail, id);
            data.registrationNumbers.put(registrationNumber, id);
            return profile;
        }

        @Override
        public Person update(long id, UpdateStudentCommand command) {
            Person current = data.persons.get(id);
            if (current == null) throw new PersonNotFoundException("Étudiant introuvable : " + id);
            String email = command.email().trim();
            String normalizedEmail = Person.normalizeEmail(email);
            Long owner = data.emails.get(normalizedEmail);
            if (owner != null && owner != id) throw new DuplicateEmailException(email);
            data.emails.remove(Person.normalizeEmail(current.email()));
            data.emails.put(normalizedEmail, id);
            Person updated = new Person(id, email, command.lastName().trim(),
                    command.firstName().trim(), current.active());
            data.persons.put(id, updated);
            return updated;
        }

        @Override
        public void deactivate(long id) {
            Person current = data.persons.get(id);
            if (current == null) throw new PersonNotFoundException("Étudiant introuvable : " + id);
            data.persons.put(id, new Person(id, current.email(), current.lastName(),
                    current.firstName(), false));
        }

        @Override
        public List<StudentProfile> findAll() {
            return data.students.entrySet().stream()
                    .filter(entry -> data.persons.get(entry.getKey()).active())
                    .map(Map.Entry::getValue)
                    .toList();
        }

        @Override
        public List<StudentProfile> findAllIncludingInactive() {
            return new ArrayList<>(data.students.values());
        }

        @Override
        public boolean exists(long id) {
            return data.students.containsKey(id);
        }
    }

    private static class InMemoryTeacherRepository implements TeacherRepository {
        private final InMemoryPeopleRepositories data;

        private InMemoryTeacherRepository(InMemoryPeopleRepositories data) {
            this.data = data;
        }

        @Override
        public TeacherProfile create(CreateTeacherCommand command) {
            String email = command.email().trim();
            String normalizedEmail = Person.normalizeEmail(email);
            if (data.emails.containsKey(normalizedEmail)) throw new DuplicateEmailException(email);
            long id = data.nextId++;
            data.persons.put(id, new Person(id, email, command.lastName(), command.firstName(), true));
            data.emails.put(normalizedEmail, id);
            TeacherProfile profile = new TeacherProfile(id, command.academicRank());
            data.teachers.put(id, profile);
            return profile;
        }

        @Override
        public Person update(long id, UpdateTeacherCommand command) {
            Person current = data.persons.get(id);
            if (current == null || !data.teachers.containsKey(id)) {
                throw new PersonNotFoundException("Enseignant introuvable : " + id);
            }
            String email = command.email().trim();
            String normalizedEmail = Person.normalizeEmail(email);
            Long owner = data.emails.get(normalizedEmail);
            if (owner != null && owner != id) throw new DuplicateEmailException(email);

            data.emails.remove(Person.normalizeEmail(current.email()));
            data.emails.put(normalizedEmail, id);
            Person updated = new Person(id, email, command.lastName().trim(),
                    command.firstName().trim(), current.active());
            data.persons.put(id, updated);
            data.teachers.put(id, new TeacherProfile(id, command.academicRank().trim()));
            return updated;
        }

        @Override
        public void deactivate(long id) {
            Person current = data.persons.get(id);
            if (current == null || !data.teachers.containsKey(id)) {
                throw new PersonNotFoundException("Enseignant introuvable : " + id);
            }
            data.persons.put(id, new Person(id, current.email(), current.lastName(),
                    current.firstName(), false));
        }

        @Override
        public List<TeacherProfile> findAll() {
            return data.teachers.entrySet().stream()
                    .filter(entry -> data.persons.get(entry.getKey()).active())
                    .map(Map.Entry::getValue)
                    .toList();
        }

        @Override
        public List<TeacherProfile> findAllIncludingInactive() {
            return new ArrayList<>(data.teachers.values());
        }

        @Override
        public boolean exists(long id) {
            return data.teachers.containsKey(id);
        }

        @Override
        public Optional<TeacherProfile> findByPersonId(long personId) {
            return Optional.ofNullable(data.teachers.get(personId));
        }
    }
}
