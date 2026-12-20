package com.dess.platform.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.dess.academic.domain.AcademicPeriod;
import com.dess.academic.domain.Course;
import com.dess.academic.domain.PeriodType;
import com.dess.academic.domain.TeachingUnit;
import com.dess.assessment.application.AssessmentHierarchyService;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.assessment.domain.ExamSessionRequest;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import com.dess.assessment.domain.PlacementMode;
import com.dess.institution.domain.OrganizationalUnit;

import jakarta.servlet.http.HttpServletRequest;

class PlacementFiltersTest
{
    private static HttpServletRequest request(Map<String, String> params)
    {
        return (HttpServletRequest) Proxy.newProxyInstance(
                PlacementFiltersTest.class.getClassLoader(),
                new Class<?>[] { HttpServletRequest.class },
                (proxy, method, args) -> "getParameter".equals(method.getName())
                        ? params.getOrDefault((String) args[0], "")
                        : null);
    }

    @Test
    void automaticPlacementSkipsBlockedAndKeepsManual()
    {
        var proposal = PlacementForm.parse(request(Map.of(
                "placementMode", "ASSIGNED", "placementAuto", "on",
                "blockedSeats", "2, 4", "seat-10", "5")),
                List.of(10L, 11L, 12L), java.util.Set.of(1));
        assertEquals(Map.of(10L, 5, 11L, 3, 12L, 6), proposal.seats());
        assertEquals(List.of(2, 4), proposal.blockedSeats());
    }

    @Test
    void freePlacementIsExplicitAndCarriesNoSeat()
    {
        var proposal = PlacementForm.parse(request(Map.of(
                "placementMode", "FREE", "seat-10", "5")),
                List.of(10L), java.util.Set.of());
        assertEquals(PlacementMode.FREE, proposal.mode());
        assertTrue(proposal.seats().isEmpty());
    }

    @Test
    void requestPlacementValidatesCandidatesAndDuplicates()
    {
        assertThrows(IllegalArgumentException.class, () -> requestWithSeats(
                Map.of(99L, 1)));
        assertThrows(IllegalArgumentException.class, () -> requestWithSeats(
                Map.of(10L, 1, 11L, 1)));
        ExamSessionRequest ok = requestWithSeats(Map.of(10L, 1, 11L, 3));
        assertEquals(PlacementMode.ASSIGNED, ok.placementMode());
        assertEquals(Map.of(10L, 1, 11L, 3), ok.proposedSeats());
    }

    private static ExamSessionRequest requestWithSeats(Map<Long, Integer> seats)
    {
        OffsetDateTime start = OffsetDateTime.parse("2026-12-21T08:00:00Z");
        return new ExamSessionRequest(UUID.randomUUID(), 1L, UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), start, start.plusHours(2),
                List.of(10L, 11L), List.of(20L),
                ExamSessionRequestStatus.PENDING, start, null, null, null, null,
                PlacementMode.ASSIGNED, seats, List.of(2));
    }

    @Test
    void periodWordFollowsInstitution()
    {
        String semester = ExamListFilters.periodLabel(List.of(
                new AcademicPeriod(1L, "2026-2027", 1, PeriodType.SEMESTER)));
        String trimester = ExamListFilters.periodLabel(List.of(
                new AcademicPeriod(1L, "2026-2027", 1, PeriodType.TRIMESTER)));
        String generic = ExamListFilters.periodLabel(List.of(
                new AcademicPeriod(1L, "2026-2027", 1, PeriodType.SEMESTER),
                new AcademicPeriod(2L, "2026-2027", 1, PeriodType.TRIMESTER)));
        org.junit.jupiter.api.Assertions.assertNotEquals(semester, trimester);
        org.junit.jupiter.api.Assertions.assertNotEquals(semester, generic);
        org.junit.jupiter.api.Assertions.assertNotEquals(trimester, generic);
    }

    @Test
    void filtersMatchLevelSemesterUeAndHierarchy()
    {
        TeachingUnit ue = TeachingUnit.create("UE-DEV-L3-S5", "Dev", 5, 6);
        Course course = Course.create("DEV-L3-01", "Genie logiciel")
                .attachedTo(ue.id(), new BigDecimal("2"));
        Assessment assessment = new Assessment(UUID.randomUUID(), course.id(),
                null, "Examen", AssessmentType.EXAM, new BigDecimal("20"), 120,
                true, OffsetDateTime.now(), null);
        var units = List.of(
                new OrganizationalUnit("info", "MENTION_INFO",
                        "Mention Informatique", "", "MENTION", "sciences",
                        Map.of()),
                new OrganizationalUnit("info-l3", "MENTION_INFO_L3", "L3", "",
                        "NIVEAU", "info", Map.of()),
                new OrganizationalUnit("info-l3-dev", "DEV",
                        "Parcours Developpement", "", "PARCOURS", "info-l3",
                        Map.of()));
        var path = new AssessmentHierarchyService.Path(UUID.randomUUID(),
                UUID.randomUUID(), "DEV-L3-GROUPE-1", "Groupe 1", units);
        Map<UUID, TeachingUnit> byId = Map.of(ue.id(), ue);
        assertTrue(ExamListFilters.matches(assessment, course, byId,
                List.of(path), "L3", "5", ue.id().toString(), "info-l3-dev"));
        assertFalse(ExamListFilters.matches(assessment, course, byId,
                List.of(path), "L2", "5", "", ""));
        assertFalse(ExamListFilters.matches(assessment, course, byId,
                List.of(path), "L3", "6", "", ""));
    }

    @Test
    void wizardOrderPlacesBeforeInvigilators()
    {
        ScheduleDraft draft = new ScheduleDraft();
        assertEquals(1, ScheduleWizardServlet.firstMissingStep(draft));
    }

    @Test
    void benchLayoutCapacityCountsUsableSeats()
    {
        var layout = com.dess.scheduling.domain.RoomLayout.configured(
                java.util.List.of(7, 7), java.util.Set.of(3),
                java.util.Set.of(2));
        assertEquals(13, layout.usableSeats());
        assertEquals(14, layout.totalSeats());
    }
}
