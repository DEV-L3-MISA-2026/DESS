package com.dess.platform.web;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @brief Codes and keys come from names, without accents, and never clash.
 */
class CodesTest
{
    @Test
    void aCodeIsTheUpperCaseNameWithoutAccents()
    {
        assertEquals("FACULTE_DES_SCIENCES", Codes.code("Faculté des sciences", List.of()));
        assertEquals("L1", Codes.code("L1", List.of()));
    }

    @Test
    void aTakenCodeGetsANumberWithoutRegardToCase()
    {
        assertEquals("L1_2", Codes.code("L1", List.of("l1")));
        assertEquals("L1_3", Codes.code("L1", List.of("L1", "L1_2")));
    }

    @Test
    void aNameWithoutLettersOrDigitsFallsBackToADefault()
    {
        assertEquals("UNIT", Codes.code("¤¤", List.of()));
    }

    @Test
    void aKeyStartsWithALetter()
    {
        assertEquals("nom_du_doyen", Codes.key("Nom du doyen", List.of()));
        assertEquals("f_2024", Codes.key("2024", List.of()));
        assertEquals("e_mail_2", Codes.key("E mail", List.of("e_mail")));
    }
}
