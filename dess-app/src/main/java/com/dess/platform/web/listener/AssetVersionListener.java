package com.dess.platform.web.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Publishes a version token for static asset URLs.
 *
 * <p>A deploy changes every asset URL, so the browser can keep the files for a year
 * without ever serving an old stylesheet after an upgrade.</p>
 */
public class AssetVersionListener implements ServletContextListener
{
    public static final String ATTRIBUTE = "assetVersion";

    @Override
    public void contextInitialized(ServletContextEvent event)
    {
        event.getServletContext().setAttribute(ATTRIBUTE,
                Long.toHexString(System.currentTimeMillis()));
    }
}
