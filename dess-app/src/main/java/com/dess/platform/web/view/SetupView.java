package com.dess.platform.web.view;

import com.dess.institution.domain.AllowedParentChildPair;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.shared.i18n.Messages;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @brief Page model of the institution setup pages.
 *
 * <p>Two steps: the institution details, then the structure. The structure is a graph of unit
 * types: each edge is an allowed relation. A "+" on a type creates a child type and its relation
 * at once. Selecting a type opens a panel with its name, attributes and the types it can contain.
 * The same pages create the institution on first launch and edit its structure later.</p>
 */
public final class SetupView implements PageView
{
    /** Number of steps. */
    public static final int STEPS = 2;

    private static final String PATH = "/app/institution/setup";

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
     * @brief One type that the selected type may contain.
     *
     * @param code    type key
     * @param label   type name
     * @param checked {@code true} when the relation is allowed
     * @param locked  {@code true} when the box cannot change: units use the relation, or the opposite
     *                relation exists
     * @param reason  why the box is locked, or an empty string
     */
    public record ChildOption(String code, String label, boolean checked, boolean locked, String reason)
    {
    }

    /**
     * @brief The selected type.
     *
     * @param code       type key
     * @param label      type name
     * @param usedBy     number of units of this type
     * @param attributes its attributes
     * @param children   the other types, with the relation state
     */
    public record TypePanel(String code, String label, long usedBy, List<AttributeRow> attributes,
                            List<ChildOption> children)
    {
    }

    private final PageChrome chrome;
    private final int step;
    private final boolean editing;
    private final String code;
    private final String name;
    private final String description;
    private final List<Step> steps;
    private final int typeCount;
    private final Graph graph;
    private final TypePanel type;
    private final String addParent;
    private final String addParentLabel;
    private final boolean showTemplates;
    private final List<Option> templates;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final List<String> problems;

    /**
     * Builds the page model.
     *
     * @param contextPath  application context path, used in graph links
     * @param step         step to show, 1 or 2
     * @param editing      {@code true} when the institution already exists
     * @param code         institution code in the draft
     * @param name         institution name in the draft
     * @param description  institution description in the draft
     * @param types        unit types in the draft
     * @param pairs        allowed relations in the draft, in order
     * @param base         current configuration, or {@code null} for a first setup
     * @param selectedType code of the selected type, or {@code null}
     * @param addParent    {@code "root"} or a type code to show the new type form, or {@code null}
     * @param templates    template options
     * @param form         submitted values to show again
     * @param errors       field errors keyed by field id, plus {@code form} for a form-level message
     * @param problems     rule problems that stopped the last save or import
     */
    public SetupView(String contextPath, int step, boolean editing, String code, String name, String description,
                     List<UnitTypeDefinition> types, List<AllowedParentChildPair> pairs, InstitutionConfig base,
                     String selectedType, String addParent, List<Option> templates, Map<String, String> form,
                     Map<String, String> errors, List<String> problems)
    {
        // SH-3: the first setup comes before anything else can be used, so it shows no
        // sidebar and no link back to an institution page that does not exist yet.
        PageChrome.Builder builder = PageChrome.builder(
                        Messages.get(editing ? "setup.title.edit" : "setup.title.create"),
                        Messages.get("setup.context"), "institution",
                        "/WEB-INF/views/institution/setup.jsp")
                .writable(true)
                .standalone(!editing);
        if (editing)
        {
            builder.breadcrumb(Messages.get("institution.page.title"), "/app/institution");
        }
        this.chrome = builder.build();
        this.step = step;
        this.editing = editing;
        this.code = code;
        this.name = name;
        this.description = description;
        this.templates = List.copyOf(templates);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.problems = List.copyOf(problems);
        this.typeCount = types.size();
        this.showTemplates = base == null || base.units().isEmpty();
        this.steps = List.of(new Step(1, Messages.get("setup.step.institution"), step == 1),
                             new Step(2, Messages.get("setup.step.structure"), step == 2));

        UnitTypeDefinition selected = types.stream().filter(t -> t.code().equals(selectedType)).findFirst()
                                           .orElse(null);
        UnitTypeDefinition parent = types.stream().filter(t -> t.code().equals(addParent)).findFirst()
                                         .orElse(null);
        this.addParent = "root".equals(addParent) || parent != null ? addParent : null;
        this.addParentLabel = parent == null ? "" : parent.label();
        this.graph = graph(contextPath, types, pairs, base, selectedType);
        this.type = selected == null || this.addParent != null ? null : panel(selected, types, pairs, base);

    }

    private static Graph graph(String contextPath, List<UnitTypeDefinition> types, List<AllowedParentChildPair> pairs,
                               InstitutionConfig base, String selectedType)
    {
        List<Graph.Item> items = new ArrayList<>();

        for (UnitTypeDefinition type : types)
        {
            List<String> parents = pairs.stream().filter(pair -> pair.child().equals(type.code()))
                                        .map(AllowedParentChildPair::parent).toList();
            String encoded = encode(type.code());
            // The code identifies the type in the XML file; each line shows an attribute and its key.
            String sub = type.code();
            List<String> lines = type.attributes().stream()
                                     .map(attribute -> attribute.label() + " · " + attribute.key()
                                                       + (attribute.required() ? " *" : ""))
                                     .toList();
            items.add(new Graph.Item(type.code(), parents.isEmpty() ? null : parents.get(0),
                                     parents.size() > 1 ? parents.subList(1, parents.size()) : List.of(),
                                     type.label(), sub,
                                     contextPath + PATH + "?step=2&type=" + encoded + "#panel",
                                     contextPath + PATH + "?step=2&add=" + encoded + "#panel",
                                     Messages.get("setup.addChildType", type.label()),
                                     Messages.get("setup.addChildShort"),
                                     type.code().equals(selectedType), lines));
        }

        return Graph.layout(items);
    }

    private static TypePanel panel(UnitTypeDefinition type, List<UnitTypeDefinition> types,
                                   List<AllowedParentChildPair> pairs, InstitutionConfig base)
    {
        long usedBy = base == null ? 0
            : base.units().stream().filter(unit -> unit.typeCode().equals(type.code())).count();
        List<AttributeRow> attributes = type.attributes().stream()
                                            .map(a -> new AttributeRow(a.key(), a.label(), lower(a.type()),
                                                                       a.required()))
                                            .toList();
        List<ChildOption> children = new ArrayList<>();

        for (UnitTypeDefinition child : types)
        {
            if (child.code().equals(type.code()))
            {
                continue;
            }

            AllowedParentChildPair pair = new AllowedParentChildPair(type.code(), child.code());
            boolean checked = pairs.contains(pair);
            boolean reverse = pairs.contains(new AllowedParentChildPair(child.code(), type.code()));
            boolean inUse = checked && inUse(base, pair);
            String reason = inUse ? Messages.get("setup.relationInUse")
                : reverse ? Messages.get("setup.relationReverse", child.label(), type.label()) : "";
            children.add(new ChildOption(child.code(), child.label(), checked, inUse || reverse, reason));
        }

        return new TypePanel(type.code(), type.label(), usedBy, attributes, List.copyOf(children));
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

    private static String lower(AttributeType type)
    {
        return type.name().toLowerCase(Locale.ROOT);
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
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

    public int getTypeCount()
    {
        return typeCount;
    }

    public Graph getGraph()
    {
        return graph;
    }

    public TypePanel getType()
    {
        return type;
    }

    public String getAddParent()
    {
        return addParent;
    }

    public String getAddParentLabel()
    {
        return addParentLabel;
    }

    public boolean isShowTemplates()
    {
        return showTemplates;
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
        return Messages.get(editing ? "setup.save" : "setup.create");
    }
}
