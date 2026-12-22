package com.dess.platform.web;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.platform.export.TimetableConstraints;
import com.dess.platform.export.TimetableConstraintsExporter;
import com.dess.platform.export.TimetableConstraintsJson;
import com.dess.security.application.AuthorizationService;
import com.dess.security.domain.RoleCatalog;

/**
 * @brief Downloads the timetable constraints as a JSON file.
 *
 * <p>The endpoint is read-only and needs the scheduling read permission. It is
 * kept separate from the timetable page and from any future generator: a
 * solver downloads a snapshot, it does not run here.</p>
 */
@WebServlet("/app/scheduling/constraints")
public class TimetableConstraintsServlet extends HttpServlet
{
    @Inject
    private TimetableConstraintsExporter exporter;

    @Inject
    private AuthorizationService authorizationService;

    /**
     * @brief Handles GET for the constraints download: requires scheduling read permission, exports constraints for the from-to range as a JSON attachment, and refuses invalid dates or ranges with 400.
     * @param request current request, used for from and to date parameters
     * @param response current response receiving the JSON download
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        if (!Web.requirePermission(request, response, authorizationService,
                RoleCatalog.SCHEDULING_READ))
        {
            return;
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate from;
        LocalDate to;
        try
        {
            from = date(Web.param(request, "from"), today);
            to = date(Web.param(request, "to"),
                    from.plusDays(TimetableConstraintsExporter.DEFAULT_DAYS - 1));
        }
        catch (DateTimeParseException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Dates must use the ISO format yyyy-MM-dd.");
            return;
        }

        TimetableConstraints constraints;
        try
        {
            constraints = exporter.export(from, to);
        }
        catch (IllegalArgumentException exception)
        {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
            return;
        }

        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"timetable-constraints-" + from + "_" + to + ".json\"");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(TimetableConstraintsJson.serialize(constraints));
    }

    /**
     * @brief Parses a trimmed ISO date value, or returns the fallback when the value is blank.
     * @param value submitted date text, may be blank
     * @param fallback date to use when the value is blank
     * @return the parsed or fallback date
     * @throws java.time.format.DateTimeParseException when a non-blank value is not an ISO date
     */
    private static LocalDate date(String value, LocalDate fallback)
    {
        return value == null || value.isBlank() ? fallback : LocalDate.parse(value.trim());
    }
}
