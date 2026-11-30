package com.dess.people.application.spi;

import com.dess.people.application.CreateTeacherCommand;
import com.dess.people.domain.TeacherProfile;
import java.util.Optional;

/** Port de persistance pour l’agrégat enseignant. */
public interface TeacherRepository {
    TeacherProfile create(CreateTeacherCommand command);

    /**
     * @param personId person id
     * @return the teacher profile of that person, or an empty result when the person is not a teacher
     */
    Optional<TeacherProfile> findByPersonId(long personId);
}
