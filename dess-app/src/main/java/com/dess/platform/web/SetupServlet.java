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
 * <p>On first launch they create the institution in two steps: the details, then the structure
 * as a graph of unit types. An XML file can be imported instead. Afterwards the same pages edit it.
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

    /**
     * @brief Handles GET on the setup page after the institution write check, clearing the draft on restart and rendering the current step.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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

    /**
     * @brief Handles POST on the setup page after the institution write check, applying the requested wizard action to the session draft.
     * @param request current request
     * @param response current response
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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
        Map<String, String> form = Web.form(request, "name", "description", "typeLabel", "attrLabel");

        switch (action)
        {
            case "saveInfo" -> next(request, response, 1, PATH + "?step=2", form,
                                    draft.setInfo(form.get("name"), form.get("description")));
            case "clearStructure" -> next(request, response, 2, PATH + "?step=2", form, draft.clearStructure());
            case "useTemplate" ->
            {
                useTemplate(request, draft);
                Web.redirect(request, response, PATH + "?step=2");
            }
            case "addType" ->
            {
                String parent = Web.param(request, "add");
                Map<String, String> errors = draft.addChildType("root".equals(parent) ? null : parent,
                                                                form.get("typeLabel"));
                next(request, response, 2, errors.isEmpty() ? typeLink(draft.lastTypeCode()) : null, form, errors);
            }
            case "renameType" -> next(request, response, 2, typeLink(type), form,
                                      draft.renameType(type, form.get("typeLabel")));
            case "setChildren" ->
            {
                String[] children = request.getParameterValues("child");
                next(request, response, 2, typeLink(type), form,
                     draft.setChildren(type, children == null ? List.of() : Arrays.asList(children)));
            }
            case "removeType" ->
            {
                draft.removeType(type);
                Web.redirect(request, response, PATH + "?step=2");
            }
            case "addAttribute" -> next(request, response, 2, typeLink(type), form,
                                        draft.addAttribute(type, form.get("attrLabel"),
                                                           request.getParameter("attrRequired") != null));
            case "removeAttribute" ->
            {
                draft.removeAttribute(type, Web.param(request, "key"));
                Web.redirect(request, response, typeLink(type));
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
     * Saves the whole draft.
     */
    private void save(HttpServletRequest request, HttpServletResponse response, SetupDraft draft)
            throws ServletException, IOException
    {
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
            render(request, response, 2, Map.of(), Map.of(), report.errors());
            return;
        }

        try
        {
            boolean editing = draft.editing();
            institutionService.replace(candidate);
            request.getSession().removeAttribute(DRAFT_ATTRIBUTE);
            Web.flash(request, "success", Messages.get(editing ? "setup.flash.saved" : "setup.flash.created"));
            Web.redirect(request, response, "/app/institution");
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 2, Map.of(), Map.of(),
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
            response.sendError(HttpServletResponse.SC_CONFLICT, Messages.get("setup.error.importReady"));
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
            Web.flash(request, "success", Messages.get("setup.flash.imported"));
            Web.redirect(request, response, "/app/institution");
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, 1, Map.of(), Map.of(),
                    List.of(ErrorMessages.of(error)));
        }
    }

    /**
     * @brief Loads a bundled example template into the draft, flashing an error when the template is unknown or unreadable.
     * @param request current request
     * @param response current response
     * @param draft session draft to fill
     */
    private void useTemplate(HttpServletRequest request, SetupDraft draft)
    {
        String template = Web.param(request, "template");

        if (!TEMPLATES.containsKey(template))
        {
            // INST-1: an unknown template used to be ignored without a word.
            Web.flash(request, "error", Messages.get("setup.templateUnknown"));
            return;
        }

        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("examples/" + template + ".xml"))
        {
            if (stream != null)
            {
                draft.useTemplate(template,
                        institutionService.readXml(stream.readAllBytes(), template + ".xml"));
            }
        }
        catch (IOException | InstitutionException error)
        {
            Web.flash(request, "error",
                    Messages.get("setup.templateError", ErrorMessages.of(error)));
        }
    }

    /**
     * @brief Redirects to the target step when there are no errors, otherwise re-renders the current step with status 400.
     * @param request current request
     * @param response current response
     * @param current step to re-render on errors
     * @param target redirect path when valid
     * @param form submitted form values
     * @param errors validation errors
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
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

    /**
     * @brief Renders the setup wizard view for a step with the draft data, form values, errors and problems.
     * @param request current request
     * @param response current response
     * @param step wizard step to render
     * @param form submitted form values
     * @param errors validation errors
     * @param problems validation problems to list
     * @throws ServletException when rendering or forwarding fails
     * @throws IOException when the response cannot be written
     */
    private void render(HttpServletRequest request, HttpServletResponse response, int step,
                        Map<String, String> form, Map<String, String> errors, List<String> problems)
            throws ServletException, IOException
    {
        SetupDraft draft = draft(request);
        List<Option> templates = TEMPLATES.entrySet().stream()
                                          .map(entry -> Option.of(entry.getKey(), Messages.get(entry.getValue()),
                                                                  entry.getKey().equals(draft.getTemplate())))
                                          .toList();

        Web.exposeFlash(request);
        Views.render(request, response, new SetupView(request.getContextPath(), step, draft.editing(),
                                                      draft.getCode(), draft.getName(), draft.getDescription(),
                                                      draft.getTypes(), draft.getPairList(), draft.base(),
                                                      request.getParameter("type"), request.getParameter("add"),
                                                      templates, form, errors, problems));
    }

    /**
     * @brief Computes the wizard step to show, clamped to the valid range and held at step 1 until the info is filled.
     * @param request current request
     * @param draft session draft
     * @return the step to render, between 1 and the last step
     */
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

        step = Math.max(1, Math.min(SetupView.STEPS, step));

        // Later steps need the institution details first.
        return draft.hasInfo() ? step : 1;
    }

    /**
     * @brief Returns the session draft, creating a fresh create or edit draft when none exists or the stored one is stale.
     * @param request current request
     * @return the draft stored in the session
     */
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

    /**
     * @brief Builds the URL of the structure step panel of a unit type.
     * @param typeCode code of the unit type
     * @return the setup path filtered on the type panel
     */
    private static String typeLink(String typeCode)
    {
        return PATH + "?step=2&type=" + Web.urlEncode(typeCode) + "#panel";
    }

    /**
     * @brief Lists the bundled example templates offered as starting points.
     * @return template file names by message key, in display order
     */
    private static Map<String, String> templates()
    {
        Map<String, String> templates = new LinkedHashMap<>();
        templates.put("university", "setup.template.university");
        templates.put("universite-antananarivo-test", "setup.template.uaTest");
        templates.put("high-school", "setup.template.highSchool");
        templates.put("custom-school", "setup.template.customSchool");

        return templates;
    }
}
