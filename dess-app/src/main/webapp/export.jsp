<%--
    Downloads the current institution configuration as XML.

    The XML is written from the in-memory configuration by InstitutionService.exportXml, which
    checks the business rules, the schema and a lossless read-back before it returns. When a check
    fails, nothing is downloaded: the browser goes back to the editor with the reason.
--%>
<%@ page contentType="application/xml; charset=UTF-8" pageEncoding="UTF-8"
         trimDirectiveWhitespaces="true" %>
<%@ page import="com.dess.institution.application.ConfigurationStatus" %>
<%@ page import="com.dess.institution.application.InstitutionService" %>
<%@ page import="com.dess.institution.exception.InstitutionException" %>
<%@ page import="com.dess.shared.i18n.Messages" %>
<%@ page import="jakarta.enterprise.inject.spi.CDI" %>
<%
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("X-Content-Type-Options", "nosniff");

    String failure = null;
    byte[] xml = null;
    String filename = "institution.xml";

    try
    {
        InstitutionService institutionService = CDI.current().select(InstitutionService.class).get();

        if (institutionService.getStatus() != ConfigurationStatus.READY)
        {
            failure = Messages.get("institution.export.notReady");
        }
        else
        {
            xml = institutionService.exportXml();
            String code = institutionService.getInfo().code();

            if (code != null && !code.isBlank())
            {
                filename = code.replaceAll("[^A-Za-z0-9_.-]", "_") + ".xml";
            }
        }
    }
    catch (InstitutionException error)
    {
        failure = error.getMessage();
    }
    catch (RuntimeException error)
    {
        failure = Messages.get("institution.export.failed", error.getMessage());
    }

    if (failure != null)
    {
        session.setAttribute("dess.flash.kind", "error");
        session.setAttribute("dess.flash.text", failure);
        response.setContentType("text/html; charset=UTF-8");
        response.sendRedirect(request.getContextPath() + "/");
        return;
    }

    response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
    out.clearBuffer();

    // The page writer encodes in UTF-8 (see contentType), the same encoding as the export.
    out.write(new String(xml, java.nio.charset.StandardCharsets.UTF_8));
    out.flush();

    return;
%>
