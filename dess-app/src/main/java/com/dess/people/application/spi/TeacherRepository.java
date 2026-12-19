package com.dess.people.application.spi;

import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.application.UpdateTeacherCommand;
import com.dess.people.domain.Person;
import com.dess.people.domain.TeacherProfile;
import java.util.List;
import java.util.Optional;

/** Port de persistance pour l’agrégat enseignant. */
public interface TeacherRepository {
    TeacherProfile create(CreateTeacherCommand command);

    Person update(long id, UpdateTeacherCommand command);

    void deactivate(long id);

    /** Makes an inactive teacher active again; an active teacher stays active. */
    void reactivate(long id);

    List<TeacherProfile> findAll();

    List<TeacherProfile> findAllIncludingInactive();

    /**
     * @param search lower-case text matched against name, email and academic rank
     * @param includeInactive whether inactive teachers are listed
     * @param offset zero-based index of the first row
     * @param limit maximum number of rows
     * @return one page of teachers ordered by last name, first name and id
     */
    List<TeacherProfile> findPage(String search, boolean includeInactive, int offset, int limit);

    /**
     * @param search lower-case text matched against name, email and academic rank
     * @param includeInactive whether inactive teachers are counted
     * @return number of teachers matching the filter
     */
    long count(String search, boolean includeInactive);

    boolean exists(long id);

    /**
     * @param personId person id
     * @return the teacher profile of that person, or an empty result when the person is not a teacher
     */
    Optional<TeacherProfile> findByPersonId(long personId);
}
