package com.dess.academic.application;

/** Données pour définir l'intervalle de crédits d'une version de programme. */
public record SetProgramVersionCreditRangeCommand(long programVersionId, int minCredits,
                                                  Integer maxCredits) {
    public SetProgramVersionCreditRangeCommand {
        if (programVersionId <= 0) {
            throw new IllegalArgumentException("L'identifiant de la version doit être positif");
        }
        if (minCredits < 0) {
            throw new IllegalArgumentException("Le minimum de crédits ne peut être négatif");
        }
        if (maxCredits != null && maxCredits < minCredits) {
            throw new IllegalArgumentException("Le maximum de crédits doit être supérieur ou égal au minimum");
        }
    }
}
