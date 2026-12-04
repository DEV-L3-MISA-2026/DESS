package com.dess.institution.validation;

/**
 * @brief One broken business rule, with the element it concerns.
 *
 * @param rule    short stable name of the rule, for example {@code unit-allowed-relation}
 * @param subject what the rule is about: {@code institution}, {@code type:CODE}, {@code pair:PARENT>CHILD}
 *                or {@code unit:ID}
 * @param message human-readable message, the same text that {@link InstitutionValidator#validate} returns
 */
public record RuleViolation(String rule, String subject, String message)
{
}
