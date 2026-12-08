package com.dess.academic.exception;

/** Thrown when the total credits of a program version would fall outside its declared range. */
public class InvalidProgramVersionCreditsException extends AcademicException {

    public InvalidProgramVersionCreditsException(long programVersionId, long totalCredits,
                                                 int minCredits, Integer maxCredits) {
        super(buildMessage(programVersionId, totalCredits, minCredits, maxCredits));
    }

    private static String buildMessage(long programVersionId, long totalCredits, int minCredits,
                                       Integer maxCredits) {
        String max = maxCredits == null ? "non défini" : maxCredits.toString();
        return "Version " + programVersionId + ": total de crédits " + totalCredits
                + " hors de l'intervalle [" + minCredits + ", " + max + "]";
    }
}
