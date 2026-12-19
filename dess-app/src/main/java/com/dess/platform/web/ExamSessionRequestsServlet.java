package com.dess.platform.web;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.dess.shared.i18n.Messages;

/**
 * Legacy address of the former separate requests page.
 *
 * <p>It is not a main path anymore. A link with a request identifier
 * redirects to the requested session detail, where approval and
 * disapproval happen. A link without identifier redirects to the exam
 * hub, which keeps the pending counter. Posting here is refused, so no
 * decision can be taken from the old separate page.</p>
 */
@WebServlet(urlPatterns = "/app/exam-sessions/requests")
public class ExamSessionRequestsServlet extends HttpServlet
{
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        String requestId = Web.param(request, "requestId");
        if (requestId.isBlank())
        {
            Web.redirect(request, response, "/app/exam-sessions");
            return;
        }
        Web.redirect(request, response,
                "/app/exam-sessions/detail?requestId="
                        + Web.urlEncode(requestId));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException
    {
        response.sendError(HttpServletResponse.SC_FORBIDDEN,
                Messages.get("sessionRequests.useSessionDetail"));
    }
}
