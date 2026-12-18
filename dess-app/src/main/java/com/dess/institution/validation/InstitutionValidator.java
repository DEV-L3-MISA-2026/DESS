package com.dess.institution.validation;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.Texts;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.institution.exception.ValidationException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * @brief Business validator for a complete institution configuration.
 *
 * <p>The validator checks the general institution information, unit types, allowed parent-child
 * relations, the organizational tree and attribute values. It is used both when loading XML and
 * after every modification, so the rules are defined in a single place.</p>
 */
public final class InstitutionValidator
{
    /** Shared message for names: they must read as a name, see {@link Texts#isName(String)}. */
    static final String NAME_RULE = "the name must contain a letter and no special character";

    /**
     * Code pattern for unit types and organizational units. It must stay consistent with
     * {@code institution.xsd}.
     */
    public static final Pattern CODE_PATTERN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.\\-]*");

    private InstitutionValidator()
    {
    }

    /**
     * Validates a complete configuration.
     *
     * @param config configuration to validate
     * @return all detected violations; the list is empty when the configuration is valid
     */
    public static List<String> validate(InstitutionConfig config)
    {
        return validateDetailed(config).stream().map(RuleViolation::message).toList();
    }

    /**
     * Validates a complete configuration and names the broken rule of each violation.
     *
     * @param config configuration to validate
     * @return all detected violations, in the same order as {@link #validate(InstitutionConfig)}
     */
    public static List<RuleViolation> validateDetailed(InstitutionConfig config)
    {
        List<RuleViolation> errors = new ArrayList<>();

        if (Texts.isBlank(config.id()))
        {
            errors.add(new RuleViolation("institution-identifier", "institution", "Institution: identifier required"));
        }

        if (!CODE_PATTERN.matcher(config.code()).matches())
        {
            errors.add(new RuleViolation("institution-code", "institution", "Institution: invalid code"));
        }

        if (!Texts.isName(config.name()))
        {
            errors.add(new RuleViolation("institution-name", "institution", "Institution: " + NAME_RULE));
        }

        validateTypes(config, errors);
        validatePairs(config, errors);
        validateHierarchy(config, errors);

        for (OrganizationalUnit unit : config.units())
        {
            config.findType(unit.typeCode()).ifPresent(type ->
            {
                List<String> messages = new ArrayList<>();
                AttributeValidator.validateValues(label(unit), type, unit.values(), messages);
                messages.forEach(message -> errors.add(new RuleViolation("attribute-value", unitSubject(unit),
                                                                          message)));
            });
        }

        return errors;
    }

    /**
     * Validates a complete configuration and throws when it is invalid.
     *
     * @param config configuration to validate
     * @throws ValidationException containing every detected violation
     */
    public static void validateOrThrow(InstitutionConfig config)
    {
        List<String> errors = validate(config);

        if (!errors.isEmpty())
        {
            throw new ValidationException(errors);
        }
    }

    /**
     * Validates unit type codes, labels, uniqueness and attribute definitions.
     *
     * @param config configuration being validated
     * @param errors list receiving the detected violations
     */
    private static void validateTypes(InstitutionConfig config, List<RuleViolation> errors)
    {
        // Keys are compared without case: two keys that differ only by case would name one concept twice.
        Map<String, String> codes = new HashMap<>();

        for (UnitTypeDefinition type : config.unitTypes())
        {
            if (!CODE_PATTERN.matcher(type.code()).matches())
            {
                errors.add(new RuleViolation("type-code", typeSubject(type), "Type '" + type.code() + "': invalid code"));
            }
            else
            {
                String existing = codes.putIfAbsent(typeKey(type.code()), type.code());

                if (existing != null)
                {
                    errors.add(new RuleViolation("type-unique-key", typeSubject(type),
                                                   duplicateTypeMessage(type.code(), existing)));
                }
            }

            if (!Texts.isName(type.label()))
            {
                errors.add(new RuleViolation("type-label", typeSubject(type), "Type '" + type.code() + "': " + NAME_RULE));
            }

            List<String> definitionErrors = new ArrayList<>();
            AttributeValidator.validateDefinitions(type, definitionErrors);
            definitionErrors.forEach(message -> errors.add(new RuleViolation("attribute-definition",
                                                                             typeSubject(type), message)));
        }
    }

    /**
     * Validates allowed parent-child relations: referenced types must exist, a type cannot be its
     * own parent, relations must be unique, and a relation cannot exist in both directions.
     *
     * @param config configuration being validated
     * @param errors list receiving the detected violations
     */
    private static void validatePairs(InstitutionConfig config, List<RuleViolation> errors)
    {
        Set<AllowedParentChildPair> seen = new HashSet<>();

        for (AllowedParentChildPair pair : config.allowedPairs())
        {
            if (config.findType(pair.parent()).isEmpty())
            {
                errors.add(new RuleViolation("pair-unknown-type", pairSubject(pair),
                    "Allowed relation " + pair.parent() + " → " + pair.child()
                           + ": parent type '" + pair.parent() + "' does not exist"));
            }

            if (config.findType(pair.child()).isEmpty())
            {
                errors.add(new RuleViolation("pair-unknown-type", pairSubject(pair),
                    "Allowed relation " + pair.parent() + " → " + pair.child()
                           + ": child type '" + pair.child() + "' does not exist"));
            }

            // A self pair would let a unit nest under a unit of its own type without limit.
            if (!pair.parent().isEmpty() && pair.parent().equals(pair.child()))
            {
                errors.add(new RuleViolation("pair-self-parent", pairSubject(pair),
                    "Allowed relation " + pair.parent() + " → " + pair.child()
                           + ": a type cannot be its own parent"));
            }

            if (!seen.add(pair))
            {
                errors.add(new RuleViolation("pair-duplicate", pairSubject(pair),
                    "Allowed relation " + pair.parent() + " → " + pair.child() + ": duplicate"));
            }

            // A child type can never contain its own parent type. Report the reverse pair once.
            AllowedParentChildPair reverse = new AllowedParentChildPair(pair.child(), pair.parent());

            if (!pair.parent().equals(pair.child()) && seen.contains(reverse))
            {
                errors.add(new RuleViolation("pair-reverse", pairSubject(pair),
                    "Allowed relation " + pair.parent() + " → " + pair.child()
                           + ": the reverse relation " + pair.child() + " → " + pair.parent() + " already exists"));
            }
        }
    }

    /**
     * Validates the structural rules of the organizational tree.
     *
     * <p>The checks cover unique identifiers and codes, existing types and parents, allowed
     * parent-child relations and absence of cycles.</p>
     *
     * @param config configuration being validated
     * @param errors list receiving the detected violations
     */
    private static void validateHierarchy(InstitutionConfig config, List<RuleViolation> errors)
    {
        Map<String, OrganizationalUnit> unitsById = new HashMap<>();

        for (OrganizationalUnit unit : config.units())
        {
            String label = label(unit);

            if (Texts.isBlank(unit.id()))
            {
                errors.add(new RuleViolation("unit-identifier", unitSubject(unit),
                    "Unit " + label + ": identifier required"));
            }
            else if (unitsById.putIfAbsent(unit.id(), unit) != null)
            {
                errors.add(new RuleViolation("unit-identifier", unitSubject(unit),
                    "Unit " + label + ": duplicate identifier '" + unit.id() + "'"));
            }

            if (!CODE_PATTERN.matcher(unit.code()).matches())
            {
                errors.add(new RuleViolation("unit-code", unitSubject(unit),
                    "Unit " + label + ": invalid code"));
            }

            if (!Texts.isName(unit.name()))
            {
                errors.add(new RuleViolation("unit-name", unitSubject(unit),
                    "Unit " + label + ": " + NAME_RULE));
            }
        }

        validateCodeScopes(config, unitsById, errors);

        for (OrganizationalUnit unit : config.units())
        {
            String label = label(unit);
            var type = config.findType(unit.typeCode());

            if (type.isEmpty())
            {
                errors.add(new RuleViolation("unit-type", unitSubject(unit),
                    "Unit " + label + ": type '" + unit.typeCode() + "' does not exist"));
            }

            if (unit.parentId() == null)
            {
                continue;
            }

            if (unit.parentId().equals(unit.id()))
            {
                errors.add(new RuleViolation("unit-self-parent", unitSubject(unit),
                    "Unit " + label + ": a unit cannot be its own parent"));
                continue;
            }

            OrganizationalUnit parent = unitsById.get(unit.parentId());

            if (parent == null)
            {
                errors.add(new RuleViolation("unit-parent", unitSubject(unit),
                    "Unit " + label + ": parent '" + unit.parentId() + "' does not exist"));
                continue;
            }

            if (type.isPresent()
                && config.findType(parent.typeCode()).isPresent()
                && !config.isAllowed(parent.typeCode(), unit.typeCode()))
            {
                errors.add(new RuleViolation("unit-allowed-relation", unitSubject(unit),
                    "Unit " + label + ": forbidden relation, a unit of type '" + unit.typeCode()
                           + "' cannot have a unit of type '" + parent.typeCode() + "' as parent"));
            }

        }

        detectCycles(unitsById, errors);
    }

    /**
     * Checks that unit codes are unique among the children of one parent.
     *
     * <p>Codes are compared without case. All root units share one scope. The same code may be used
     * again under another parent, for example one {@code L1} level per program.</p>
     *
     * @param config    configuration being validated
     * @param unitsById units indexed by identifier, used to name the parent in the message
     * @param errors    list receiving the detected violations
     */
    private static void validateCodeScopes(InstitutionConfig config, Map<String, OrganizationalUnit> unitsById,
                                           List<RuleViolation> errors)
    {
        Map<String, OrganizationalUnit> seen = new HashMap<>();

        for (OrganizationalUnit unit : config.units())
        {
            if (!CODE_PATTERN.matcher(unit.code()).matches())
            {
                continue;
            }

            String scope = unit.parentId() == null ? "" : unit.parentId();
            OrganizationalUnit existing = seen.putIfAbsent(scope + "\n" + unitCodeKey(unit.code()), unit);

            if (existing != null)
            {
                errors.add(new RuleViolation("unit-code-unique", unitSubject(unit),
                                           duplicateUnitCodeMessage(unit, existing, unitsById.get(unit.parentId()))));
            }
        }
    }

    /**
     * Normalizes a unit code for the uniqueness check.
     *
     * @param code unit code
     * @return the code in lower case, independent of the default locale
     */
    public static String unitCodeKey(String code)
    {
        return code.toLowerCase(Locale.ROOT);
    }

    /**
     * Builds the message for a unit code that is already used under the same parent.
     *
     * @param unit     rejected unit
     * @param existing unit that already uses the code
     * @param parent   common parent, or {@code null} for root units
     * @return a message that names the code, the scope and the existing unit
     */
    public static String duplicateUnitCodeMessage(OrganizationalUnit unit, OrganizationalUnit existing,
                                                  OrganizationalUnit parent)
    {
        String scope = parent == null ? "among the root units" : "under " + label(parent);

        return "Unit " + label(unit) + ": duplicate code '" + unit.code() + "' " + scope
               + ", already used by " + label(existing);
    }

    /**
     * Detects parent cycles and reports each cycle once.
     *
     * @param unitsById units indexed by identifier
     * @param errors    list receiving the detected violations
     */
    private static void detectCycles(Map<String, OrganizationalUnit> unitsById, List<RuleViolation> errors)
    {
        Set<String> reported = new HashSet<>();

        for (OrganizationalUnit start : unitsById.values())
        {
            Set<String> visited = new HashSet<>();
            OrganizationalUnit current = start;

            while (current != null
                   && current.parentId() != null
                   && !current.parentId().equals(current.id()))
            {
                if (!visited.add(current.id()))
                {
                    if (reported.add(current.id()))
                    {
                        errors.add(new RuleViolation("hierarchy-cycle", unitSubject(current),
                                                   "Cycle detected in the hierarchy at unit " + label(current)));
                    }

                    reported.addAll(visited);
                    break;
                }

                current = unitsById.get(current.parentId());
            }
        }
    }

    /**
     * Normalizes a unit type key for the uniqueness check.
     *
     * @param code unit type code
     * @return the code in lower case, independent of the default locale
     */
    public static String typeKey(String code)
    {
        return code.toLowerCase(Locale.ROOT);
    }

    /**
     * Builds the message for a duplicated unit type key.
     *
     * @param code     rejected code
     * @param existing code already present in the configuration
     * @return a message that names both keys
     */
    public static String duplicateTypeMessage(String code, String existing)
    {
        String suffix = code.equals(existing) ? "" : " (same key as '" + existing + "')";

        return "Type '" + code + "': duplicate type key" + suffix;
    }

    private static String unitSubject(OrganizationalUnit unit)
    {
        return "unit:" + unit.id();
    }

    private static String typeSubject(UnitTypeDefinition type)
    {
        return "type:" + type.code();
    }

    private static String pairSubject(AllowedParentChildPair pair)
    {
        return "pair:" + pair.parent() + ">" + pair.child();
    }

    private static String label(OrganizationalUnit unit)
    {
        return "'" + unit.name() + "' (" + unit.code() + ")";
    }
}
