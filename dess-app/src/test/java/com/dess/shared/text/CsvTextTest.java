package com.dess.shared.text;

import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Reading CSV files as spreadsheets save them (used by the result sheet import, ASM-2). */
class CsvTextTest
{
    @Test
    void readsSemicolonsQuotesAndLineBreaksWithTheirLineNumbers()
    {
        List<CsvRecord> records = CsvText.read(("a;b\r\n\"x;1\";\"say \"\"hi\"\"\"\r\n"
                + "\r\n\"two\nlines\";z\r\n").getBytes(StandardCharsets.UTF_8));

        assertEquals(3, records.size());
        assertEquals(List.of("x;1", "say \"hi\""), records.get(1).fields());
        assertEquals(4, records.get(2).lineNumber());
        assertEquals("two\nlines", records.get(2).field(0));
        assertEquals("", records.get(2).field(5));
    }

    @Test
    void fallsBackToWindows1252AndDropsTheByteOrderMark()
    {
        assertEquals("Prénom", CsvText.decode("Prénom".getBytes(Charset.forName("windows-1252"))));
        assertEquals("nom", CsvText.decode("\uFEFFnom".getBytes(StandardCharsets.UTF_8)));
        assertEquals("", CsvText.decode(null));
    }

    @Test
    void picksTheSeparatorOfTheFirstLine()
    {
        assertEquals(';', CsvText.separator("a;b,c;d\n1,5;2"));
        assertEquals(',', CsvText.separator("a,b\n"));
        assertEquals('\t', CsvText.separator("a\tb\n"));
        assertEquals(',', CsvText.separator("\"a;b\",c\n"));
    }

    @Test
    void headerKeysIgnoreCaseAccentsAndPunctuation()
    {
        assertEquals("numerodinscription", CsvText.headerKey(" Numéro d'inscription "));
        assertEquals("note20", CsvText.headerKey("Note /20"));
    }
}
