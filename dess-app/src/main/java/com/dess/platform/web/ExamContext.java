package com.dess.platform.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.domain.Assessment;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.platform.web.view.HierarchyContextView;
import com.dess.platform.web.view.Option;
import com.dess.security.web.SessionUser;
import com.dess.shared.i18n.Messages;

/**
 * Chosen hierarchy context of the exam section.
 *
 * <p>The tree is the configured institution tree, whatever its shape: a
 * university with faculties, a lycee under a CISCO, a college with class
 * levels. No level name is fixed in this code, option labels carry the
 * real unit type label when it is known. The choice is kept in the HTTP
 * session, {@code ?unit=all} returns to the whole perimeter, and a unit
 * outside the account scope is refused and forgotten, so a limited
 * administrator never sees outside their unit.</p>
 */
final class ExamContext
{
    static final String SESSION_KEY = "dess.examContextUnitId";
    static final String ALL = "all";

    private ExamContext()
    {
    }

    /**
     * Resolves the context for this request, applies a {@code unit}
     * parameter when present, exposes the view model as
     * {@code examContext} and returns the chosen unit id, or null for the
     * whole perimeter.
     *
     * @param counts optional label suffix per unit id, for example exam
     *               and pending request counts on the hub selector
     */
    static String resolve(HttpServletRequest request, HierarchyService units,
                          Function<String, String> typeLabel,
                          Map<String, String> counts)
    {
        SessionUser user = Web.currentUser(request);
        String scope = user == null ? null : user.getScopeUnitId();
        String chosen = null;
        if (units != null)
        {
            String param = Web.param(request, "unit");
            HttpSession session = request.getSession(false);
            if (ALL.equals(param))
            {
                if (session != null)
                {
                    session.removeAttribute(SESSION_KEY);
                }
            }
            else if (!param.isBlank())
            {
                if (allowed(units, param, scope))
                {
                    chosen = param;
                    request.getSession(true).setAttribute(SESSION_KEY, param);
                }
                else if (session != null)
                {
                    session.removeAttribute(SESSION_KEY);
                }
            }
            else if (session != null
                    && session.getAttribute(SESSION_KEY) instanceof String stored
                    && allowed(units, stored, scope))
            {
                chosen = stored;
            }
            else if (session != null)
            {
                session.removeAttribute(SESSION_KEY);
            }
        }
        request.setAttribute("examContext",
                view(units, scope, chosen, typeLabel, counts));
        return chosen;
    }

    static String resolve(HttpServletRequest request, HierarchyService units)
    {
        return resolve(request, units, null, Map.of());
    }

    /** True when the unit exists and sits inside the account scope. */
    static boolean allowed(HierarchyService units, String unitId, String scope)
    {
        if (units == null || unitId == null || unitId.isBlank()
                || units.getById(unitId).isEmpty())
        {
            return false;
        }
        if (scope == null || scope.isBlank())
        {
            return true;
        }
        try
        {
            return unitId.equals(scope) || units.isDescendantOf(unitId, scope);
        }
        catch (RuntimeException exception)
        {
            return false;
        }
    }

    /**
     * True when the assessment belongs to the chosen context and to the
     * account scope. A null context means the whole perimeter, the scope
     * still applies.
     */
    static boolean assessmentVisible(Assessment assessment, String contextUnitId,
                                     String scopeUnitId,
                                     AssessmentHierarchyService hierarchy)
    {
        if (assessment == null)
        {
            return false;
        }
        if (hierarchy == null)
        {
            return contextUnitId == null
                    && (scopeUnitId == null || scopeUnitId.isBlank());
        }
        List<AssessmentHierarchyService.Path> paths =
                hierarchy.pathsForAssessment(assessment);
        if (paths.isEmpty())
        {
            return contextUnitId == null
                    && (scopeUnitId == null || scopeUnitId.isBlank());
        }
        return paths.stream().anyMatch(path ->
                (contextUnitId == null || containsUnit(path, contextUnitId))
                        && (scopeUnitId == null || scopeUnitId.isBlank()
                                || containsUnit(path, scopeUnitId)));
    }

    static boolean containsUnit(AssessmentHierarchyService.Path path, String unitId)
    {
        return path.units().stream().anyMatch(unit -> unit.id().equals(unitId));
    }

    static HierarchyContextView view(HierarchyService units, String scope,
                                     String chosen,
                                     Function<String, String> typeLabel,
                                     Map<String, String> counts)
    {
        if (units == null)
        {
            return HierarchyContextView.none();
        }
        List<Option> options = new ArrayList<>();
        List<OrganizationalUnit> roots = scope == null || scope.isBlank()
                ? units.getRoots()
                : units.getById(scope).map(List::of).orElse(List.of());
        for (OrganizationalUnit root : roots)
        {
            addOption(options, units, root, 0, chosen, typeLabel, counts);
        }
        String label = "";
        if (chosen != null)
        {
            List<String> names = new ArrayList<>();
            for (OrganizationalUnit unit : units.getPath(chosen))
            {
                names.add(unit.name());
            }
            label = String.join(" / ", names);
        }
        return new HierarchyContextView(chosen == null ? "" : chosen, label, options);
    }

    private static void addOption(List<Option> options, HierarchyService units,
                                  OrganizationalUnit unit, int depth, String chosen,
                                  Function<String, String> typeLabel,
                                  Map<String, String> counts)
    {
        StringBuilder label = new StringBuilder();
        label.append("    ".repeat(depth));
        String type = typeLabel == null ? "" : typeLabel.apply(unit.typeCode());
        if (type != null && !type.isBlank())
        {
            label.append(type).append(" : ");
        }
        label.append(unit.name());
        String count = counts == null ? null : counts.get(unit.id());
        if (count != null && !count.isBlank())
        {
            label.append(" (").append(count).append(")");
        }
        options.add(Option.of(unit.id(), label.toString(),
                unit.id().equals(chosen)));
        for (OrganizationalUnit child : units.getChildren(unit.id()))
        {
            addOption(options, units, child, depth + 1, chosen, typeLabel, counts);
        }
    }

    static String scopeOf(HttpServletRequest request)
    {
        SessionUser user = Web.currentUser(request);
        return user == null ? null : user.getScopeUnitId();
    }

    static String allLabel()
    {
        return Messages.get("examContext.all");
    }
}
