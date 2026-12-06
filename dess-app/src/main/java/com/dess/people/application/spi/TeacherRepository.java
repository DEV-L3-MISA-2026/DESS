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

    List<TeacherProfile> findAll();

    List<TeacherProfile> findAllIncludingInactive();

    boolean exists(long id);

    /**
     * @param personId person id
     * @return the teacher profile of that person, or an empty result when the person is not a teacher
     */
    Optional<TeacherProfile> findByPersonId(long personId);
}
