package com.dess.platform.web;

import com.dess.people.application.StudentImportReport;
import com.dess.people.application.StudentImportService;
import com.dess.people.exception.StudentImportFailedException;
import com.dess.platform.web.view.StudentImportView;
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
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Student import page (task PPL-1): upload a CSV, XLSX or XML file, read the line-by-line
 * report, and create the students when the whole file is valid.
 *
 * <p>The page is for people writers only, so a reader never sees a form it cannot use.</p>
 */
@WebServlet("/app/people/import")
// The container limit is twice the page limit, so a slightly too large file still reaches
// the servlet and gets a readable message instead of a container error.
@MultipartConfig(maxFileSize = 2L * StudentImportServlet.MAX_BYTES,
        maxRequestSize = 2L * StudentImportServlet.MAX_BYTES + 64 * 1024)
public class StudentImportServlet extends HttpServlet
{
    static final int MAX_BYTES = 1024 * 1024;

    /** Sample file: a UTF-8 byte order mark keeps the accents readable in Excel. */
    static final String TEMPLATE = "\uFEFFnom;prenom;email;matricule\r\n"
            + "Rakoto;Hery;hery.rakoto@example.org;2026-0001\r\n";

    @Inject
    private StudentImportService importService;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET for the import page: requires people write permission, downloads the CSV template when requested, otherwise renders the empty import form.
     * @param request current request, used for the download parameter
     * @param response current response
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.PEOPLE_WRITE))
        {
            return;
        }

        if ("template".equals(Web.param(request, "download")))
        {
            response.setContentType("text/csv; charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"etudiants.csv\"");
            response.getOutputStream().write(TEMPLATE.getBytes(StandardCharsets.UTF_8));
            return;
        }

        Views.render(request, response, new StudentImportView(null, null));
    }

    /**
     * @brief Handles POST for the import page: requires people write permission, reads the uploaded file, checks it or imports it depending on mode, and renders the report or the failure message.
     * @param request current request with the uploaded file and mode parameter
     * @param response current response
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        request.setCharacterEncoding("UTF-8");
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.PEOPLE_WRITE))
        {
            return;
        }

        byte[] content;
        try
        {
            content = readFile(request);
        }
        catch (IllegalStateException exception)
        {
            // Thrown by the container when the upload is over the size limit.
            render(request, response, HttpServletResponse.SC_BAD_REQUEST, null,
                    Messages.get("studentImport.tooLarge"));
            return;
        }
        if (content == null)
        {
            render(request, response, HttpServletResponse.SC_BAD_REQUEST, null,
                    Messages.get("studentImport.noFile"));
            return;
        }

        boolean checkOnly = "check".equals(Web.param(request, "mode"));
        try
        {
            StudentImportReport report = checkOnly
                    ? importService.check(content)
                    : importService.importStudents(content);
            render(request, response, report.valid() ? HttpServletResponse.SC_OK
                    : HttpServletResponse.SC_BAD_REQUEST, report, null);
        }
        catch (StudentImportFailedException exception)
        {
            render(request, response, HttpServletResponse.SC_CONFLICT, null,
                    Messages.get("studentImport.failed", exception.getLineNumber()));
        }
    }

    /**
     * @return the uploaded bytes, or null when no file was chosen
     */
    private static byte[] readFile(HttpServletRequest request) throws IOException, ServletException
    {
        Part part = request.getPart("file");
        if (part == null || part.getSize() == 0)
        {
            return null;
        }
        if (part.getSize() > MAX_BYTES)
        {
            throw new IllegalStateException("file too large");
        }
        try (InputStream input = part.getInputStream())
        {
            return input.readAllBytes();
        }
    }

    /**
     * @brief Sets the HTTP status and renders the import view with the given report or error.
     * @param request current request
     * @param response current response
     * @param status HTTP status to set before rendering
     * @param report import report to show, may be null
     * @param error error message to show, may be null
     */
    private static void render(HttpServletRequest request, HttpServletResponse response,
                               int status, StudentImportReport report, String error)
            throws ServletException, IOException
    {
        response.setStatus(status);
        Views.render(request, response, new StudentImportView(report, error));
    }
}
