package com.dess.platform.web;

import com.dess.institution.application.ConfigurationStatus;
import com.dess.institution.application.CreateUnitCommand;
import com.dess.institution.application.HierarchyService;
import com.dess.institution.application.InstitutionService;
import com.dess.institution.application.UpdateUnitCommand;
import com.dess.institution.domain.AttributeDefinition;
import com.dess.institution.domain.OrganizationalUnit;
import com.dess.institution.domain.Texts;
import com.dess.institution.domain.UnitTypeDefinition;
import com.dess.institution.exception.InstitutionException;
import com.dess.platform.web.view.InstitutionView;
import com.dess.platform.web.view.Views;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;
import com.dess.shared.i18n.Messages;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @brief Institution page: the unit tree, with adding, editing and deleting units, and a reset.
 *
 * <p>Reading needs {@code institution:read}; every change needs {@code institution:write}. The
 * security filter leaves {@code /app/} pages to their own checks. The structure itself is changed
 * on {@link SetupServlet}'s pages.</p>
 */
@WebServlet("/app/institution")
public class InstitutionServlet extends HttpServlet
{
    private static final String PATH = "/app/institution";

    @Inject
    private InstitutionService institutionService;

    @Inject
    private HierarchyService hierarchyService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Renders the institution page for the requested unit or add form after checking the
     *        read permission.
     * @param request current HTTP request
     * @param response HTTP response to write to
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService, RoleCatalog.INSTITUTION_READ))
        {
            return;
        }

        render(request, response, request.getParameter("unit"), request.getParameter("add"), Map.of(), null);
    }

    /**
     * @brief Handles the reset, add, update, and delete unit actions with a success flash and
     *        redirect, or re-renders the page with an error when validation or the institution
     *        service refuses.
     * @param request current HTTP request
     * @param response HTTP response to write to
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

        String action = Web.param(request, "action");

        if ("reset".equals(action))
        {
            institutionService.reset();
            request.getSession().removeAttribute(SetupServlet.DRAFT_ATTRIBUTE);
            Web.flash(request, "success", Messages.get("institution.flash.reset"));
            Web.redirect(request, response, PATH);
            return;
        }

        if (institutionService.getStatus() != ConfigurationStatus.READY)
        {
            Web.redirect(request, response, PATH);
            return;
        }

        String id = Web.param(request, "id");
        Map<String, String> form = form(request);
        String parentParam = Web.param(request, "parentId");
        String addTarget = "addUnit".equals(action) ? (parentParam.isEmpty() ? "root" : parentParam) : null;

        // The module checks names too; checking here first gives a message in the user's language.
        if (("addUnit".equals(action) || "updateUnit".equals(action)) && !Texts.isName(form.get("name")))
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, addTarget == null ? id : null, addTarget, form,
                   Messages.get("institution.error.name"));
            return;
        }

        try
        {
            switch (action)
            {
                case "addUnit" ->
                {
                    String parentId = parentParam.isEmpty() ? null : parentParam;
                    String typeCode = form.get("typeCode");
                    List<OrganizationalUnit> siblings = parentId == null
                        ? hierarchyService.getRoots()
                        : hierarchyService.getChildren(parentId);
                    String code = Codes.code(form.get("name"), siblings.stream().map(OrganizationalUnit::code).toList());
                    OrganizationalUnit created = hierarchyService.createUnit(new CreateUnitCommand(
                        null, code, form.get("name"), form.get("description"), typeCode,
                        parentId, values(typeCode, "attr_" + typeCode + "_", form)));
                    Web.flash(request, "success", Messages.get("institution.flash.unitAdded"));
                    Web.redirect(request, response, PATH + "?unit=" + Web.urlEncode(created.id()) + "#panel");
                }
                case "updateUnit" ->
                {
                    OrganizationalUnit current = hierarchyService.getById(id).orElse(null);
                    String typeCode = current == null ? "" : current.typeCode();
                    // The code is generated once and kept, so other modules keep finding the unit.
                    hierarchyService.updateUnit(id, new UpdateUnitCommand(
                        current == null ? "" : current.code(), form.get("name"), form.get("description"),
                        values(typeCode, "attr_", form)));
                    Web.flash(request, "success", Messages.get("institution.flash.unitSaved"));
                    Web.redirect(request, response, PATH + "?unit=" + Web.urlEncode(id) + "#panel");
                }
                case "deleteUnit" ->
                {
                    hierarchyService.deleteUnit(id);
                    Web.flash(request, "success", Messages.get("institution.flash.unitDeleted"));
                    Web.redirect(request, response, PATH);
                }
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            }
        }
        catch (InstitutionException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, addTarget == null ? id : null, addTarget, form,
                    ErrorMessages.of(error));
        }
    }

    /**
     * @brief Builds the ready or not-ready institution view for the requested unit and form
     *        error, exposes the flash message, and renders it.
     * @param request current HTTP request
     * @param response HTTP response to write to
     * @param unitId unit to select, or null
     * @param add parent for the add form, or null
     * @param form form values to show again
     * @param error error text to show, or null
     */
    private void render(HttpServletRequest request, HttpServletResponse response, String unitId, String add,
                        Map<String, String> form, String error) throws ServletException, IOException
    {
        boolean writable = Web.canWrite(request, authorizationService, RoleCatalog.INSTITUTION_WRITE);
        InstitutionView view = institutionService.getStatus() == ConfigurationStatus.READY
            ? InstitutionView.ready(request.getContextPath(), institutionService.getConfig(), writable, unitId, add, form, error)
            : InstitutionView.notReady(writable,
                    institutionService.getLoadFailure().orElse(null));

        Web.exposeFlash(request);
        Views.render(request, response, view);
    }

    /**
     * Collects the submitted text fields, so they can be shown again after an error.
     */
    private static Map<String, String> form(HttpServletRequest request)
    {
        Map<String, String> form = new LinkedHashMap<>();

        for (String name : Collections.list(request.getParameterNames()))
        {
            if (!"csrfToken".equals(name))
            {
                form.put(name, Web.param(request, name));
            }
        }

        return form;
    }

    /**
     * Reads the attribute values of a unit type. Blank values are left out so defaults apply.
     */
    private Map<String, String> values(String typeCode, String prefix, Map<String, String> form)
    {
        Map<String, String> values = new LinkedHashMap<>();
        UnitTypeDefinition type = institutionService.getConfig().findType(typeCode).orElse(null);

        if (type != null)
        {
            for (AttributeDefinition attribute : type.attributes())
            {
                String value = form.get(prefix + attribute.key());

                if (value != null && !value.isEmpty())
                {
                    values.put(attribute.key(), value);
                }
            }
        }

        return values;
    }
}
