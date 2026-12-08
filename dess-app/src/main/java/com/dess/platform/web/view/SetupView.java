package com.dess.platform.web.view;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.UnitTypeDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @brief Page model of the institution setup pages.
 *
 * <p>Three steps: details, unit types (with their attributes) and relations. The same page
 * creates the institution on first launch and edits its structure later.</p>
 */
public final class SetupView implements PageView
{
    /** Step labels, in order. */
    public static final List<String> STEP_LABELS = List.of("Institution", "Unit types", "Relations");

    /**
     * @brief One entry of the step list.
     *
     * @param number  step number, from 1
     * @param label   step label
     * @param current {@code true} for the step being shown
     */
    public record Step(int number, String label, boolean current)
    {
    }

    /**
     * @brief One unit type in the types step.
     *
     * @param code       type key
     * @param label      display label
     * @param attributes attribute names, comma separated, or an empty string
     * @param usedBy     number of existing units of this type
     * @param selected   {@code true} when its attributes are shown
     */
    public record TypeRow(String code, String label, String attributes, long usedBy, boolean selected)
    {
    }

    /**
     * @brief One attribute of the selected type.
     *
     * @param key       attribute key
     * @param label     attribute label
     * @param valueType value type, in lower case
     * @param required  {@code true} when a value is required
     */
    public record AttributeRow(String key, String label, String valueType, boolean required)
    {
    }

    /**
     * @brief One cell of the relation matrix.
     *
     * @param value      form value {@code PARENT>CHILD}
     * @param childLabel label of the child type
     * @param checked    {@code true} when the relation is allowed
     * @param self       {@code true} on the diagonal, where a relation is never allowed
     * @param reverse    {@code true} when the opposite relation is allowed, so this one is not possible
     * @param inUse      {@code true} when existing units rely on the relation, so it cannot be removed
     */
    public record Cell(String value, String childLabel, boolean checked, boolean self, boolean reverse,
                       boolean inUse)
    {
        /**
         * Returns the form value of the opposite cell, used to update the matrix in the browser.
         *
         * @return {@code CHILD>PARENT}
         */
        public String reverseValue()
        {
            int separator = value.indexOf('>');

            return value.substring(separator + 1) + ">" + value.substring(0, separator);
        }
    }

    /**
     * @brief One row of the relation matrix.
     *
     * @param parentLabel parent type label
     * @param cells       one cell per child type, in type order
     */
    public record MatrixRow(String parentLabel, List<Cell> cells)
    {
    }

    private final PageChrome chrome;
    private final int step;
    private final boolean editing;
    private final String code;
    private final String name;
    private final String description;
    private final List<Step> steps;
    private final List<TypeRow> types;
    private final String selectedType;
    private final String selectedTypeLabel;
    private final List<AttributeRow> attributes;
    private final List<Option> valueTypes;
    private final List<MatrixRow> matrix;
    private final List<Option> templates;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final List<String> problems;

    /**
     * Builds the page model.
     *
     * @param step         step to show, from 1 to 3
     * @param editing      {@code true} when the institution already exists
     * @param code         institution code in the draft
     * @param name         institution name in the draft
     * @param description  institution description in the draft
     * @param typeList     unit types in the draft
     * @param pairs        allowed relations in the draft
     * @param base         current configuration, or {@code null} for a first setup
     * @param selectedType code of the type whose attributes are shown, or {@code null}
     * @param templates    template options
     * @param form         submitted values to show again
     * @param errors       field errors keyed by field id, plus {@code form} for a form-level message
     * @param problems     rule problems that stopped the last save or import
     */
    public SetupView(int step, boolean editing, String code, String name, String description,
                     List<UnitTypeDefinition> typeList, Set<AllowedParentChildPair> pairs,
                     InstitutionConfig base, String selectedType, List<Option> templates,
                     Map<String, String> form, Map<String, String> errors, List<String> problems)
    {
        this.chrome = PageChrome.builder(editing ? "Edit structure" : "Set up the institution",
                                         "Institution", "institution", "/WEB-INF/views/institution/setup.jsp")
                                .breadcrumb("Institution", "/app/institution")
                                .writable(true)
                                .build();
        this.step = step;
        this.editing = editing;
        this.code = code;
        this.name = name;
        this.description = description;
        this.templates = List.copyOf(templates);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.problems = List.copyOf(problems);

        List<Step> stepList = new ArrayList<>();

        for (int index = 0; index < STEP_LABELS.size(); index++)
        {
            stepList.add(new Step(index + 1, STEP_LABELS.get(index), index + 1 == step));
        }

        this.steps = List.copyOf(stepList);

        List<TypeRow> typeRows = new ArrayList<>();
        List<MatrixRow> rows = new ArrayList<>();
        UnitTypeDefinition selected = null;

        for (UnitTypeDefinition type : typeList)
        {
            long usedBy = base == null ? 0
                : base.units().stream().filter(unit -> unit.typeCode().equals(type.code())).count();
            boolean isSelected = type.code().equals(selectedType);
            String attributeNames = String.join(", ", type.attributes().stream()
                                                          .map(AttributeDefinition::label).toList());
            typeRows.add(new TypeRow(type.code(), type.label(), attributeNames, usedBy, isSelected));

            if (isSelected)
            {
                selected = type;
            }

            List<Cell> cells = new ArrayList<>();

            for (UnitTypeDefinition child : typeList)
            {
                AllowedParentChildPair pair = new AllowedParentChildPair(type.code(), child.code());
                AllowedParentChildPair opposite = new AllowedParentChildPair(child.code(), type.code());
                cells.add(new Cell(type.code() + ">" + child.code(), child.label(), pairs.contains(pair),
                                   type.code().equals(child.code()), pairs.contains(opposite),
                                   inUse(base, pair)));
            }

            rows.add(new MatrixRow(type.label(), List.copyOf(cells)));
        }

        this.types = List.copyOf(typeRows);
        this.matrix = List.copyOf(rows);
        this.selectedType = selected == null ? null : selected.code();
        this.selectedTypeLabel = selected == null ? null : selected.label();
        this.attributes = selected == null
            ? List.of()
            : selected.attributes().stream()
                      .map(a -> new AttributeRow(a.key(), a.label(), lower(a.type()), a.required()))
                      .toList();

        List<Option> options = new ArrayList<>();

        for (AttributeType type : AttributeType.values())
        {
            options.add(Option.of(type.name(), lower(type), type.name().equals(form.get("attrType"))));
        }

        this.valueTypes = List.copyOf(options);
    }

    private static String lower(AttributeType type)
    {
        return type.name().toLowerCase(Locale.ROOT);
    }

    private static boolean inUse(InstitutionConfig base, AllowedParentChildPair pair)
    {
        if (base == null)
        {
            return false;
        }

        return base.units().stream().anyMatch(unit -> unit.typeCode().equals(pair.child())
            && unit.parentId() != null
            && base.findUnit(unit.parentId()).map(parent -> parent.typeCode().equals(pair.parent())).orElse(false));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public int getStep()
    {
        return step;
    }

    public boolean isEditing()
    {
        return editing;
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

    public List<Step> getSteps()
    {
        return steps;
    }

    public List<TypeRow> getTypes()
    {
        return types;
    }

    public String getSelectedType()
    {
        return selectedType;
    }

    public String getSelectedTypeLabel()
    {
        return selectedTypeLabel;
    }

    public List<AttributeRow> getAttributes()
    {
        return attributes;
    }

    public List<Option> getValueTypes()
    {
        return valueTypes;
    }

    public List<MatrixRow> getMatrix()
    {
        return matrix;
    }

    public List<Option> getTemplates()
    {
        return templates;
    }

    public Map<String, String> getForm()
    {
        return form;
    }

    public Map<String, String> getErrors()
    {
        return errors;
    }

    public List<String> getProblems()
    {
        return problems;
    }

    /**
     * Returns the label of the final button.
     *
     * @return "Save" in edit mode, "Create" otherwise
     */
    public String getApplyLabel()
    {
        return editing ? "Save" : "Create";
    }
}
