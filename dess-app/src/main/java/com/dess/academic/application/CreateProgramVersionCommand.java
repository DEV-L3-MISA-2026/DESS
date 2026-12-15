package com.dess.academic.application;

/** Données de création d'une version de programme. */
public record CreateProgramVersionCommand(long programId, String code) {
    public CreateProgramVersionCommand {
        if (programId <= 0) throw new IllegalArgumentException("L'identifiant du programme doit être positif");
        if (code == null || code.trim().isBlank()) {
            throw new IllegalArgumentException("Le code de la version est obligatoire");
        }
    }

    public CreateProgramVersionCommand(long programId, String code,
                                       java.time.LocalDate effectiveFrom,
                                       java.time.LocalDate effectiveTo) {
        this(programId, code);
        if (effectiveTo != null && effectiveFrom != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La date de fin ne peut précéder la date de début");
        }
    }

    @Deprecated
    public java.time.LocalDate effectiveFrom() { return null; }

    @Deprecated
    public java.time.LocalDate effectiveTo() { return null; }
}
