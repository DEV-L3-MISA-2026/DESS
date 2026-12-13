package com.dess.security.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestPathsTest
{
    @Test
    void stripsOnlyTheContextPrefix()
    {
        assertEquals("/app/people", RequestPaths.path("/dess/app/people", "/dess"));
        assertEquals("/app/security", RequestPaths.path("/app/app/security", "/app"));
        assertEquals("/other/app", RequestPaths.path("/other/app", "/dess"));
        assertEquals("/app/people", RequestPaths.path("/app/people", ""));
        assertNull(RequestPaths.path(null, "/dess"));
    }

    @Test
    void staticAssetsAreTheRootAssetFolderAndFavicon()
    {
        assertTrue(RequestPaths.isStaticAsset("/assets/css/tokens.css"));
        assertTrue(RequestPaths.isStaticAsset("/assets/img/app-icon.png"));
        assertTrue(RequestPaths.isStaticAsset("/favicon.ico"));
        assertFalse(RequestPaths.isStaticAsset("/assets"));
        assertFalse(RequestPaths.isStaticAsset("/assetsx/file.css"));
        assertFalse(RequestPaths.isStaticAsset("/app/assets/css/tokens.css"));
        assertFalse(RequestPaths.isStaticAsset(null));
    }
}
