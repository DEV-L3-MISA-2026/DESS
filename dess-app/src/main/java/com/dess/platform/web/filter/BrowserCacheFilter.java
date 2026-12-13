package com.dess.platform.web.filter;

import com.dess.security.web.RequestPaths;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Lets the browser keep static assets for a year.
 *
 * <p>Every asset URL carries the {@code assetVersion} token published by {@link
 * com.dess.platform.web.listener.AssetVersionListener}, so a deploy changes the URL and
 * the browser fetches the new file. Pages and AJAX responses are not affected: {@link
 * com.dess.security.web.filter.SecurityFilter} keeps them out of the browser cache.</p>
 */
public class BrowserCacheFilter implements Filter
{
    static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest request = (HttpServletRequest) req;

        if (RequestPaths.isStaticAsset(RequestPaths.path(request)))
        {
            ((HttpServletResponse) res).setHeader("Cache-Control", CACHE_CONTROL);
        }

        chain.doFilter(req, res);
    }
}
