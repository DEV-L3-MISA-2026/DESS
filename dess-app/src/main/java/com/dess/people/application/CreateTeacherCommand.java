package com.dess.people.application;

import com.dess.people.application.validation.TeacherInputValidator;

/** Données nécessaires à la création d’un enseignant. */
public record CreateTeacherCommand(String email, String lastName, String firstName, String academicRank) {
    public CreateTeacherCommand {
        TeacherInputValidator.validate(email, lastName, firstName, academicRank);
    }
}
