package com.dess.platform.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrowserCacheFilterTest
{
    @Test
    void assetsAreCacheable() throws Exception
    {
        AtomicReference<String> header = new AtomicReference<>();

        filter("/dess-app/assets/css/tokens.css", header);

        assertEquals(BrowserCacheFilter.CACHE_CONTROL, header.get());
    }

    @Test
    void faviconIsCacheable() throws Exception
    {
        AtomicReference<String> header = new AtomicReference<>();

        filter("/dess-app/favicon.ico", header);

        assertEquals(BrowserCacheFilter.CACHE_CONTROL, header.get());
    }

    @Test
    void applicationPagesKeepTheirSecurityHeaders() throws Exception
    {
        AtomicReference<String> header = new AtomicReference<>();

        filter("/dess-app/app/people", header);

        assertNull(header.get());
    }

    @Test
    void onlyTheRootAssetFolderIsCached() throws Exception
    {
        AtomicReference<String> header = new AtomicReference<>();

        filter("/dess-app/app/assets/css/tokens.css", header);

        assertNull(header.get());
    }

    private static void filter(String uri, AtomicReference<String> header) throws Exception
    {
        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> "/dess-app";
                    default -> null;
                });

        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) ->
                {
                    if ("setHeader".equals(method.getName())
                            && "Cache-Control".equals(args[0]))
                    {
                        header.set((String) args[1]);
                    }
                    return null;
                });

        AtomicBoolean chained = new AtomicBoolean();
        FilterChain chain = (req, res) -> chained.set(true);

        new BrowserCacheFilter().doFilter(request, response, chain);

        assertTrue(chained.get());
    }
}
