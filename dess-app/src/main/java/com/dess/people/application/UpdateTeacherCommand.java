package com.dess.people.application;

import com.dess.people.application.validation.TeacherInputValidator;

/** Données nécessaires à la modification d’un enseignant. */
public record UpdateTeacherCommand(String email, String lastName, String firstName, String academicRank) {
    public UpdateTeacherCommand {
        TeacherInputValidator.validate(email, lastName, firstName, academicRank);
    }
}
