package com.dess.platform.web;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

public class ErrorLoggingFilter implements Filter
{
    private static final Logger LOGGER =
            Logger.getLogger(ErrorLoggingFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException
    {
        try
        {
            chain.doFilter(request, response);
        }
        catch (IOException | ServletException | RuntimeException exception)
        {
            LOGGER.log(
                    Level.SEVERE,
                    "Unhandled application exception for "
                            + request.getServletContext().getContextPath(),
                    exception);

            HttpServletResponse httpResponse =
                    (HttpServletResponse) response;

            if (!httpResponse.isCommitted())
            {
                httpResponse.sendError(
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }
            else
            {
                throw exception;
            }
        }
    }
}
