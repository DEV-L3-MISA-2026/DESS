package com.dess.repport.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class RepportTest
{
    @Test
    void createNewBuildsReportWithRequiredValues()
    {
        Repport repport = Repport.createNew("user-1", "Room is unavailable");

        assertNotNull(repport.id());
        assertTrue(!repport.id().isBlank());
        assertEquals("user-1", repport.userId());
        assertEquals("Room is unavailable", repport.content());
    }

    @Test
    void rejectsMissingReportFields()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new Repport(null, "user-1", "Content"));
        assertThrows(IllegalArgumentException.class,
                () -> new Repport("id", " ", "Content"));
        assertThrows(IllegalArgumentException.class,
                () -> new Repport("id", "user-1", null));
    }
}