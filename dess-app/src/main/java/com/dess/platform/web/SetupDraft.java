package com.dess.platform.web;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.AttributeValue;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.Texts;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.shared.i18n.Messages;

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

    private final InstitutionConfig base;
    private final String id;
    private String code;
    private String name;
    private String description;
    private final List<UnitTypeDefinition> types = new ArrayList<>();
    private final Set<AllowedParentChildPair> pairs = new LinkedHashSet<>();
    private String template;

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

        if (!Texts.isName(newName))
        {
            errors.put("setup-name", Messages.get("setup.error.name"));
        }

        if (newCode == null || !CODE.matcher(newCode).matches())
        {
            errors.put("setup-code", Messages.get("setup.error.code"));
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
     * Sets the institution details. The code is derived from the name the first time and then kept,
     * so a later rename does not change the identifier stored in the XML file.
     *
     * @param newName        institution name
     * @param newDescription optional description
     * @return field errors keyed by field id; empty when the details are accepted
     */
    public Map<String, String> setInfo(String newName, String newDescription)
    {
        return setInfo(code == null ? Codes.code(newName, List.of()) : code, newName, newDescription);
    }

    /**
     * Removes every type and relation, for example to stop using a template. Refused while units
     * exist, because they need their types.
     *
     * @return form errors; empty when the structure was cleared
     */
    public Map<String, String> clearStructure()
    {
        if (base != null && !base.units().isEmpty())
        {
            return Map.of("form", Messages.get("setup.error.clearWithUnits"));
        }

        types.clear();
        pairs.clear();
        template = null;

        return Map.of();
    }

    /**
     * Replaces the types and relations with those of a template. Units are not copied.
     *
     * @param key      template key, kept so the page shows the template in use (INST-1)
     * @param template configuration read from a bundled example
     */
    public void useTemplate(String key, InstitutionConfig template)
    {
        types.clear();
        types.addAll(template.unitTypes());
        pairs.clear();
        pairs.addAll(template.allowedPairs());
        this.template = key;
    }

    /**
     * @return key of the template the structure comes from, or {@code null} when none was used
     */
    public String getTemplate()
    {
        return template;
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

        if (!Texts.isName(typeLabel))
        {
            errors.put("type-label", Messages.get("setup.error.typeName"));
        }

        if (typeCode == null || !CODE.matcher(typeCode).matches())
        {
            errors.put("type-code", Messages.get("setup.error.code"));
        }
        else if (findType(typeCode) != null)
        {
            errors.put("type-code", Messages.get("setup.error.codeTaken", typeCode));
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
            errors.put("form", Messages.get("setup.error.typeGone"));
            return errors;
        }

        if (!Texts.isName(label))
        {
            errors.put("attr-label", Messages.get("setup.error.attrName"));
        }

        if (key == null || !KEY.matcher(key).matches())
        {
            errors.put("attr-key", Messages.get("setup.error.attrKey"));
        }
        else if (type.attributes().stream().anyMatch(a -> a.key().equalsIgnoreCase(key)))
        {
            errors.put("attr-key", Messages.get("setup.error.attrKeyTaken", key));
        }

        AttributeType attributeType = attributeType(dataType);

        if (attributeType == null)
        {
            errors.put("attr-type", Messages.get("setup.error.attrType"));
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
     * Adds a text attribute with a key derived from its name.
     *
     * @param typeCode type key
     * @param label    attribute name
     * @param required {@code true} when every unit of the type must have a value
     * @return field errors keyed by field id; empty when the attribute was added
     */
    public Map<String, String> addAttribute(String typeCode, String label, boolean required)
    {
        UnitTypeDefinition type = exactType(typeCode);
        String key = Codes.key(label, type == null ? List.of()
            : type.attributes().stream().map(AttributeDefinition::key).toList());

        return addAttribute(typeCode, key, label, AttributeType.TEXT.name(), required);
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
     * Adds a unit type placed directly under another one. The relation is created at the same time.
     *
     * @param parentCode parent type key, or {@code null} for a type without parent
     * @param typeCode   new type key
     * @param typeLabel  new type name
     * @return field errors keyed by field id; empty when the type was added
     */
    public Map<String, String> addChildType(String parentCode, String typeCode, String typeLabel)
    {
        if (parentCode != null && exactType(parentCode) == null)
        {
            return Map.of("form", Messages.get("setup.error.typeGone"));
        }

        Map<String, String> errors = addType(typeCode, typeLabel);

        if (errors.isEmpty() && parentCode != null)
        {
            pairs.add(new AllowedParentChildPair(parentCode, typeCode));
        }

        return errors;
    }

    /**
     * Adds a unit type with a code derived from its name, placed under another type.
     *
     * @param parentCode parent type key, or {@code null} for a type without parent
     * @param typeLabel  new type name
     * @return field errors keyed by field id; empty when the type was added
     */
    public Map<String, String> addChildType(String parentCode, String typeLabel)
    {
        String typeCode = Codes.code(typeLabel, types.stream().map(UnitTypeDefinition::code).toList());

        return addChildType(parentCode, typeCode, typeLabel);
    }

    /**
     * Returns the code of the type added last.
     *
     * @return a type code, or {@code null} when there is no type
     */
    public String lastTypeCode()
    {
        return types.isEmpty() ? null : types.get(types.size() - 1).code();
    }

    /**
     * Renames a unit type.
     *
     * @param typeCode  type key
     * @param typeLabel new name
     * @return field errors keyed by field id; empty when the type was renamed
     */
    public Map<String, String> renameType(String typeCode, String typeLabel)
    {
        UnitTypeDefinition type = exactType(typeCode);

        if (type == null)
        {
            return Map.of("form", Messages.get("setup.error.typeGone"));
        }

        if (!Texts.isName(typeLabel))
        {
            return Map.of("type-label", Messages.get("setup.error.typeName"));
        }

        replaceType(type.withLabelAndDescription(typeLabel.strip(), type.description()));

        return Map.of();
    }

    /**
     * Replaces the types that one type can contain directly.
     *
     * @param parentCode parent type key
     * @param childCodes child type keys; unknown keys and the type itself are ignored
     * @return form errors; empty when the relations were replaced
     */
    public Map<String, String> setChildren(String parentCode, List<String> childCodes)
    {
        if (exactType(parentCode) == null)
        {
            return Map.of("form", Messages.get("setup.error.typeGone"));
        }

        List<String> values = new ArrayList<>();

        for (AllowedParentChildPair pair : pairs)
        {
            if (!pair.parent().equals(parentCode))
            {
                values.add(pair.parent() + ">" + pair.child());
            }
        }

        for (String child : childCodes == null ? List.<String>of() : childCodes)
        {
            values.add(parentCode + ">" + child);
        }

        return setPairs(values);
    }

    /**
     * Returns the types that may contain a type directly.
     *
     * @param typeCode type key
     * @return parent type keys, in relation order
     */
    public List<String> parentsOf(String typeCode)
    {
        return pairs.stream().filter(pair -> pair.child().equals(typeCode))
                    .map(AllowedParentChildPair::parent).toList();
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
                return Map.of("form", Messages.get("setup.error.reverse", label(pair.parent()), label(pair.child())));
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
     * Returns the allowed relations in the order they were added.
     *
     * @return the relations
     */
    public List<AllowedParentChildPair> getPairList()
    {
        return List.copyOf(pairs);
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
