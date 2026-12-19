package com.dess.people.application.impl;

import com.dess.people.application.PeopleService;
import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.UpdateStudentCommand;
import com.dess.people.application.UpdateTeacherCommand;
import com.dess.people.application.spi.PersonRepository;
import com.dess.people.application.spi.StudentRepository;
import com.dess.people.application.spi.TeacherRepository;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.shared.application.PageResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Implémentation applicative du module people. */
@ApplicationScoped
@Transactional
public class PeopleServiceImpl implements PeopleService {
    private final PersonRepository personRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    @Inject
    public PeopleServiceImpl(PersonRepository personRepository,
                             StudentRepository studentRepository,
                             TeacherRepository teacherRepository) {
        this.personRepository = personRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
    }

    @Override
    public StudentProfile createStudent(CreateStudentCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        return studentRepository.create(command);
    }

    @Override
    public Person updateStudent(long id, UpdateStudentCommand command) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        return studentRepository.update(id, command);
    }

    @Override
    public void deactivateStudent(long id) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        studentRepository.deactivate(id);
    }

    @Override
    public void reactivateStudent(long id) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        studentRepository.reactivate(id);
    }

    @Override
    public TeacherProfile createTeacher(CreateTeacherCommand command) {
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        return teacherRepository.create(command);
    }

    @Override
    public Person updateTeacher(long id, UpdateTeacherCommand command) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        if (command == null) throw new IllegalArgumentException("La commande est obligatoire");
        return teacherRepository.update(id, command);
    }

    @Override
    public void deactivateTeacher(long id) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        teacherRepository.deactivate(id);
    }

    @Override
    public void reactivateTeacher(long id) {
        if (id <= 0) throw new IllegalArgumentException("L’identifiant doit être positif");
        teacherRepository.reactivate(id);
    }

    @Override
    public Optional<Person> findById(long id) {
        return personRepository.findById(id);
    }

    @Override
    public Optional<Person> findByEmail(String email) {
        if (email == null || email.trim().isBlank()) throw new IllegalArgumentException("L’adresse e-mail est obligatoire");
        return personRepository.findByEmail(Person.normalizeEmail(email));
    }

    @Override
    public List<StudentProfile> listStudents() {
        return studentRepository.findAll();
    }

    @Override
    public List<TeacherProfile> listTeachers() {
        return teacherRepository.findAll();
    }

    @Override
    public List<StudentProfile> listStudentsIncludingInactive() {
        return studentRepository.findAllIncludingInactive();
    }

    @Override
    public List<TeacherProfile> listTeachersIncludingInactive() {
        return teacherRepository.findAllIncludingInactive();
    }

    @Override
    public PageResult<StudentProfile> pageStudents(String search, boolean includeInactive,
                                                   int page, int pageSize) {
        requirePage(page, pageSize);
        String needle = normalizeSearch(search);
        long total = studentRepository.count(needle, includeInactive);
        int offset = (page - 1) * pageSize;
        List<StudentProfile> items = offset >= total
                ? List.of()
                : studentRepository.findPage(needle, includeInactive, offset, pageSize);
        return new PageResult<>(items, page, pageSize, total);
    }

    @Override
    public PageResult<TeacherProfile> pageTeachers(String search, boolean includeInactive,
                                                   int page, int pageSize) {
        requirePage(page, pageSize);
        String needle = normalizeSearch(search);
        long total = teacherRepository.count(needle, includeInactive);
        int offset = (page - 1) * pageSize;
        List<TeacherProfile> items = offset >= total
                ? List.of()
                : teacherRepository.findPage(needle, includeInactive, offset, pageSize);
        return new PageResult<>(items, page, pageSize, total);
    }

    private static void requirePage(int page, int pageSize) {
        if (page < 1) {
            throw new IllegalArgumentException("La page doit être positive");
        }
        if (pageSize < 1 || pageSize > 200) {
            throw new IllegalArgumentException("La taille de page doit être comprise entre 1 et 200");
        }
    }

    private static String normalizeSearch(String search) {
        return search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean studentExists(long id) {
        return studentRepository.exists(id);
    }

    @Override
    public boolean teacherExists(long id) {
        return teacherRepository.findByPersonId(id).isPresent();
    }
}
