package com.dess.institution.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @brief Differences between two institution configurations.
 *
 * <p>Units are matched by identifier and types by code. Element order, attribute definition order
 * and attribute value order are ignored, so two files that differ only in formatting give an empty
 * diff. A unit that keeps its identifier but changes a field, its parent or a value is listed as
 * changed, not as removed and added.</p>
 *
 * @param infoChanged  {@code true} when the institution code, name or description differ
 * @param addedTypes   types present only in the new configuration
 * @param removedTypes types present only in the old configuration
 * @param changedTypes types present in both with a different label, description, state or attributes
 * @param addedPairs   allowed relations present only in the new configuration
 * @param removedPairs allowed relations present only in the old configuration
 * @param addedUnits   units present only in the new configuration
 * @param removedUnits units present only in the old configuration
 * @param changedUnits units present in both with different content, as found in the new configuration
 */
public record ConfigurationDiff(
    boolean infoChanged,
    List<UnitTypeDefinition> addedTypes,
    List<UnitTypeDefinition> removedTypes,
    List<UnitTypeDefinition> changedTypes,
    List<AllowedParentChildPair> addedPairs,
    List<AllowedParentChildPair> removedPairs,
    List<OrganizationalUnit> addedUnits,
    List<OrganizationalUnit> removedUnits,
    List<OrganizationalUnit> changedUnits)
{
    /**
     * Copies every list so the diff is immutable.
     */
    public ConfigurationDiff
    {
        addedTypes = List.copyOf(addedTypes);
        removedTypes = List.copyOf(removedTypes);
        changedTypes = List.copyOf(changedTypes);
        addedPairs = List.copyOf(addedPairs);
        removedPairs = List.copyOf(removedPairs);
        addedUnits = List.copyOf(addedUnits);
        removedUnits = List.copyOf(removedUnits);
        changedUnits = List.copyOf(changedUnits);
    }

    /**
     * Compares two configurations.
     *
     * @param before current configuration
     * @param after  proposed configuration
     * @return the differences; {@link #isEmpty()} is {@code true} when both hold the same data
     */
    public static ConfigurationDiff between(InstitutionConfig before, InstitutionConfig after)
    {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");

        boolean infoChanged = !before.code().equals(after.code())
                              || !before.name().equals(after.name())
                              || !Objects.equals(before.description(), after.description());

        Map<String, UnitTypeDefinition> oldTypes = index(before.unitTypes(), UnitTypeDefinition::code);
        Map<String, UnitTypeDefinition> newTypes = index(after.unitTypes(), UnitTypeDefinition::code);
        List<UnitTypeDefinition> changedTypes = new ArrayList<>();

        for (UnitTypeDefinition type : after.unitTypes())
        {
            UnitTypeDefinition old = oldTypes.get(type.code());

            if (old != null && !sameType(old, type))
            {
                changedTypes.add(type);
            }
        }

        Map<String, OrganizationalUnit> oldUnits = index(before.units(), OrganizationalUnit::id);
        Map<String, OrganizationalUnit> newUnits = index(after.units(), OrganizationalUnit::id);
        List<OrganizationalUnit> changedUnits = new ArrayList<>();

        for (OrganizationalUnit unit : after.units())
        {
            OrganizationalUnit old = oldUnits.get(unit.id());

            // Record equality compares the value map without regard to order.
            if (old != null && !old.equals(unit))
            {
                changedUnits.add(unit);
            }
        }

        Set<AllowedParentChildPair> oldPairs = new HashSet<>(before.allowedPairs());
        Set<AllowedParentChildPair> newPairs = new HashSet<>(after.allowedPairs());

        return new ConfigurationDiff(
            infoChanged,
            after.unitTypes().stream().filter(type -> !oldTypes.containsKey(type.code())).toList(),
            before.unitTypes().stream().filter(type -> !newTypes.containsKey(type.code())).toList(),
            changedTypes,
            after.allowedPairs().stream().filter(pair -> !oldPairs.contains(pair)).toList(),
            before.allowedPairs().stream().filter(pair -> !newPairs.contains(pair)).toList(),
            after.units().stream().filter(unit -> !oldUnits.containsKey(unit.id())).toList(),
            before.units().stream().filter(unit -> !newUnits.containsKey(unit.id())).toList(),
            changedUnits
        );
    }

    /**
     * Indicates whether both configurations hold the same data.
     *
     * @return {@code true} when nothing was added, removed or changed
     */
    public boolean isEmpty()
    {
        return !infoChanged
               && addedTypes.isEmpty() && removedTypes.isEmpty() && changedTypes.isEmpty()
               && addedPairs.isEmpty() && removedPairs.isEmpty()
               && addedUnits.isEmpty() && removedUnits.isEmpty() && changedUnits.isEmpty();
    }

    /**
     * Summarizes the diff in one line, for messages and logs.
     *
     * @return for example {@code "2 units added, 1 unit removed"}, or {@code "no change"}
     */
    public String summary()
    {
        List<String> parts = new ArrayList<>();

        if (infoChanged)
        {
            parts.add("institution details changed");
        }

        count(parts, addedTypes.size(), "type", "added");
        count(parts, removedTypes.size(), "type", "removed");
        count(parts, changedTypes.size(), "type", "changed");
        count(parts, addedPairs.size(), "relation", "added");
        count(parts, removedPairs.size(), "relation", "removed");
        count(parts, addedUnits.size(), "unit", "added");
        count(parts, removedUnits.size(), "unit", "removed");
        count(parts, changedUnits.size(), "unit", "changed");

        return parts.isEmpty() ? "no change" : String.join(", ", parts);
    }

    private static void count(List<String> parts, int count, String noun, String verb)
    {
        if (count > 0)
        {
            parts.add(count + " " + noun + (count == 1 ? "" : "s") + " " + verb);
        }
    }

    private static boolean sameType(UnitTypeDefinition a, UnitTypeDefinition b)
    {
        return a.label().equals(b.label())
               && Objects.equals(a.description(), b.description())
               && a.active() == b.active()
               && new HashSet<>(a.attributes()).equals(new HashSet<>(b.attributes()));
    }

    private static <T> Map<String, T> index(List<T> items, java.util.function.Function<T, String> key)
    {
        Map<String, T> map = new LinkedHashMap<>();

        for (T item : items)
        {
            map.putIfAbsent(key.apply(item), item);
        }

        return map;
    }
}
