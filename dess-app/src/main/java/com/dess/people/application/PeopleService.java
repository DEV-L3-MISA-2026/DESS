package com.dess.people.application;

import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import com.dess.people.domain.TeacherProfile;
import com.dess.shared.application.PageResult;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** API applicative du module people. */
public interface PeopleService {
    StudentProfile createStudent(CreateStudentCommand command);

    default Person updateStudent(long id, UpdateStudentCommand command) {
        throw new UnsupportedOperationException("Student updates are not implemented by this service");
    }

    default void deactivateStudent(long id) {
        throw new UnsupportedOperationException("Student deactivation is not implemented by this service");
    }

    default void reactivateStudent(long id) {
        throw new UnsupportedOperationException("Student reactivation is not implemented by this service");
    }

    TeacherProfile createTeacher(CreateTeacherCommand command);

    default Person updateTeacher(long id, UpdateTeacherCommand command) {
        throw new UnsupportedOperationException("Teacher updates are not implemented by this service");
    }

    default void deactivateTeacher(long id) {
        throw new UnsupportedOperationException("Teacher deactivation is not implemented by this service");
    }

    default void reactivateTeacher(long id) {
        throw new UnsupportedOperationException("Teacher reactivation is not implemented by this service");
    }

    Optional<Person> findById(long id);

    Optional<Person> findByEmail(String email);

    List<StudentProfile> listStudents();

    default List<TeacherProfile> listTeachers() {
        return List.of();
    }

    /**
     * @param id person id
     * @return true when the person has a teacher profile
     */
    boolean teacherExists(long id);

    default List<StudentProfile> listStudentsIncludingInactive() {
        return listStudents();
    }

    default List<TeacherProfile> listTeachersIncludingInactive() {
        return listTeachers();
    }

    /**
     * Returns one page of students, filtered by a search term.
     *
     * <p>The default filters the in-memory list so fakes and small deployments
     * keep working. The database implementation asks the repository for the page
     * directly.</p>
     *
     * @param search text matched against name, email and registration number
     * @param includeInactive whether inactive students are listed
     * @param page one-based page number
     * @param pageSize maximum number of rows
     * @return the requested page
     */
    default PageResult<StudentProfile> pageStudents(String search, boolean includeInactive,
                                                    int page, int pageSize) {
        String needle = normalizeNeedle(search);
        List<StudentProfile> matches = (includeInactive
                ? listStudentsIncludingInactive()
                : listStudents()).stream()
                .filter(student -> matchesStudent(student, needle))
                .toList();
        return PageResult.of(matches, page, pageSize);
    }

    /**
     * Returns one page of teachers, filtered by a search term.
     *
     * @param search text matched against name, email and academic rank
     * @param includeInactive whether inactive teachers are listed
     * @param page one-based page number
     * @param pageSize maximum number of rows
     * @return the requested page
     */
    default PageResult<TeacherProfile> pageTeachers(String search, boolean includeInactive,
                                                    int page, int pageSize) {
        String needle = normalizeNeedle(search);
        List<TeacherProfile> matches = (includeInactive
                ? listTeachersIncludingInactive()
                : listTeachers()).stream()
                .filter(teacher -> matchesTeacher(teacher, needle))
                .toList();
        return PageResult.of(matches, page, pageSize);
    }

    private static String normalizeNeedle(String search) {
        return search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
    }

    private boolean matchesStudent(StudentProfile student, String needle) {
        if (needle.isEmpty()) {
            return true;
        }
        return findById(student.personId())
                .map(person -> (person.firstName() + " " + person.lastName() + " "
                        + person.email() + " " + student.registrationNumber())
                        .toLowerCase(Locale.ROOT).contains(needle))
                .orElse(false);
    }

    private boolean matchesTeacher(TeacherProfile teacher, String needle) {
        if (needle.isEmpty()) {
            return true;
        }
        return findById(teacher.personId())
                .map(person -> (person.firstName() + " " + person.lastName() + " "
                        + person.email() + " " + teacher.academicRank())
                        .toLowerCase(Locale.ROOT).contains(needle))
                .orElse(false);
    }

    boolean studentExists(long id);
}
