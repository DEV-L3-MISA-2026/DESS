package com.dess.people.infrastructure.persistence;

import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.UpdateTeacherCommand;
import com.dess.people.application.spi.TeacherRepository;
import com.dess.people.domain.TeacherProfile;
import com.dess.people.domain.Person;
import com.dess.people.exception.DuplicateEmailException;
import com.dess.people.exception.PersonNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Implémentation JPA du port enseignant. */
@ApplicationScoped
public class JpaTeacherRepository implements TeacherRepository {
    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaTeacherRepository() {
    }

    public JpaTeacherRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public TeacherProfile create(CreateTeacherCommand command) {
        String email = command.email().trim();
        String normalizedEmail = Person.normalizeEmail(email);
        if (emailExists(normalizedEmail, null)) throw new DuplicateEmailException(email);

        try {
            AppUserEntity person = new AppUserEntity(email, command.lastName().trim(),
                    command.firstName().trim(), "TEACHER");
            entityManager.persist(person);
            entityManager.flush();

            TeacherEntity teacher = new TeacherEntity(person, command.academicRank().trim());
            entityManager.persist(teacher);
            entityManager.flush();
            return new TeacherProfile(person.getId(), teacher.getAcademicRank());
        } catch (PersistenceException exception) {
            throw new DuplicateEmailException(email, exception);
        }
    }

    @Override
    public Person update(long id, UpdateTeacherCommand command) {
        TeacherEntity teacher = findTeacher(id);
        AppUserEntity person = teacher.getPerson();
        String email = command.email().trim();
        String normalizedEmail = Person.normalizeEmail(email);
        if (emailExists(normalizedEmail, id)) throw new DuplicateEmailException(email);

        try {
            person.setEmail(email);
            person.setLastName(command.lastName().trim());
            person.setFirstName(command.firstName().trim());
            teacher.setAcademicRank(command.academicRank().trim());
            entityManager.flush();
            return new Person(person.getId(), person.getEmail(), person.getLastName(),
                    person.getFirstName(), person.isActive());
        } catch (PersistenceException exception) {
            throw new DuplicateEmailException(email, exception);
        }
    }

    @Override
    public void deactivate(long id) {
        TeacherEntity teacher = findTeacher(id);
        teacher.getPerson().setActive(false);
        entityManager.flush();
    }

    @Override
    public void reactivate(long id) {
        TeacherEntity teacher = findTeacher(id);
        teacher.getPerson().setActive(true);
        entityManager.flush();
    }

    @Override
    public List<TeacherProfile> findAll() {
        TypedQuery<TeacherEntity> query = entityManager.createQuery(
                "select t from TeacherEntity t where t.person.active = true", TeacherEntity.class);
        return query.getResultStream()
                .map(teacher -> new TeacherProfile(teacher.getId(), teacher.getAcademicRank()))
                .toList();
    }

    @Override
    public List<TeacherProfile> findAllIncludingInactive() {
        TypedQuery<TeacherEntity> query = entityManager.createQuery(
                "select t from TeacherEntity t", TeacherEntity.class);
        return query.getResultStream()
                .map(teacher -> new TeacherProfile(teacher.getId(), teacher.getAcademicRank()))
                .toList();
    }

    @Override
    public List<TeacherProfile> findPage(String search, boolean includeInactive,
                                         int offset, int limit) {
        String active = includeInactive ? "" : "t.person.active = true and ";
        String jpql = "select t from TeacherEntity t where " + active
                + "(lower(concat(t.person.firstName, ' ', t.person.lastName)) like :search"
                + " or lower(t.person.email) like :search"
                + " or lower(t.academicRank) like :search)"
                + " order by t.person.lastName, t.person.firstName, t.id";
        return entityManager.createQuery(jpql, TeacherEntity.class)
                .setParameter("search", searchPattern(search))
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultStream()
                .map(teacher -> new TeacherProfile(teacher.getId(), teacher.getAcademicRank()))
                .toList();
    }

    @Override
    public long count(String search, boolean includeInactive) {
        String active = includeInactive ? "" : "t.person.active = true and ";
        String jpql = "select count(t) from TeacherEntity t where " + active
                + "(lower(concat(t.person.firstName, ' ', t.person.lastName)) like :search"
                + " or lower(t.person.email) like :search"
                + " or lower(t.academicRank) like :search)";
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
                        "select count(t) from TeacherEntity t where t.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public Optional<TeacherProfile> findByPersonId(long personId) {
        TeacherEntity teacher = entityManager.find(TeacherEntity.class, personId);
        return Optional.ofNullable(teacher)
                .map(found -> new TeacherProfile(found.getId(), found.getAcademicRank()));
    }

    private TeacherEntity findTeacher(long id) {
        TeacherEntity teacher = entityManager.find(TeacherEntity.class, id);
        if (teacher == null) throw new PersonNotFoundException("Enseignant introuvable : " + id);
        return teacher;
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
}
