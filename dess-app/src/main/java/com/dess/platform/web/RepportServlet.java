package com.dess.platform.web;

import com.dess.platform.web.view.RepportView;
import com.dess.platform.web.view.Views;
import com.dess.repport.application.CreateRepportCommand;
import com.dess.repport.application.RepportService;
import com.dess.repport.domain.Repport;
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
import java.util.List;

@WebServlet("/app/repport")
public class RepportServlet extends HttpServlet
{
    private static final String PATH = "/app/repport";

    @Inject
    private RepportService repportService;

    @Inject
    private AuthorizationService authorizationService;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService, RoleCatalog.REPPORT_READ))
        {
            return;
        }

        render(request, response, "", null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");

        if (!Web.requirePermission(request, response, authorizationService, RoleCatalog.REPPORT_WRITE))
        {
            return;
        }

        String action = Web.param(request, "action");
        String content = Web.param(request, "content");

        if (!"createRepport".equals(action))
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown action.");
            return;
        }

        // Récupère l'identifiant de l'utilisateur connecté depuis la session
        Object userIdAttr = request.getSession().getAttribute("userId");
        String userId = userIdAttr == null ? "" : userIdAttr.toString();

        try
        {
            repportService.createRepport(new CreateRepportCommand(userId, content));
            Web.flash(request, "success", Messages.get("repport.flash.created"));
            Web.redirect(request, response, PATH);
        }
        catch (IllegalArgumentException error)
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            render(request, response, content, error.getMessage());
        }
    }

    private void render(HttpServletRequest request, HttpServletResponse response,
                        String contentDraft, String error) throws ServletException, IOException
    {
        boolean writable = Web.canWrite(request, authorizationService, RoleCatalog.REPPORT_WRITE);
        List<Repport> repports = repportService.getAllRepports();

        RepportView view = new RepportView(
                request.getContextPath(),
                repports,
                writable,
                contentDraft,
                error
        );

        Web.exposeFlash(request);
        Views.render(request, response, view);
    }
}
