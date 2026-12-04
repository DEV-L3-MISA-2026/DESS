package com.dess.platform.web.view;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @brief Page model of the institution setup assistant.
 *
 * <p>The assistant has five steps: details, unit types, relations, first units and review. The
 * same page creates the institution on first launch and edits its architecture later.</p>
 */
public final class SetupView implements PageView
{
    /** Step labels, in order. */
    public static final List<String> STEP_LABELS =
        List.of("Institution", "Unit types", "Relations", "First units", "Review");

    /**
     * @brief One entry of the step list.
     *
     * @param number  step number, from 1
     * @param label   step label
     * @param current {@code true} for the step being shown
     * @param done    {@code true} for an earlier step
     */
    public record Step(int number, String label, boolean current, boolean done)
    {
    }

    /**
     * @brief One unit type in the types step.
     *
     * @param code           type key
     * @param label          display label
     * @param attributeCount number of custom attributes
     * @param usedBy         number of existing units of this type
     */
    public record TypeRow(String code, String label, int attributeCount, long usedBy)
    {
    }

    /**
     * @brief One cell of the relation matrix.
     *
     * @param value      form value {@code PARENT>CHILD}
     * @param childLabel label of the child type
     * @param checked    {@code true} when the relation is allowed
     * @param self       {@code true} on the diagonal, where a relation is never allowed
     * @param inUse      {@code true} when existing units rely on the relation
     */
    public record Cell(String value, String childLabel, boolean checked, boolean self, boolean inUse)
    {
    }

    /**
     * @brief One row of the relation matrix.
     *
     * @param parentCode  parent type key
     * @param parentLabel parent type label
     * @param cells       one cell per child type, in type order
     */
    public record MatrixRow(String parentCode, String parentLabel, List<Cell> cells)
    {
    }

    /**
     * @brief One root unit in the first units step.
     *
     * @param id        unit identifier
     * @param name      unit name
     * @param code      unit code
     * @param typeLabel label of its type
     * @param isNew     {@code true} for a unit added in this assistant
     */
    public record RootRow(String id, String name, String code, String typeLabel, boolean isNew)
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
    private final List<MatrixRow> matrix;
    private final List<RootRow> roots;
    private final List<Option> typeOptions;
    private final List<Option> templates;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final ConfigurationDiff diff;
    private final List<String> problems;

    /**
     * Builds the page model.
     *
     * @param step        step to show, from 1 to 5
     * @param editing     {@code true} when the institution already exists
     * @param code        institution code in the draft
     * @param name        institution name in the draft
     * @param description institution description in the draft
     * @param types       unit types in the draft
     * @param pairs       allowed relations in the draft
     * @param base        current configuration, or {@code null} for a first setup
     * @param newRoots    root units added in the assistant
     * @param templates   template options
     * @param form        submitted values to show again
     * @param errors      field errors keyed by field id, plus {@code form} for a form-level message
     * @param diff        changes the draft would make, shown on the review step; may be {@code null}
     * @param problems    business rule problems of the draft, shown on the review step
     */
    public SetupView(int step, boolean editing, String code, String name, String description,
                     List<UnitTypeDefinition> types, Set<AllowedParentChildPair> pairs,
                     InstitutionConfig base, List<OrganizationalUnit> newRoots, List<Option> templates,
                     Map<String, String> form, Map<String, String> errors, ConfigurationDiff diff,
                     List<String> problems)
    {
        this.chrome = PageChrome.builder(editing ? "Edit the institution architecture" : "Set up the institution",
                                         "Institution", "institution", "/WEB-INF/views/institution/setup.jsp")
                                .description(editing
                                    ? "Change the unit types and the relations between them. Nothing is saved "
                                      + "until you apply the changes on the last step."
                                    : "Describe how your institution is organized. Nothing is saved until you "
                                      + "create the institution on the last step.")
                                .breadcrumb("Institution structure", "/")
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
        this.diff = diff;
        this.problems = List.copyOf(problems);

        List<Step> stepList = new ArrayList<>();

        for (int index = 0; index < STEP_LABELS.size(); index++)
        {
            stepList.add(new Step(index + 1, STEP_LABELS.get(index), index + 1 == step, index + 1 < step));
        }

        this.steps = List.copyOf(stepList);

        List<TypeRow> typeRows = new ArrayList<>();
        List<Option> options = new ArrayList<>();
        List<MatrixRow> rows = new ArrayList<>();

        for (UnitTypeDefinition type : types)
        {
            long usedBy = base == null ? 0
                : base.units().stream().filter(unit -> unit.typeCode().equals(type.code())).count();
            typeRows.add(new TypeRow(type.code(), type.label(), type.attributes().size(), usedBy));
            options.add(Option.of(type.code(), type.label() + " (" + type.code() + ")",
                                  type.code().equals(form.get("typeCode"))));

            List<Cell> cells = new ArrayList<>();

            for (UnitTypeDefinition child : types)
            {
                AllowedParentChildPair pair = new AllowedParentChildPair(type.code(), child.code());
                cells.add(new Cell(type.code() + ">" + child.code(), child.label(), pairs.contains(pair),
                                   type.code().equals(child.code()), inUse(base, pair)));
            }

            rows.add(new MatrixRow(type.code(), type.label(), List.copyOf(cells)));
        }

        this.types = List.copyOf(typeRows);
        this.typeOptions = List.copyOf(options);
        this.matrix = List.copyOf(rows);

        List<RootRow> rootRows = new ArrayList<>();

        if (base != null)
        {
            base.units().stream()
                .filter(OrganizationalUnit::isRoot)
                .forEach(unit -> rootRows.add(new RootRow(unit.id(), unit.name(), unit.code(),
                                                          label(types, unit.typeCode()), false)));
        }

        newRoots.forEach(unit -> rootRows.add(new RootRow(unit.id(), unit.name(), unit.code(),
                                                          label(types, unit.typeCode()), true)));
        this.roots = List.copyOf(rootRows);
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

    private static String label(List<UnitTypeDefinition> types, String typeCode)
    {
        return types.stream().filter(type -> type.code().equals(typeCode)).map(UnitTypeDefinition::label)
                    .findFirst().orElse(typeCode);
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

    public List<MatrixRow> getMatrix()
    {
        return matrix;
    }

    public List<RootRow> getRoots()
    {
        return roots;
    }

    public List<Option> getTypeOptions()
    {
        return typeOptions;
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

    public ConfigurationDiff getDiff()
    {
        return diff;
    }

    public List<String> getProblems()
    {
        return problems;
    }

    /**
     * Returns the label of the final button.
     *
     * @return "Apply changes" in edit mode, "Create the institution" otherwise
     */
    public String getApplyLabel()
    {
        return editing ? "Apply changes" : "Create the institution";
    }
}
