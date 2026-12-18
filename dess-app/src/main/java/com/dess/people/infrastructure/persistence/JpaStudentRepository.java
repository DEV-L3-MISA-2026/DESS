package com.dess.people.infrastructure.persistence;

import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.UpdateStudentCommand;
import com.dess.people.application.spi.StudentRepository;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.DuplicateRegistrationNumberException;
import com.dess.people.exception.PersonNotFoundException;
import com.dess.people.exception.StudentPersistenceException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

/** Implémentation JPA du port étudiant. */
@ApplicationScoped
public class JpaStudentRepository implements StudentRepository {
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaStudentRepository() {}

    public JpaStudentRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public StudentProfile create(CreateStudentCommand command) {
        String email = command.email().trim();
        String normalizedEmail = Person.normalizeEmail(email);
        String registrationNumber = command.registrationNumber().trim();

        if (emailExists(normalizedEmail, null)) throw new DuplicateEmailException(email);
        if (registrationNumberExists(registrationNumber)) {
            throw new DuplicateRegistrationNumberException(registrationNumber);
        }

        try {
            AppUserEntity person = new AppUserEntity(email, command.lastName().trim(),
                    command.firstName().trim(), "STUDENT");
            entityManager.persist(person);
            entityManager.flush();

            StudentEntity student = new StudentEntity(person, registrationNumber);
            entityManager.persist(student);
            entityManager.flush();
            return new StudentProfile(person.getId(), student.getRegistrationNumber());
        } catch (PersistenceException exception) {
            throw translateUniquenessViolation(exception);
        }
    }

    @Override
    public Person update(long id, UpdateStudentCommand command) {
        AppUserEntity person = findPerson(id);
        String email = command.email().trim();
        String normalizedEmail = Person.normalizeEmail(email);
        if (emailExists(normalizedEmail, id)) throw new DuplicateEmailException(email);

        try {
            person.setEmail(email);
            person.setLastName(command.lastName().trim());
            person.setFirstName(command.firstName().trim());
            entityManager.flush();
            return new Person(person.getId(), person.getEmail(), person.getLastName(),
                    person.getFirstName(), person.isActive());
        } catch (PersistenceException exception) {
            throw translateUniquenessViolation(exception);
        }
    }

    @Override
    public void deactivate(long id) {
        AppUserEntity person = findPerson(id);
        person.setActive(false);
        entityManager.flush();
    }

    @Override
    public void reactivate(long id) {
        AppUserEntity person = findPerson(id);
        person.setActive(true);
        entityManager.flush();
    }

    @Override
    public List<StudentProfile> findAll() {
        TypedQuery<StudentEntity> query = entityManager.createQuery(
                "select s from StudentEntity s where s.person.active = true", StudentEntity.class);
        return query.getResultStream()
                .map(student -> new StudentProfile(student.getId(), student.getRegistrationNumber()))
                .toList();
    }

    @Override
    public List<StudentProfile> findAllIncludingInactive() {
        TypedQuery<StudentEntity> query = entityManager.createQuery(
                "select s from StudentEntity s", StudentEntity.class);
        return query.getResultStream()
                .map(student -> new StudentProfile(student.getId(), student.getRegistrationNumber()))
                .toList();
    }

    @Override
    public List<StudentProfile> findPage(String search, boolean includeInactive,
                                         int offset, int limit) {
        String active = includeInactive ? "" : "s.person.active = true and ";
        String jpql = "select s from StudentEntity s where " + active
                + "(lower(concat(s.person.firstName, ' ', s.person.lastName)) like :search"
                + " or lower(s.person.email) like :search"
                + " or lower(s.registrationNumber) like :search)"
                + " order by s.person.lastName, s.person.firstName, s.id";
        return entityManager.createQuery(jpql, StudentEntity.class)
                .setParameter("search", searchPattern(search))
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultStream()
                .map(student -> new StudentProfile(student.getId(), student.getRegistrationNumber()))
                .toList();
    }

    @Override
    public long count(String search, boolean includeInactive) {
        String active = includeInactive ? "" : "s.person.active = true and ";
        String jpql = "select count(s) from StudentEntity s where " + active
                + "(lower(concat(s.person.firstName, ' ', s.person.lastName)) like :search"
                + " or lower(s.person.email) like :search"
                + " or lower(s.registrationNumber) like :search)";
        return entityManager.createQuery(jpql, Long.class)
                .setParameter("search", searchPattern(search))
                .getSingleResult();
    }

    private static String searchPattern(String search) {
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return "%" + needle + "%";
    }

    @Override
    public boolean exists(long id) {
        Long count = entityManager.createQuery(
                        "select count(s) from StudentEntity s where s.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        return count > 0;
    }

    private AppUserEntity findPerson(long id) {
        StudentEntity student = entityManager.find(StudentEntity.class, id);
        if (student == null) throw new PersonNotFoundException("Étudiant introuvable : " + id);
        return student.getPerson();
    }

    private boolean emailExists(String normalizedEmail, Long excludedId) {
        String jpql = "select count(u) from AppUserEntity u "
                + "where lower(u.email) = :normalizedEmail"
                + (excludedId == null ? "" : " and u.id <> :excludedId");
        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class)
                .setParameter("normalizedEmail", normalizedEmail);
        if (excludedId != null) {
            query.setParameter("excludedId", excludedId);
        }
        return query.getSingleResult() > 0;
    }

    private boolean registrationNumberExists(String registrationNumber) {
        Long count = entityManager.createQuery(
                        "select count(s) from StudentEntity s where s.registrationNumber = :registrationNumber", Long.class)
                .setParameter("registrationNumber", registrationNumber)
                .getSingleResult();
        return count > 0;
    }

    private RuntimeException translateUniquenessViolation(PersistenceException exception) {
        // Only a real unique violation may claim that a value already exists.
        // Anything else (a value too long, a lost connection) is a storage
        // failure and must not be reported as a duplicate email address.
        if (!isUniqueViolation(exception)) {
            return new StudentPersistenceException(exception);
        }

        String detail = deepestMessage(exception);
        if (detail.contains("registration_number") || detail.contains("uq_student_registration_number")
                || detail.contains("matricule")) {
            return new DuplicateRegistrationNumberException(detail);
        }
        return new DuplicateEmailException(detail, exception);
    }

    private static boolean isUniqueViolation(Throwable throwable) {
        return Stream.iterate(throwable, Objects::nonNull, Throwable::getCause)
                .anyMatch(cause -> cause instanceof SQLException sql
                        && "23505".equals(sql.getSQLState()));
    }

    private static String deepestMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? "" : cause.getMessage().toLowerCase(Locale.ROOT);
    }
}
