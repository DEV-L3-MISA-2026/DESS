package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramDetailViewTest
{
    private static ProgramVersionRow activeVersion()
    {
        return new ProgramVersionRow(2L, "2026", LocalDate.of(2026, 9, 1), null,
                "ACTIVE", 0, 120, true);
    }

    private static ProgramDetailView view(ProgramVersionRow selected)
    {
        return new ProgramDetailView(10L, "LICENCE", "Licence 3", true,
                List.of(selected), selected, List.of(), List.of(),
                true, Map.of(), Map.of(), Map.of(), Map.of());
    }

    @Test
    void anActiveVersionAcceptsEnrollmentsOnAWritablePage()
    {
        ProgramDetailView view = view(activeVersion());

        assertTrue(view.isCanEnroll());
        assertEquals("LICENCE Licence 3", view.getChrome().title());
        assertEquals("1 version.", view.getVersionCountLabel());
        assertEquals("Active", view.getSelectedVersion().getStatusBadge().getLabel());
        assertEquals("0 – 120", view.getSelectedVersion().getCreditsLabel());
    }

    @Test
    void aDraftVersionCannotAcceptEnrollments()
    {
        ProgramVersionRow draft = new ProgramVersionRow(2L, "2027",
                LocalDate.of(2027, 9, 1), null, "DRAFT", 30, null, true);

        ProgramDetailView view = view(draft);

        assertFalse(view.isCanEnroll());
        assertTrue(draft.isActivatable());
        assertEquals("Draft", draft.getStatusBadge().getLabel());
        assertEquals("30 – no maximum", draft.getCreditsLabel());
    }

    @Test
    void anArchivedVersionCanOnlyBeRead()
    {
        ProgramVersionRow archived = new ProgramVersionRow(2L, "2024",
                LocalDate.of(2024, 9, 1), LocalDate.of(2025, 6, 30),
                "ARCHIVED", 0, null, true);

        assertFalse(archived.isActivatable());
        assertFalse(archived.isArchivable());
        assertEquals("2025-06-30", archived.getEffectiveToLabel());
        assertEquals("Archived", archived.getStatusBadge().getLabel());
    }
}
