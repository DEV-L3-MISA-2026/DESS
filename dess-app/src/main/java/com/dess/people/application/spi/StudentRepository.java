package com.dess.people.application.spi;

import com.dess.people.application.CreateStudentCommand;
import com.dess.people.application.UpdateStudentCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.StudentProfile;
import java.util.List;

/** Port de persistance pour l’agrégat étudiant. */
public interface StudentRepository {
    StudentProfile create(CreateStudentCommand command);

    Person update(long id, UpdateStudentCommand command);

    void deactivate(long id);

    /** Makes an inactive student active again; an active student stays active. */
    void reactivate(long id);

    List<StudentProfile> findAll();

    List<StudentProfile> findAllIncludingInactive();

    /**
     * @param search lower-case text matched against name, email and registration number
     * @param includeInactive whether inactive students are listed
     * @param offset zero-based index of the first row
     * @param limit maximum number of rows
     * @return one page of students ordered by last name, first name and id
     */
    List<StudentProfile> findPage(String search, boolean includeInactive, int offset, int limit);

    /**
     * @param search lower-case text matched against name, email and registration number
     * @param includeInactive whether inactive students are counted
     * @return number of students matching the filter
     */
    long count(String search, boolean includeInactive);

    boolean exists(long id);
}
