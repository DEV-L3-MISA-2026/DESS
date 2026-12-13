package com.dess.security.web;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the request path used by the security filters.
 *
 * <p>The servlet container reports the URI with the context path; the filters
 * compare application-relative paths such as {@code /login} or {@code /api/health}.</p>
 */
public final class RequestPaths
{
    private RequestPaths()
    {
    }

    /**
     * @param request current request
     * @return the request URI without the context path
     */
    public static String path(HttpServletRequest request)
    {
        return path(request.getRequestURI(), request.getContextPath());
    }

    /**
     * @param uri request URI as reported by the container
     * @param context application context path, possibly empty
     * @return the URI without the context path, or the URI unchanged
     */
    static String path(String uri, String context)
    {
        return uri != null && context != null && uri.startsWith(context)
                ? uri.substring(context.length())
                : uri;
    }

    /**
     * @param request current request
     * @return {@code true} when the request targets the JSON API
     */
    public static boolean isApi(HttpServletRequest request)
    {
        return path(request).startsWith("/api/");
    }

    /**
     * Static assets may be cached by the browser for a long time because every page
     * links them with an {@code assetVersion} query token.
     *
     * @param path application-relative request path
     * @return {@code true} for {@code /assets/...} and {@code /favicon.ico}
     */
    public static boolean isStaticAsset(String path)
    {
        return path != null && (path.startsWith("/assets/") || path.equals("/favicon.ico"));
    }
}
