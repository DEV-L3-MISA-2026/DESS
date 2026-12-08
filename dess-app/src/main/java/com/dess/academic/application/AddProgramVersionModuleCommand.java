package com.dess.academic.application;

import java.util.Objects;
import java.util.UUID;

/** Données pour ajouter un module (cours) avec ses crédits à une version de programme. */
public record AddProgramVersionModuleCommand(long programVersionId, UUID courseId, int credits) {
    public AddProgramVersionModuleCommand {
        if (programVersionId <= 0) {
            throw new IllegalArgumentException("L'identifiant de la version doit être positif");
        }
        Objects.requireNonNull(courseId, "courseId");
        if (credits <= 0) {
            throw new IllegalArgumentException("Les crédits d'un module doivent être positifs");
        }
    }
}
