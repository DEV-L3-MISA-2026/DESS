package com.dess.platform.web.view;

import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.AttributeType;
import com.dess.institution.domain.AttributeValue;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.shared.i18n.Messages;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @brief Page model of the institution page: the unit graph and one side panel.
 *
 * <p>The panel shows the selected unit, or the form that adds a unit. Changing the structure
 * (types, attributes, relations) happens on the setup pages.</p>
 */
public final class InstitutionView implements PageView
{
    /**
     * @brief One attribute input.
     *
     * @param name      request parameter name
     * @param id        DOM id
     * @param label     visible label
     * @param key       attribute key
     * @param inputType HTML input type, or {@code boolean} for a yes/no select
     * @param value     current value, or an empty string
     * @param required  {@code true} when a value must be given
     */
    public record Field(String name, String id, String label, String key, String inputType, String value,
                        boolean required)
    {
    }

    /**
     * @brief The attribute inputs of one unit type in the add form.
     *
     * @param typeCode type key
     * @param fields   attribute inputs
     */
    public record TypeFields(String typeCode, List<Field> fields)
    {
    }

    /**
     * @brief The unit shown in the panel.
     *
     * @param id          unit identifier
     * @param name        unit name
     * @param code        unit code
     * @param description optional description
     * @param typeLabel   label of the unit type
     * @param path        names from the root to the unit
     * @param hasChildren {@code true} when the unit has child units
     * @param canAddChild {@code true} when some type may be placed under it
     * @param fields      attribute inputs
     */
    public record Unit(String id, String name, String code, String description, String typeLabel, String path,
                       boolean hasChildren, boolean canAddChild, List<Field> fields)
    {
    }

    /**
     * @brief The add form.
     *
     * @param parentId    parent identifier, or an empty string for a root unit
     * @param parentName  parent name, or an empty string for a root unit
     * @param types       types allowed at that place
     * @param typeFields  attribute inputs per type
     */
    public record Add(String parentId, String parentName, List<Option> types, List<TypeFields> typeFields)
    {
    }

    private final PageChrome chrome;
    private final boolean ready;
    private final boolean writable;
    private final String code;
    private final Graph graph;
    private final Unit unit;
    private final Add add;
    private final boolean unitMissing;
    private final Map<String, String> form;
    private final String error;
    private final String loadFailure;

    private InstitutionView(PageChrome chrome, boolean ready, boolean writable, String code, Graph graph,
                            Unit unit, Add add, boolean unitMissing, Map<String, String> form, String error,
                            String loadFailure)
    {
        this.chrome = chrome;
        this.ready = ready;
        this.writable = writable;
        this.code = code;
        this.graph = graph;
        this.unit = unit;
        this.add = add;
        this.unitMissing = unitMissing;
        this.form = Map.copyOf(form);
        this.error = error;
        this.loadFailure = loadFailure == null ? "" : loadFailure;
    }

    /**
     * Builds the page shown before the institution is set up.
     *
     * @param writable {@code true} when the user may set it up
     * @return the page model
     */
    public static InstitutionView notReady(boolean writable)
    {
        return notReady(writable, null);
    }

    /**
     * Builds the page shown before the institution is set up or when its file cannot be read.
     *
     * @param writable    {@code true} when the user may set it up
     * @param loadFailure reason the configuration could not be read, or {@code null}
     * @return the page model
     */
    public static InstitutionView notReady(boolean writable, String loadFailure)
    {
        PageChrome chrome = PageChrome.builder(Messages.get("institution.page.title"), "Institution",
                                               "institution",
                                               "/WEB-INF/views/institution/institution.jsp")
                                      .writable(writable)
                                      .build();

        return new InstitutionView(chrome, false, writable, "", null, null, null, false,
                Map.of(), null, loadFailure);
    }

    /**
     * Builds the page of a set-up institution.
     *
     * @param contextPath application context path, used in graph links
     * @param config     current configuration
     * @param writable   {@code true} when the user may change units
     * @param selectedId unit shown in the panel, or {@code null}
     * @param addParent  {@code "root"} or a parent identifier to show the add form, or {@code null}
     * @param form       submitted values to show again after an error
     * @param error      message of a refused change, or {@code null}
     * @return the page model
     */
    public static InstitutionView ready(String contextPath, InstitutionConfig config, boolean writable, String selectedId,
                                        String addParent, Map<String, String> form, String error)
    {
        PageChrome.Builder builder = PageChrome.builder(config.name(), "Institution", "institution",
                                                        "/WEB-INF/views/institution/institution.jsp")
                                               .writable(writable);

        if (writable)
        {
            builder.headerAction(Messages.get("institution.page.editStructure"),
                    "/app/institution/setup?restart=1");
        }

        List<OrganizationalUnit> ordered = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        for (OrganizationalUnit root : config.units().stream().filter(OrganizationalUnit::isRoot).toList())
        {
            collect(config, root, ordered, visited);
        }

        // Units that no root reaches still appear, as roots of their own.
        config.units().stream().filter(unit -> !visited.contains(unit.id())).forEach(ordered::add);

        String page = contextPath + "/app/institution";
        List<Graph.Item> items = new ArrayList<>();

        for (OrganizationalUnit current : ordered)
        {
            List<String> childTypes = config.allowedPairs().stream()
                                            .filter(pair -> pair.parent().equals(current.typeCode()))
                                            .map(pair -> pair.child()).toList();
            boolean canAdd = writable && !childTypes.isEmpty();
            // One possible child type: the button names it, and the form needs no type choice.
            String addText = childTypes.size() == 1
                ? "+ " + typeLabel(config, childTypes.get(0))
                : Messages.get("institution.page.addChildShort");
            String encoded = URLEncoder.encode(current.id(), StandardCharsets.UTF_8);
            items.add(new Graph.Item(current.id(), visited.contains(current.id()) ? current.parentId() : null,
                                     List.of(), current.name(),
                                     typeLabel(config, current.typeCode()),
                                     page + "?unit=" + encoded + "#panel",
                                     canAdd ? page + "?add=" + encoded + "#panel" : null,
                                     Messages.get("institution.page.addUnitUnder", current.name()),
                                     addText, current.id().equals(selectedId),
                                     lines(config, current)));
        }

        OrganizationalUnit selected = selectedId == null ? null : config.findUnit(selectedId).orElse(null);
        Unit unit = selected == null ? null : unit(config, selected, form);
        Add add = writable && addParent != null ? add(config, addParent, form) : null;

        return new InstitutionView(builder.build(), true, writable, config.code(), Graph.layout(items), add == null ? unit : null,
                                   add, selectedId != null && selected == null && add == null, form, error, null);
    }

    /**
     * Returns the lines shown in a unit node: each attribute value with the attribute name.
     *
     * <p>INST-3 and R1: the unit code and the attribute keys are generated and stay on the
     * server, so the node shows what the user typed and the names the user chose.</p>
     */
    private static List<String> lines(InstitutionConfig config, OrganizationalUnit unit)
    {
        List<String> lines = new ArrayList<>();
        unit.values().values().forEach(value -> lines.add(attributeLabel(config, unit, value.key())
                                                          + " : " + value.value()));

        return lines;
    }

    private static String attributeLabel(InstitutionConfig config, OrganizationalUnit unit, String key)
    {
        return config.findType(unit.typeCode()).stream()
                     .flatMap(type -> type.attributes().stream())
                     .filter(attribute -> attribute.key().equals(key))
                     .map(attribute -> attribute.label())
                     .findFirst()
                     .orElse(key);
    }

    private static void collect(InstitutionConfig config, OrganizationalUnit unit, List<OrganizationalUnit> ordered,
                                Set<String> visited)
    {
        if (!visited.add(unit.id()))
        {
            return;
        }

        ordered.add(unit);

        for (OrganizationalUnit child : config.childrenOf(unit.id()))
        {
            collect(config, child, ordered, visited);
        }
    }

    private static Unit unit(InstitutionConfig config, OrganizationalUnit unit, Map<String, String> form)
    {
        String path = String.join(" / ", config.pathOf(unit).stream().map(OrganizationalUnit::name).toList());
        List<Field> fields = new ArrayList<>();
        UnitTypeDefinition type = config.findType(unit.typeCode()).orElse(null);

        if (type != null)
        {
            for (AttributeDefinition attribute : type.attributes())
            {
                String name = "attr_" + attribute.key();
                String value = form.containsKey(name)
                    ? form.get(name)
                    : unit.value(attribute.key()).map(AttributeValue::value).orElse("");
                fields.add(field(name, "unit-" + name, attribute, value));
            }
        }

        boolean canAddChild = config.allowedPairs().stream().anyMatch(pair -> pair.parent().equals(unit.typeCode()));

        return new Unit(unit.id(), unit.name(), unit.code(), unit.description(), typeLabel(config, unit.typeCode()),
                        path, !config.childrenOf(unit.id()).isEmpty(), canAddChild, List.copyOf(fields));
    }

    private static Add add(InstitutionConfig config, String addParent, Map<String, String> form)
    {
        OrganizationalUnit parent = "root".equals(addParent) ? null : config.findUnit(addParent).orElse(null);

        if (parent == null && !"root".equals(addParent))
        {
            return null;
        }

        List<Option> types = new ArrayList<>();
        List<TypeFields> typeFields = new ArrayList<>();

        // A root unit uses a top-level type: one that no other type contains. If every type has a
        // parent (a cycle), all types stay possible so a root can still be created.
        List<String> topLevel = config.unitTypes().stream().map(UnitTypeDefinition::code)
                                      .filter(code -> config.allowedPairs().stream()
                                                            .noneMatch(pair -> pair.child().equals(code)))
                                      .toList();

        for (UnitTypeDefinition type : config.unitTypes())
        {
            boolean allowed = parent != null
                ? config.isAllowed(parent.typeCode(), type.code())
                : topLevel.isEmpty() || topLevel.contains(type.code());

            if (!allowed)
            {
                continue;
            }

            types.add(Option.of(type.code(), type.label(), type.code().equals(form.get("typeCode"))));
            List<Field> fields = new ArrayList<>();

            for (AttributeDefinition attribute : type.attributes())
            {
                String name = "attr_" + type.code() + "_" + attribute.key();
                fields.add(field(name, "add-" + name, attribute, form.getOrDefault(name, "")));
            }

            typeFields.add(new TypeFields(type.code(), List.copyOf(fields)));
        }

        return new Add(parent == null ? "" : parent.id(), parent == null ? "" : parent.name(), List.copyOf(types),
                       List.copyOf(typeFields));
    }

    private static Field field(String name, String id, AttributeDefinition attribute, String value)
    {
        return new Field(name, id, attribute.label(), attribute.key(), inputType(attribute.type()), value,
                         attribute.required() && !attribute.hasDefault());
    }

    private static String inputType(AttributeType type)
    {
        return switch (type)
        {
            case NUMBER, DECIMAL -> "number";
            case DATE -> "date";
            case EMAIL -> "email";
            case URL -> "url";
            case BOOLEAN -> "boolean";
            default -> "text";
        };
    }

    private static String typeLabel(InstitutionConfig config, String typeCode)
    {
        return config.findType(typeCode).map(UnitTypeDefinition::label).orElse(typeCode);
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public boolean isReady()
    {
        return ready;
    }

    public boolean isWritable()
    {
        return writable;
    }

    public String getCode()
    {
        return code;
    }

    public Graph getGraph()
    {
        return graph;
    }

    public Unit getUnit()
    {
        return unit;
    }

    public Add getAdd()
    {
        return add;
    }

    public boolean isUnitMissing()
    {
        return unitMissing;
    }

    public Map<String, String> getForm()
    {
        return form;
    }

    public String getError()
    {
        return error;
    }

    /**
     * @return the reason the configuration file could not be read, or an empty string
     */
    public String getLoadFailure()
    {
        return loadFailure;
    }
}
