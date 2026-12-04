package com.dess.platform.web;

import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.application.ValidationReport;
import com.dess.institution.domain.ConfigurationDiff;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.InstitutionException;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SetupView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @brief Setup assistant for the institution architecture.
 *
 * <p>On first launch it creates the institution from five steps: details, unit types, relations,
 * first root units and review. Afterwards the same assistant edits the architecture. The draft
 * lives in the session; nothing is saved until the review step applies it through
 * {@link InstitutionService#replace}, which validates the whole configuration first.</p>
 *
 * <p>Every request needs {@code institution:write}. The security filter leaves {@code /app/} pages
 * to their own checks.</p>
 */
@WebServlet("/app/institution/setup")
public class SetupServlet extends HttpServlet
{
    static final String DRAFT_ATTRIBUTE = "dess.institution.setupDraft";

    /** Bundled examples offered as starting points: file name and label. */
    private static final Map<String, String> TEMPLATES = templates();

    @Inject
    private InstitutionService institutionService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService, RoleCatalog.INSTITUTION_WRITE))
        {
            return;
        }

        if ("1".equals(request.getParameter("restart")))
        {
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
        }

        render(request, response, step(request, draft(request)), Map.of(), Map.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService, RoleCatalog.INSTITUTION_WRITE))
        {
            return;
        }

        SetupDraft draft = draft(request);
        String action = Web.param(request, "action");
        Map<String, String> form = Web.form(request, "code", "name", "description", "typeCode", "typeLabel",
                                            "rootCode", "rootName");

        switch (action == null ? "" : action)
        {
            case "saveInfo" ->
            {
                Map<String, String> errors = draft.setInfo(form.get("code"), form.get("name"), form.get("description"));
                next(request, response, 1, 2, form, errors);
            }
            case "useTemplate" ->
            {
                useTemplate(request, draft);
                go(request, response, 2);
            }
            case "addType" -> next(request, response, 2, 2, form,
                                   draft.addType(form.get("typeCode"), form.get("typeLabel")));
            case "removeType" ->
            {
                draft.removeType(Web.param(request, "type"));
                go(request, response, 2);
            }
            case "savePairs" ->
            {
                String[] checked = request.getParameterValues("pair");
                draft.setPairs(checked == null ? List.of() : Arrays.asList(checked));
                go(request, response, 4);
            }
            case "addRoot" -> next(request, response, 4, 4, form,
                                   draft.addRoot(form.get("rootCode"), form.get("rootName"), form.get("typeCode")));
            case "removeRoot" ->
            {
                draft.removeRoot(Web.param(request, "root"));
                go(request, response, 4);
            }
            case "apply" -> apply(request, response, draft);
            case "cancel" ->
            {
                request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
                Web.redirect(request, response, "/");
            }
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
        }
    }

    private void apply(HttpServletRequest request, HttpServletResponse response, SetupDraft draft)
            throws ServletException, IOException
    {
        if (!draft.hasInfo())
        {
            go(request, response, 1);
            return;
        }

        InstitutionConfig candidate = draft.toConfig();
        ValidationReport report = institutionService.validate(candidate);

        if (!report.valid())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 5, Map.of(), Map.of("form",
                "The architecture cannot be applied yet. Fix the problems listed below."));
            return;
        }

        try
        {
            boolean editing = draft.editing();
            ConfigurationDiff applied = institutionService.replace(candidate);
            HttpSession session = request.getSession();
            session.removeAttribute(DRAFT_ATTRIBUTE);

            // The structure page reads its own flash keys.
            session.setAttribute("dess.flash.kind", "ok");
            session.setAttribute("dess.flash.text", (editing ? "Architecture updated: " : "Institution created: ")
                                                    + applied.summary() + ".");
            Web.redirect(request, response, "/");
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 5, Map.of(), Map.of("form", error.getMessage()));
        }
    }

    private void useTemplate(HttpServletRequest request, SetupDraft draft)
    {
        String template = Web.param(request, "template");

        if (template == null || !TEMPLATES.containsKey(template))
        {
            return;
        }

        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("examples/" + template + ".xml"))
        {
            if (stream != null)
            {
                draft.useTemplate(institutionService.readXml(stream.readAllBytes(), template + ".xml"));
            }
        }
        catch (IOException | InstitutionException error)
        {
            Web.flash(request, "error", "The template could not be read: " + error.getMessage());
        }
    }

    private void next(HttpServletRequest request, HttpServletResponse response, int current, int target,
                      Map<String, String> form, Map<String, String> errors) throws ServletException, IOException
    {
        if (errors.isEmpty())
        {
            go(request, response, target);
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, current, form, errors);
    }

    private static void go(HttpServletRequest request, HttpServletResponse response, int step) throws IOException
    {
        Web.redirect(request, response, "/app/institution/setup?step=" + step);
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors) throws ServletException, IOException
    {
        SetupDraft draft = draft(request);
        ConfigurationDiff diff = null;
        List<String> problems = List.of();

        if (step == 5)
        {
            InstitutionConfig candidate = draft.toConfig();
            InstitutionConfig base = draft.editing()
                ? draft.base()
                : InstitutionConfig.empty(candidate.id(), "", "", null);
            diff = ConfigurationDiff.between(base, candidate);
            problems = institutionService.validate(candidate).errors();
        }

        List<Option> templates = TEMPLATES.entrySet().stream()
                                          .map(entry -> Option.of(entry.getKey(), entry.getValue()))
                                          .toList();

        Web.exposeFlash(request);
        Views.render(request, response, new SetupView(step, draft.editing(), draft.getCode(), draft.getName(),
                                                      draft.getDescription(), draft.getTypes(), draft.getPairs(),
                                                      draft.base(), draft.getNewRoots(), templates, form, errors,
                                                      diff, problems));
    }

    private int step(HttpServletRequest request, SetupDraft draft)
    {
        int step;

        try
        {
            step = Integer.parseInt(request.getParameter("step"));
        }
        catch (NumberFormatException error)
        {
            step = 1;
        }

        step = Math.max(1, Math.min(SetupView.STEP_LABELS.size(), step));

        // Later steps need the institution details first.
        return draft.hasInfo() ? step : 1;
    }

    private SetupDraft draft(HttpServletRequest request)
    {
        HttpSession session = request.getSession();
        SetupDraft draft = (SetupDraft) session.getAttribute(DRAFT_ATTRIBUTE);
        boolean ready = institutionService.getStatus() == ConfigurationStatus.READY;

        // A draft made for another state (for example before an import) is stale.
        if (draft == null || draft.editing() != ready)
        {
            draft = ready ? SetupDraft.edit(institutionService.getConfig()) : SetupDraft.create();
            session.setAttribute(DRAFT_ATTRIBUTE, draft);
        }

        return draft;
    }

    private static Map<String, String> templates()
    {
        Map<String, String> templates = new LinkedHashMap<>();
        templates.put("university", "University (5 levels)");
        templates.put("high-school", "High school (5 levels)");
        templates.put("custom-school", "Conservatory (custom types)");

        return templates;
    }
}
