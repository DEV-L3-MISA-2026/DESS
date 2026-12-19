package com.dess.academic.application;

import java.util.List;

/** Données de création d'un programme académique. */
public record CreateProgramCommand(String code, String name, List<Long> periodIds) {
    public CreateProgramCommand {
        if (code == null || code.trim().isBlank()) {
            throw new IllegalArgumentException("Le code du programme est obligatoire");
        }
        if (name == null || name.trim().isBlank()) {
            throw new IllegalArgumentException("Le nom du programme est obligatoire");
        }
        if (periodIds == null || periodIds.isEmpty()) {
            throw new IllegalArgumentException("Sélectionnez au moins une période académique");
        }
        if (periodIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Une période académique sélectionnée est invalide");
        }
        periodIds = List.copyOf(periodIds.stream().distinct().toList());
    }

    @Deprecated
    public CreateProgramCommand(String code, String name) {
        this(code, name, List.of(1L));
    }
}
