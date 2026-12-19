package com.dess.academic.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StudentGroupTest
{
    @Test
    void aNameOfTheMaximumLengthIsAccepted()
    {
        StudentGroup group = new StudentGroup("G1", "G".repeat(StudentGroup.NAME_MAX_LENGTH), "unit", 1);

        assertEquals(StudentGroup.NAME_MAX_LENGTH, group.name().length());
    }

    @Test
    void aLongerNameIsRefusedBeforeItReachesTheDatabase()
    {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new StudentGroup("G1", "G".repeat(StudentGroup.NAME_MAX_LENGTH + 1), "unit", 1));

        assertEquals("Le nom du groupe ne doit pas dépasser 200 caractères", error.getMessage());
    }

    @Test
    void renamingToALongerNameIsRefusedToo()
    {
        StudentGroup group = new StudentGroup("G1", "Groupe A", "unit", 1);

        assertThrows(IllegalArgumentException.class, () -> group.renamed("G".repeat(201)));
    }
}
