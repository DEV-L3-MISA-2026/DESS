package com.dess.academic.application;

import java.time.LocalDate;

/**
 * @brief Crée un programme et sa première version dans une même transaction.
 */
public record CreateProgramWithFirstVersionCommand(String code, String name, String versionCode,
                                                   LocalDate effectiveFrom, LocalDate effectiveTo,
                                                   int minCredits, Integer maxCredits) {
    public CreateProgramWithFirstVersionCommand {
        if (code == null || code.trim().isBlank()) {
            throw new IllegalArgumentException("Le code du programme est obligatoire");
        }
        if (name == null || name.trim().isBlank()) {
            throw new IllegalArgumentException("Le nom du programme est obligatoire");
        }
        if (versionCode == null || versionCode.trim().isBlank()) {
            throw new IllegalArgumentException("Le code de la version est obligatoire");
        }
        if (effectiveFrom == null) {
            throw new IllegalArgumentException("La date d'entrée en vigueur est obligatoire");
        }
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("La date de fin ne peut précéder la date de début");
        }
        if (minCredits < 0) {
            throw new IllegalArgumentException("Le minimum de crédits ne peut être négatif");
        }
        if (maxCredits != null && maxCredits < minCredits) {
            throw new IllegalArgumentException("Le maximum de crédits doit être supérieur ou égal au minimum");
        }
    }
}
