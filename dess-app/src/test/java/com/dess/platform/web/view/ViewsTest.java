package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ViewsTest
{
    @Test
    void absolutePrefixesApplicationRelativeHrefs()
    {
        assertEquals("/dess-app/app/people", Views.absolute("/dess-app", "/app/people"));
    }

    @Test
    void absoluteKeepsAnchorsAndExternalValues()
    {
        assertEquals("#create-student", Views.absolute("/dess-app", "#create-student"));
        assertEquals("https://example.test", Views.absolute("/dess-app",
                "https://example.test"));
    }

    @Test
    void absoluteKeepsEmptyValues()
    {
        assertEquals("", Views.absolute("/dess-app", ""));
        assertNull(Views.absolute("/dess-app", null));
    }
}
