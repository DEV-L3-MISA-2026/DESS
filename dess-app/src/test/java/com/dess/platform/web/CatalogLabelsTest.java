package com.dess.platform.web;

import com.dess.academic.domain.Course;
import com.dess.academic.domain.StudentGroup;
import com.dess.shared.i18n.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Courses and class groups are named for people, never by their codes (R1). */
class CatalogLabelsTest
{
    @AfterEach
    void resetLocale()
    {
        Messages.clear();
    }

    @Test
    void anActiveCourseIsNamedByItsTitleOnly()
    {
        Course course = new Course(UUID.randomUUID(), "CRS-8F2A", "Algorithms", true, Instant.now());

        assertEquals("Algorithms", CatalogLabels.course(course));
    }

    @Test
    void anInactiveCourseGetsATranslatedSuffix()
    {
        Course course = new Course(UUID.randomUUID(), "CRS-8F2A", "Algorithmique", false, Instant.now());

        Messages.use(Locale.FRENCH);
        assertEquals("Algorithmique (inactif)", CatalogLabels.course(course));
    }

    @Test
    void aGroupIsNamedByItsNameAndAnInactiveOneSaysSo()
    {
        StudentGroup active = new StudentGroup("L3-A", "Licence 3 A", "unit-1", 1L);
        StudentGroup inactive = new StudentGroup(UUID.randomUUID(), "L3-B", "Licence 3 B",
                "unit-1", 1L, false, Instant.now());

        assertEquals("Licence 3 A", CatalogLabels.group(active));
        assertEquals("Licence 3 B (inactive)", CatalogLabels.group(inactive));
    }

    @Test
    void aGroupWithAKnownPeriodNamesThePeriod()
    {
        StudentGroup group = new StudentGroup("L3-A", "Licence 3 A", "unit-1", 1L);

        assertEquals("Licence 3 A \u00b7 2026-2027 S1",
                CatalogLabels.group(group, java.util.Map.of(1L, "2026-2027 S1")));
        assertEquals("Licence 3 A", CatalogLabels.group(group, java.util.Map.of()));
    }
}
