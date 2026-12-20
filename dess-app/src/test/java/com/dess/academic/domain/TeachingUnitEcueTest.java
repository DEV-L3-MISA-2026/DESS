package com.dess.academic.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class TeachingUnitEcueTest
{
    @Test
    void oneUeHoldsSeveralEcue()
    {
        TeachingUnit ue = TeachingUnit.create("UE-DEV-L3-S5",
                "Developpement logiciel (L3)", 5, 6);
        Course ecue1 = Course.create("DEV-L3-01", "Genie logiciel")
                .attachedTo(ue.id(), new BigDecimal("2"));
        Course ecue2 = Course.create("DEV-L3-02", "Developpement web avance")
                .attachedTo(ue.id(), new BigDecimal("2"));
        assertEquals(ue.id(), ecue1.teachingUnitId());
        assertEquals(ue.id(), ecue2.teachingUnitId());
        assertEquals("UE-DEV-L3-S5, Semestre 5", ue.shortLabel());
    }

    @Test
    void ecueRefusesASecondDifferentUe()
    {
        TeachingUnit first = TeachingUnit.create("UE-DEV-L3-S5", "Dev", 5, 6);
        TeachingUnit second = TeachingUnit.create("UE-RES-L3-S5", "Res", 5, 6);
        Course ecue = Course.create("DEV-L3-01", "Genie logiciel")
                .attachedTo(first.id(), new BigDecimal("2"));
        assertThrows(IllegalStateException.class,
                () -> ecue.attachedTo(second.id(), new BigDecimal("1")));
        // Same UE again is fine, coefficient can be corrected.
        assertEquals(new BigDecimal("3"),
                ecue.attachedTo(first.id(), new BigDecimal("3")).coefficient());
    }

    @Test
    void courseOutsideUniversityHasNoUe()
    {
        Course lycee = Course.create("MATH-2NDE", "Mathematiques Seconde");
        assertNull(lycee.teachingUnitId());
        assertNull(lycee.coefficient());
    }

    @Test
    void invalidUeAndCoefficientAreRefused()
    {
        assertThrows(IllegalArgumentException.class,
                () -> TeachingUnit.create("UE-X", "X", 13, 6));
        assertThrows(IllegalArgumentException.class,
                () -> TeachingUnit.create("UE-X", "X", 5, 0));
        assertThrows(IllegalArgumentException.class,
                () -> Course.create("DEV-L3-01", "Genie logiciel")
                        .attachedTo(UUID.randomUUID(), BigDecimal.ZERO));
    }

    @Test
    void seedUaTemplateIsMentionNiveauParcours() throws Exception
    {
        String xml = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/resources/examples/universite-antananarivo-test.xml"));
        org.junit.jupiter.api.Assertions.assertTrue(
                xml.contains("Mention Informatique"));
        org.junit.jupiter.api.Assertions.assertTrue(
                xml.contains("id=\"ua-sciences-info-l3-developpement\""));
        org.junit.jupiter.api.Assertions.assertTrue(
                xml.contains("id=\"ua-sciences-info-l3-reseaux\""));
        org.junit.jupiter.api.Assertions.assertTrue(
                xml.contains("<allow parent=\"MENTION\" child=\"NIVEAU\"/>"));
        org.junit.jupiter.api.Assertions.assertTrue(
                xml.contains("<allow parent=\"NIVEAU\" child=\"PARCOURS\"/>"));
        org.junit.jupiter.api.Assertions.assertFalse(xml.contains("G5"));
    }
}
