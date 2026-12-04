package com.dess.platform.web;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * @brief Architecture being prepared in the setup assistant, before it is applied.
 *
 * <p>It holds the institution details, the unit types, the allowed relations and the new root
 * units. In edit mode it starts from the current configuration and keeps its existing units, so
 * applying it changes only the architecture. Nothing is saved until {@link #toConfig()} is passed
 * to the institution service.</p>
 */
public final class SetupDraft
{
    /** Same pattern as the institution schema and validator. */
    static final Pattern CODE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.\\-]*");

    private final InstitutionConfig base;
    private final String id;
    private String code;
    private String name;
    private String description;
    private final List<UnitTypeDefinition> types = new ArrayList<>();
    private final Set<AllowedParentChildPair> pairs = new LinkedHashSet<>();
    private final List<OrganizationalUnit> newRoots = new ArrayList<>();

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
     * Starts a draft that edits the current architecture.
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
        Map<String, String> errors = new java.util.LinkedHashMap<>();

        if (newCode == null || !CODE.matcher(newCode).matches())
        {
            errors.put("setup-code", "Enter a code: a letter or digit, then letters, digits, _, . or -.");
        }

        if (newName == null || newName.isBlank())
        {
            errors.put("setup-name", "Enter the institution name.");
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
        newRoots.clear();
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
        Map<String, String> errors = new java.util.LinkedHashMap<>();

        if (typeCode == null || !CODE.matcher(typeCode).matches())
        {
            errors.put("type-code", "Enter a code: a letter or digit, then letters, digits, _, . or -.");
        }
        else if (findType(typeCode) != null)
        {
            errors.put("type-code", "The key '" + typeCode + "' is already used by type '"
                                    + findType(typeCode).code() + "'.");
        }

        if (typeLabel == null || typeLabel.isBlank())
        {
            errors.put("type-label", "Enter a label.");
        }

        if (errors.isEmpty())
        {
            types.add(UnitTypeDefinition.of(typeCode, typeLabel.strip()));
        }

        return errors;
    }

    /**
     * Removes a unit type, the relations that name it and the new root units that use it.
     *
     * @param typeCode type key
     */
    public void removeType(String typeCode)
    {
        types.removeIf(type -> type.code().equals(typeCode));
        pairs.removeIf(pair -> pair.parent().equals(typeCode) || pair.child().equals(typeCode));
        newRoots.removeIf(unit -> unit.typeCode().equals(typeCode));
    }

    /**
     * Replaces the allowed relations with the checked cells of the matrix.
     *
     * <p>Values are {@code PARENT>CHILD}. Unknown types and self pairs are ignored, so a forged form
     * cannot add them.</p>
     *
     * @param checked checked cell values, or {@code null} when none is checked
     */
    public void setPairs(List<String> checked)
    {
        pairs.clear();

        if (checked == null)
        {
            return;
        }

        for (String value : checked)
        {
            int separator = value == null ? -1 : value.indexOf('>');

            if (separator <= 0)
            {
                continue;
            }

            String parent = value.substring(0, separator);
            String child = value.substring(separator + 1);

            if (!parent.equals(child) && hasType(parent) && hasType(child))
            {
                pairs.add(new AllowedParentChildPair(parent, child));
            }
        }
    }

    /**
     * Adds a new root unit.
     *
     * @param unitCode unit code
     * @param unitName unit name
     * @param typeCode type key
     * @return field errors keyed by field id; empty when the unit was added
     */
    public Map<String, String> addRoot(String unitCode, String unitName, String typeCode)
    {
        Map<String, String> errors = new java.util.LinkedHashMap<>();

        if (unitName == null || unitName.isBlank())
        {
            errors.put("root-name", "Enter a name.");
        }

        if (unitCode == null || !CODE.matcher(unitCode).matches())
        {
            errors.put("root-code", "Enter a code: a letter or digit, then letters, digits, _, . or -.");
        }
        else if (rootCodeTaken(unitCode))
        {
            errors.put("root-code", "A root unit already uses the code '" + unitCode + "'.");
        }

        if (!hasType(typeCode))
        {
            errors.put("root-type", "Choose a unit type.");
        }

        if (errors.isEmpty())
        {
            newRoots.add(new OrganizationalUnit(UUID.randomUUID().toString(), unitCode, unitName.strip(), null,
                                                typeCode, null, true, Map.of()));
        }

        return errors;
    }

    /**
     * Removes a new root unit.
     *
     * @param unitId identifier of the new unit
     */
    public void removeRoot(String unitId)
    {
        newRoots.removeIf(unit -> unit.id().equals(unitId));
    }

    /**
     * Builds the configuration to apply.
     *
     * <p>In edit mode the existing units are kept unchanged; the service rejects the result if a
     * removed type or relation is still used.</p>
     *
     * @return the candidate configuration
     */
    public InstitutionConfig toConfig()
    {
        List<OrganizationalUnit> units = new ArrayList<>(base == null ? List.of() : base.units());
        units.addAll(newRoots);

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

    public List<OrganizationalUnit> getNewRoots()
    {
        return List.copyOf(newRoots);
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

    private boolean hasType(String typeCode)
    {
        return types.stream().anyMatch(type -> type.code().equals(typeCode));
    }

    private UnitTypeDefinition findType(String typeCode)
    {
        String key = typeCode.toLowerCase(Locale.ROOT);

        return types.stream().filter(type -> type.code().toLowerCase(Locale.ROOT).equals(key)).findFirst().orElse(null);
    }

    private boolean rootCodeTaken(String unitCode)
    {
        String key = unitCode.toLowerCase(Locale.ROOT);
        List<OrganizationalUnit> roots = new ArrayList<>(newRoots);

        if (base != null)
        {
            base.units().stream().filter(OrganizationalUnit::isRoot).forEach(roots::add);
        }

        return roots.stream().anyMatch(unit -> unit.code().toLowerCase(Locale.ROOT).equals(key));
    }
}
