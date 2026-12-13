package com.dess.platform.web;

import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.ImportPreview;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.application.ValidationReport;
import com.dess.institution.domain.InstitutionConfig;
import com.dess.institution.exception.InstitutionException;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SetupView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @brief Setup pages for the institution structure.
 *
 * <p>On first launch they create the institution in three steps: details, unit types and
 * relations. An XML file can be imported instead. Afterwards the same pages edit the structure.
 * The draft lives in the session; nothing is saved until the last step, which goes through
 * {@link InstitutionService#replace} and its full validation.</p>
 *
 * <p>Every request needs {@code institution:write}. The security filter leaves {@code /app/} pages
 * to their own checks.</p>
 */
@WebServlet("/app/institution/setup")
@MultipartConfig(maxFileSize = 2 * 1024 * 1024, maxRequestSize = 3 * 1024 * 1024)
public class SetupServlet extends HttpServlet
{
    static final String DRAFT_ATTRIBUTE = "dess.institution.setupDraft";

    private static final String PATH = "/app/institution/setup";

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

        render(request, response, step(request, draft(request)), Map.of(), Map.of(), List.of());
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
        String type = Web.param(request, "type");
        Map<String, String> form = Web.form(request, "code", "name", "description", "typeCode", "typeLabel",
                                            "attrKey", "attrLabel", "attrType");

        switch (action)
        {
            case "saveInfo" -> next(request, response, 1, PATH + "?step=2", form,
                                    draft.setInfo(form.get("code"), form.get("name"), form.get("description")));
            case "useTemplate" ->
            {
                useTemplate(request, draft);
                Web.redirect(request, response, PATH + "?step=2");
            }
            case "addType" -> next(request, response, 2, PATH + "?step=2", form,
                                   draft.addType(form.get("typeCode"), form.get("typeLabel")));
            case "removeType" ->
            {
                draft.removeType(type);
                Web.redirect(request, response, PATH + "?step=2");
            }
            case "addAttribute" -> next(request, response, 2, PATH + "?step=2&type=" + Web.urlEncode(type), form,
                                        draft.addAttribute(type, form.get("attrKey"), form.get("attrLabel"),
                                                           form.get("attrType"),
                                                           request.getParameter("attrRequired") != null));
            case "removeAttribute" ->
            {
                draft.removeAttribute(type, Web.param(request, "key"));
                Web.redirect(request, response, PATH + "?step=2&type=" + Web.urlEncode(type));
            }
            case "save" -> save(request, response, draft);
            case "importXml" -> importXml(request, response);
            case "cancel" ->
            {
                request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
                Web.redirect(request, response, "/app/institution");
            }
            default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
        }
    }

    /**
     * Stores the checked relations and saves the whole draft.
     */
    private void save(HttpServletRequest request, HttpServletResponse response, SetupDraft draft)
            throws ServletException, IOException
    {
        String[] checked = request.getParameterValues("pair");
        Map<String, String> errors = draft.setPairs(checked == null ? List.of() : Arrays.asList(checked));

        if (!errors.isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 3, Map.of(), errors, List.of());
            return;
        }

        if (!draft.hasInfo())
        {
            Web.redirect(request, response, PATH + "?step=1");
            return;
        }

        InstitutionConfig candidate = draft.toConfig();
        ValidationReport report = institutionService.validate(candidate);

        if (!report.valid())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 3, Map.of(), Map.of(), report.errors());
            return;
        }

        try
        {
            boolean editing = draft.editing();
            institutionService.replace(candidate);
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", editing ? "Structure saved." : "Institution created.");
            Web.redirect(request, response, "/app/institution");
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 3, Map.of(), Map.of(),
                    List.of(ErrorMessages.of(error)));
        }
    }

    /**
     * Creates the institution from an uploaded XML file. Only allowed before the first setup.
     */
    private void importXml(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (institutionService.getStatus() == ConfigurationStatus.READY)
        {
            response.sendError(HttpServletResponse.SC_CONFLICT, "Reset the institution before importing a file.");
            return;
        }

        Part part = request.getPart("file");
        byte[] xml = part == null ? new byte[0] : part.getInputStream().readAllBytes();
        String fileName = part == null ? null : part.getSubmittedFileName();
        ImportPreview preview = institutionService.previewImport(xml, fileName);

        if (!preview.valid())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            List<String> problems = preview.problems().stream()
                                           .map(p -> p.position().isEmpty() ? p.message()
                                               : p.position() + ": " + p.message())
                                           .toList();
            render(request, response, 1, Map.of(), Map.of(), problems);
            return;
        }

        try
        {
            institutionService.applyImport(xml, fileName);
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", "Institution imported.");
            Web.redirect(request, response, "/app/institution");
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 1, Map.of(), Map.of(),
                    List.of(ErrorMessages.of(error)));
        }
    }

    private void useTemplate(HttpServletRequest request, SetupDraft draft)
    {
        String template = Web.param(request, "template");

        if (!TEMPLATES.containsKey(template))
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
            Web.flash(request, "error",
                    Messages.get("setup.templateError", ErrorMessages.of(error)));
        }
    }

    private void next(HttpServletRequest request, HttpServletResponse response, int current, String target,
                      Map<String, String> form, Map<String, String> errors) throws ServletException, IOException
    {
        if (errors.isEmpty())
        {
            Web.redirect(request, response, target);
            return;
        }

        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        render(request, response, current, form, errors, List.of());
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors, List<String> problems)
            throws ServletException, IOException
    {
        SetupDraft draft = draft(request);
        List<Option> templates = TEMPLATES.entrySet().stream()
                                          .map(entry -> Option.of(entry.getKey(), entry.getValue()))
                                          .toList();

        Web.exposeFlash(request);
        Views.render(request, response, new SetupView(step, draft.editing(), draft.getCode(), draft.getName(),
                                                      draft.getDescription(), draft.getTypes(), draft.getPairs(),
                                                      draft.base(), request.getParameter("type"), templates,
                                                      form, errors, problems));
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

        // A draft made for another state (for example before a reset) is stale.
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
        templates.put("university", "University");
        templates.put("high-school", "High school");
        templates.put("custom-school", "Conservatory");

        return templates;
    }
}
