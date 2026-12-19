package com.dess.shared.text;

import com.dess.shared.i18n.Messages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that uploaded tables are read the same way whether they come as CSV, XLSX or XML,
 * and that damaged or hostile files are refused with a clear message.
 */
class TableFileTest
{
    private static final Set<TableFile.Format> ALL = EnumSet.of(TableFile.Format.CSV,
            TableFile.Format.XLSX, TableFile.Format.XML);
    private static final String MAIN_NS =
            "http://schemas.openxmlformats.org/spreadsheetml/2006/main";

    @BeforeEach
    void setUp()
    {
        Messages.use(Locale.ENGLISH);
    }

    @AfterEach
    void tearDown()
    {
        Messages.clear();
    }

    @Test
    void formatComesFromTheFirstBytes()
    {
        assertEquals(TableFile.Format.XLSX, TableFile.detect(XlsxFixture.workbook(List.of())));
        assertEquals(TableFile.Format.XML, TableFile.detect(utf8("\uFEFF  \n<etudiants/>")));
        assertEquals(TableFile.Format.XLS, TableFile.detect(new byte[]{(byte) 0xD0, (byte) 0xCF,
                0x11, (byte) 0xE0, 0, 0}));
        assertEquals(TableFile.Format.CSV, TableFile.detect(utf8("nom;prenom\n")));
        assertEquals(TableFile.Format.CSV, TableFile.detect(new byte[0]));
    }

    @Test
    void xlsxRowsKeepTheSpreadsheetRowNumberAndSkipBlankRows()
    {
        byte[] workbook = XlsxFixture.workbook(List.of(
                List.of("matricule", "nom", "note"),
                List.of("REG-1", "Lovelace", "12.5"),
                List.of("", "", ""),
                List.of("REG-2", "", "9")));

        List<CsvRecord> records = TableFile.read(workbook, ALL);

        assertEquals(3, records.size());
        assertEquals(List.of(1, 2, 4), records.stream().map(CsvRecord::lineNumber).toList());
        assertEquals(List.of("REG-1", "Lovelace", "12.5"), records.get(1).fields());
        assertEquals(List.of("REG-2", "", "9"), records.get(2).fields());
    }

    @Test
    void xlsxNumbersAreShownAsTheSpreadsheetShowsThem()
    {
        byte[] workbook = sheet("<row r=\"1\"><c r=\"A1\"><v>12.300000000000001</v></c>"
                + "<c r=\"B1\"><v>1001</v></c><c r=\"C1\" t=\"n\"><v>12.50</v></c>"
                + "<c r=\"D1\"><v>1E3</v></c><c r=\"E1\" t=\"b\"><v>1</v></c></row>", null);

        List<CsvRecord> records = TableFile.read(workbook, ALL);

        assertEquals(List.of("12.3", "1001", "12.5", "1000", "TRUE"), records.get(0).fields());
    }

    @Test
    void xlsxInlineTextRichTextAndMissingCellsAreRead()
    {
        String strings = "<sst xmlns=\"" + MAIN_NS + "\"><si><r><t>Ra</t></r><r><t>koto</t></r>"
                + "<rPh><t>ラコト</t></rPh></si><si><t xml:space=\"preserve\">Héry &amp; Soa</t></si></sst>";
        byte[] workbook = sheet("<row r=\"3\"><c r=\"C3\" t=\"s\"><v>0</v></c>"
                + "<c r=\"D3\" t=\"inlineStr\"><is><t>en ligne</t></is></c>"
                + "<c r=\"F3\" t=\"s\"><v>1</v></c></row>", strings);

        CsvRecord record = TableFile.read(workbook, ALL).get(0);

        assertEquals(3, record.lineNumber());
        assertEquals(List.of("", "", "Rakoto", "en ligne", "", "Héry & Soa"), record.fields());
    }

    @Test
    void xlsxReadsTheFirstSheetNamedByTheWorkbook()
    {
        Map<String, String> parts = XlsxFixture.standardParts();
        parts.put("xl/workbook.xml", "<workbook xmlns=\"" + MAIN_NS + "\" xmlns:r=\"rel\">"
                + "<sheets><sheet name=\"Notes\" sheetId=\"2\" r:id=\"rId7\"/>"
                + "<sheet name=\"Autre\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
        parts.put("xl/_rels/workbook.xml.rels", "<Relationships>"
                + "<Relationship Id=\"rId1\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId7\" Target=\"/xl/worksheets/notes.xml\"/></Relationships>");
        parts.put("xl/worksheets/sheet1.xml", worksheet("<row r=\"1\"><c r=\"A1\"><v>1</v></c></row>"));
        parts.put("xl/worksheets/notes.xml", worksheet("<row r=\"1\"><c r=\"A1\"><v>2</v></c></row>"));

        assertEquals(List.of("2"), TableFile.read(XlsxFixture.zip(parts), ALL).get(0).fields());
    }

    @Test
    void damagedXlsxIsRefusedWithAClearMessage()
    {
        TableFileException damaged = assertThrows(TableFileException.class,
                () -> TableFile.read(utf8("PK\u0003\u0004not really a zip"), ALL));
        assertTrue(damaged.getMessage().startsWith("The Excel file (.xlsx) cannot be read."),
                damaged.getMessage());

        Map<String, String> parts = XlsxFixture.standardParts();
        parts.remove("xl/_rels/workbook.xml.rels");
        assertThrows(TableFileException.class, () -> TableFile.read(XlsxFixture.zip(parts), ALL));
    }

    @Test
    void xlsxThatExpandsTooMuchIsRefused()
    {
        Map<String, String> parts = XlsxFixture.standardParts();
        parts.put("xl/worksheets/sheet1.xml",
                worksheet("<row/>".repeat((int) (XlsxSheet.MAX_UNZIPPED_BYTES / 6) + 1)));

        TableFileException exception = assertThrows(TableFileException.class,
                () -> TableFile.read(XlsxFixture.zip(parts), ALL));
        assertTrue(exception.getMessage().contains("too much data"), exception.getMessage());
    }

    @Test
    void oldExcelAndFormatsTheImportDoesNotTakeAreRefused()
    {
        TableFileException old = assertThrows(TableFileException.class, () -> TableFile.read(
                new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 0, 0}, ALL));
        assertTrue(old.getMessage().contains("(.xls)"), old.getMessage());

        TableFileException xml = assertThrows(TableFileException.class, () -> TableFile.read(
                utf8("<notes/>"), EnumSet.of(TableFile.Format.CSV, TableFile.Format.XLSX)));
        assertEquals("This file looks like XML. Accepted formats: CSV, XLSX.", xml.getMessage());
    }

    @Test
    void xmlRecordsBecomeRowsWithTheLineOfTheirElement()
    {
        List<CsvRecord> records = TableFile.read(utf8("""
                <?xml version="1.0" encoding="UTF-8"?>
                <etudiants>
                  <etudiant matricule="2026-0001">
                    <nom>Rakoto</nom>
                    <prenom>Héry</prenom>
                  </etudiant>
                  <etudiant>
                    <prenom>Soa</prenom>
                    <nom><![CDATA[Rabe & fils]]></nom>
                    <matricule>2026-0002</matricule>
                  </etudiant>
                  <etudiant/>
                </etudiants>
                """), ALL);

        assertEquals(3, records.size());
        assertEquals(List.of("matricule", "nom", "prenom"), records.get(0).fields());
        assertEquals(3, records.get(1).lineNumber());
        assertEquals(List.of("2026-0001", "Rakoto", "Héry"), records.get(1).fields());
        assertEquals(7, records.get(2).lineNumber());
        assertEquals(List.of("2026-0002", "Rabe & fils", "Soa"), records.get(2).fields());
    }

    @Test
    void xmlWithoutRecordsIsEmpty()
    {
        assertTrue(TableFile.read(utf8("<etudiants>\n</etudiants>"), ALL).isEmpty());
    }

    @Test
    void xmlExternalEntitiesAreNeverRead(@TempDir Path folder) throws IOException
    {
        Path secret = Files.writeString(folder.resolve("secret.txt"), "TOP-SECRET");
        String xml = "<?xml version=\"1.0\"?>\n<!DOCTYPE etudiants [<!ENTITY x SYSTEM \""
                + secret.toUri() + "\">]>\n<etudiants><etudiant><nom>&x;</nom></etudiant></etudiants>";

        TableFileException exception = assertThrows(TableFileException.class,
                () -> TableFile.read(utf8(xml), ALL));
        assertFalse(exception.getMessage().contains("TOP-SECRET"));
    }

    @Test
    void badXmlNamesTheLine()
    {
        TableFileException malformed = assertThrows(TableFileException.class,
                () -> TableFile.read(utf8("<etudiants>\n<etudiant>\n<nom>Rakoto</prenom>"), ALL));
        assertEquals("The XML file is not well formed (line 3).", malformed.getMessage());

        TableFileException deep = assertThrows(TableFileException.class,
                () -> TableFile.read(utf8("<a>\n<b>\n<c>\n<d/></c></b></a>"), ALL));
        assertTrue(deep.getMessage().startsWith("Line 4: the XML is nested too deeply."),
                deep.getMessage());

        TableFileException repeated = assertThrows(TableFileException.class,
                () -> TableFile.read(utf8("<a>\n<b>\n<nom>x</nom>\n<nom>y</nom></b></a>"), ALL));
        assertEquals("The field nom appears twice in the record on line 4.",
                repeated.getMessage());
    }

    @Test
    void csvIsStillReadAsBefore()
    {
        List<CsvRecord> records = TableFile.read(utf8("nom;note\nRakoto;12,5\n"), ALL);

        assertEquals(List.of("Rakoto", "12,5"), records.get(1).fields());
    }

    private static byte[] sheet(String rows, String sharedStrings)
    {
        Map<String, String> parts = XlsxFixture.standardParts();
        parts.put("xl/worksheets/sheet1.xml", worksheet(rows));
        if (sharedStrings != null)
        {
            parts.put("xl/sharedStrings.xml", sharedStrings);
        }
        return XlsxFixture.zip(parts);
    }

    private static String worksheet(String rows)
    {
        return "<worksheet xmlns=\"" + MAIN_NS + "\"><sheetData>" + rows
                + "</sheetData></worksheet>";
    }

    private static byte[] utf8(String text)
    {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
