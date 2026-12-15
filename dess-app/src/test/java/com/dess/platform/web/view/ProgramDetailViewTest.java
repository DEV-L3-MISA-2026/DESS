package com.dess.platform.web.view;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
                List.of(selected), selected, List.of(), 0L, List.of(),
                List.of(), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), Map.of(), Map.of());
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
        assertTrue(view.getSelectedVersion().isDeactivatable());
        assertFalse(view.getSelectedVersion().isUnarchivable());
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
        assertTrue(archived.isUnarchivable());
        assertFalse(view(archived).isCanManageCurriculum());
        assertEquals("2025-06-30", archived.getEffectiveToLabel());
        assertEquals("Archived", archived.getStatusBadge().getLabel());
    }

    @Test
    void theCurriculumShowsCreditsAndPrerequisites()
    {
        ProgramVersionRow active = activeVersion();
        ProgramModuleRow module = new ProgramModuleRow(UUID.randomUUID(), "CS101",
                "Algorithms", 6, List.of("MA101 (minimum 10)"));
        ProgramDetailView view = new ProgramDetailView(10L, "LICENCE", "Licence 3", true,
                List.of(active), active, List.of(module), 6L, List.of(),
                List.of(), List.of(), true,
                Map.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), Map.of(), Map.of(), Map.of());

        assertEquals("Total credits: 6", view.getTotalCreditsLabel());
        assertEquals("1 module.", view.getModuleCountLabel());
        assertEquals("Curriculum of version 2026", view.getCurriculumTitle());
        assertEquals("Declared range: 0 – 120", view.getDeclaredRangeLabel());
        assertEquals("Enrollments in version 2026", view.getEnrollmentsTitle());
        assertTrue(view.getModules().get(0).isHasPrerequisites());
        assertTrue(view.isCanManageCurriculum());
        assertEquals("0", view.getCreditMinValue());
        assertEquals("120", view.getCreditMaxValue());
    }

    @Test
    void submittedCreditValuesWinOverTheStoredRange()
    {
        ProgramDetailView view = new ProgramDetailView(10L, "LICENCE", "Licence 3", true,
                List.of(activeVersion()), activeVersion(), List.of(), 0L, List.of(),
                List.of(), List.of(), true,
                Map.of(), Map.of(),
                Map.of("minCredits", "30", "maxCredits", "90"), Map.of("maxCredits", "bad"),
                Map.of(), Map.of(), Map.of(), Map.of());

        assertEquals("30", view.getCreditMinValue());
        assertEquals("90", view.getCreditMaxValue());
        assertEquals("bad", view.getCreditErrors().get("maxCredits"));
    }
}
