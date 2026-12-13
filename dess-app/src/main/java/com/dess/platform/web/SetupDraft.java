package com.dess.platform.web;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.AttributeValue;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * @brief Institution structure being prepared in the setup pages, before it is saved.
 *
 * <p>It holds the institution details, the unit types with their attributes and the allowed
 * relations. In edit mode it starts from the current configuration and keeps its units, so
 * saving it changes only the structure. Nothing is saved until {@link #toConfig()} is passed to
 * the institution service.</p>
 */
public final class SetupDraft
{
    /** Same pattern as the institution schema and validator. */
    static final Pattern CODE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.\\-]*");

    /** Same pattern as the {@code Key} type of the schema. */
    static final Pattern KEY = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

    private static final String CODE_HELP = "Use letters, digits, _, . or -, starting with a letter or digit.";

    private final InstitutionConfig base;
    private final String id;
    private String code;
    private String name;
    private String description;
    private final List<UnitTypeDefinition> types = new ArrayList<>();
    private final Set<AllowedParentChildPair> pairs = new LinkedHashSet<>();

    private SetupDraft(InstitutionConfig base)
    {
        this.base = base;
        this.id = base == null ? UUID.randomUUID().toString() : base.id();

        if (base != null)
        {
            code = base.code();
            name = base.name();
            description = base.description();
            types.addAll(base.unitTypes());
            pairs.addAll(base.allowedPairs());
        }
    }

    /**
     * Starts a draft for a first setup.
     *
     * @return an empty draft
     */
    public static SetupDraft create()
    {
        return new SetupDraft(null);
    }

    /**
     * Starts a draft that edits the current structure.
     *
     * @param current configuration in use
     * @return a draft holding the current details, types and relations
     */
    public static SetupDraft edit(InstitutionConfig current)
    {
        return new SetupDraft(Objects.requireNonNull(current, "current"));
    }

    /**
     * Indicates whether the draft edits an existing institution.
     *
     * @return {@code true} in edit mode, {@code false} for a first setup
     */
    public boolean editing()
    {
        return base != null;
    }

    /**
     * Sets the institution details.
     *
     * @param newCode        institution code
     * @param newName        institution name
     * @param newDescription optional description
     * @return field errors keyed by field id; empty when the details are accepted
     */
    public Map<String, String> setInfo(String newCode, String newName, String newDescription)
    {
        Map<String, String> errors = new LinkedHashMap<>();

        if (newName == null || newName.isBlank())
        {
            errors.put("setup-name", "Enter the institution name.");
        }

        if (newCode == null || !CODE.matcher(newCode).matches())
        {
            errors.put("setup-code", CODE_HELP);
        }

        if (errors.isEmpty())
        {
            code = newCode;
            name = newName.strip();
            description = newDescription == null || newDescription.isBlank() ? null : newDescription.strip();
        }

        return errors;
    }

    /**
     * Replaces the types and relations with those of a template. Units are not copied.
     *
     * @param template configuration read from a bundled example
     */
    public void useTemplate(InstitutionConfig template)
    {
        types.clear();
        types.addAll(template.unitTypes());
        pairs.clear();
        pairs.addAll(template.allowedPairs());
    }

    /**
     * Adds a unit type without attributes.
     *
     * @param typeCode  type key
     * @param typeLabel display label
     * @return field errors keyed by field id; empty when the type was added
     */
    public Map<String, String> addType(String typeCode, String typeLabel)
    {
        Map<String, String> errors = new LinkedHashMap<>();

        if (typeLabel == null || typeLabel.isBlank())
        {
            errors.put("type-label", "Enter a name.");
        }

        if (typeCode == null || !CODE.matcher(typeCode).matches())
        {
            errors.put("type-code", CODE_HELP);
        }
        else if (findType(typeCode) != null)
        {
            errors.put("type-code", "The code '" + typeCode + "' is already used.");
        }

        if (errors.isEmpty())
        {
            types.add(UnitTypeDefinition.of(typeCode, typeLabel.strip()));
        }

        return errors;
    }

    /**
     * Removes a unit type and the relations that name it.
     *
     * @param typeCode type key
     */
    public void removeType(String typeCode)
    {
        types.removeIf(type -> type.code().equals(typeCode));
        pairs.removeIf(pair -> pair.parent().equals(typeCode) || pair.child().equals(typeCode));
    }

    /**
     * Adds an attribute to a unit type.
     *
     * @param typeCode  type key
     * @param key       attribute key
     * @param label     attribute label
     * @param dataType  name of an {@link AttributeType}
     * @param required  {@code true} when every unit of the type must have a value
     * @return field errors keyed by field id; empty when the attribute was added
     */
    public Map<String, String> addAttribute(String typeCode, String key, String label, String dataType,
                                            boolean required)
    {
        Map<String, String> errors = new LinkedHashMap<>();
        UnitTypeDefinition type = exactType(typeCode);

        if (type == null)
        {
            errors.put("form", "This unit type no longer exists.");
            return errors;
        }

        if (label == null || label.isBlank())
        {
            errors.put("attr-label", "Enter a name.");
        }

        if (key == null || !KEY.matcher(key).matches())
        {
            errors.put("attr-key", "Use letters, digits or _, starting with a letter.");
        }
        else if (type.attributes().stream().anyMatch(a -> a.key().equalsIgnoreCase(key)))
        {
            errors.put("attr-key", "The key '" + key + "' is already used by this type.");
        }

        AttributeType attributeType = attributeType(dataType);

        if (attributeType == null)
        {
            errors.put("attr-type", "Choose a value type.");
        }

        if (errors.isEmpty())
        {
            List<AttributeDefinition> attributes = new ArrayList<>(type.attributes());
            attributes.add(AttributeDefinition.of(key, label.strip(), attributeType, required));
            replaceType(type.withAttributes(attributes));
        }

        return errors;
    }

    /**
     * Removes an attribute from a unit type. In edit mode the values of existing units are dropped
     * when the draft is saved.
     *
     * @param typeCode type key
     * @param key      attribute key
     */
    public void removeAttribute(String typeCode, String key)
    {
        UnitTypeDefinition type = exactType(typeCode);

        if (type != null)
        {
            replaceType(type.withAttributes(type.attributes().stream()
                                                .filter(attribute -> !attribute.key().equals(key))
                                                .toList()));
        }
    }

    /**
     * Replaces the allowed relations with the checked cells of the matrix.
     *
     * <p>Values are {@code PARENT>CHILD}. Unknown types and self pairs are ignored, so a forged form
     * cannot add them. When both directions of one pair are checked, the relations are not changed.</p>
     *
     * @param checked checked cell values, or {@code null} when none is checked
     * @return form errors; empty when the relations were replaced
     */
    public Map<String, String> setPairs(List<String> checked)
    {
        Set<AllowedParentChildPair> next = new LinkedHashSet<>();

        for (String value : checked == null ? List.<String>of() : checked)
        {
            int separator = value == null ? -1 : value.indexOf('>');

            if (separator <= 0)
            {
                continue;
            }

            String parent = value.substring(0, separator);
            String child = value.substring(separator + 1);

            if (!parent.equals(child) && exactType(parent) != null && exactType(child) != null)
            {
                next.add(new AllowedParentChildPair(parent, child));
            }
        }

        for (AllowedParentChildPair pair : next)
        {
            if (next.contains(new AllowedParentChildPair(pair.child(), pair.parent())))
            {
                return Map.of("form", label(pair.parent()) + " and " + label(pair.child())
                                      + " cannot contain each other. Keep one direction only.");
            }
        }

        pairs.clear();
        pairs.addAll(next);

        return Map.of();
    }

    /**
     * Builds the configuration to save.
     *
     * <p>In edit mode the existing units are kept. Values of removed attributes are dropped; the
     * service rejects the result if a removed type or relation is still used.</p>
     *
     * @return the candidate configuration
     */
    public InstitutionConfig toConfig()
    {
        List<OrganizationalUnit> units = new ArrayList<>();

        if (base != null)
        {
            for (OrganizationalUnit unit : base.units())
            {
                UnitTypeDefinition type = exactType(unit.typeCode());
                Map<String, AttributeValue> values = new LinkedHashMap<>(unit.values());

                if (type != null)
                {
                    values.keySet().removeIf(key -> type.findAttribute(key).isEmpty());
                }

                units.add(unit.withValues(values));
            }
        }

        return new InstitutionConfig(id, code, name, description, types, new ArrayList<>(pairs), units);
    }

    /**
     * Returns the configuration this draft started from.
     *
     * @return the current configuration in edit mode, or {@code null} for a first setup
     */
    public InstitutionConfig base()
    {
        return base;
    }

    public String getCode()
    {
        return code;
    }

    public String getName()
    {
        return name;
    }

    public String getDescription()
    {
        return description;
    }

    public List<UnitTypeDefinition> getTypes()
    {
        return List.copyOf(types);
    }

    public Set<AllowedParentChildPair> getPairs()
    {
        return Set.copyOf(pairs);
    }

    /**
     * Indicates whether the details step is complete.
     *
     * @return {@code true} when a code and a name are set
     */
    public boolean hasInfo()
    {
        return code != null && name != null;
    }

    private void replaceType(UnitTypeDefinition updated)
    {
        types.replaceAll(type -> type.code().equals(updated.code()) ? updated : type);
    }

    private UnitTypeDefinition exactType(String typeCode)
    {
        return types.stream().filter(type -> type.code().equals(typeCode)).findFirst().orElse(null);
    }

    private UnitTypeDefinition findType(String typeCode)
    {
        String key = typeCode.toLowerCase(Locale.ROOT);

        return types.stream().filter(type -> type.code().toLowerCase(Locale.ROOT).equals(key)).findFirst().orElse(null);
    }

    private String label(String typeCode)
    {
        UnitTypeDefinition type = exactType(typeCode);

        return type == null ? typeCode : type.label();
    }

    private static AttributeType attributeType(String name)
    {
        for (AttributeType type : AttributeType.values())
        {
            if (type.name().equals(name))
            {
                return type;
            }
        }

        return null;
    }
}
