package com.dess.shared.text;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds small XLSX workbooks in tests, laid out the way Excel saves them: text in shared
 * strings, numbers as numeric cells, empty cells left out.
 */
public final class XlsxFixture
{
    private static final String MAIN_NS =
            "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL_NS =
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

    private XlsxFixture()
    {
    }

    /**
     * @param rows cell texts, row by row; a value that looks like a number becomes a numeric
     *             cell and an empty value is left out
     * @return the workbook bytes
     */
    public static byte[] workbook(List<List<String>> rows)
    {
        List<String> shared = new ArrayList<>();
        StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                .append("<worksheet xmlns=\"").append(MAIN_NS).append("\"><sheetData>");
        for (int r = 0; r < rows.size(); r++)
        {
            sheet.append("<row r=\"").append(r + 1).append("\">");
            List<String> row = rows.get(r);
            for (int c = 0; c < row.size(); c++)
            {
                String value = row.get(c);
                if (value.isEmpty())
                {
                    continue;
                }
                String reference = (char) ('A' + c) + String.valueOf(r + 1);
                if (value.matches("-?\\d+(\\.\\d+)?"))
                {
                    sheet.append("<c r=\"").append(reference).append("\"><v>").append(value)
                            .append("</v></c>");
                }
                else
                {
                    int index = shared.indexOf(value);
                    if (index < 0)
                    {
                        shared.add(value);
                        index = shared.size() - 1;
                    }
                    sheet.append("<c r=\"").append(reference).append("\" t=\"s\"><v>")
                            .append(index).append("</v></c>");
                }
            }
            sheet.append("</row>");
        }
        sheet.append("</sheetData></worksheet>");

        StringBuilder strings = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                .append("<sst xmlns=\"").append(MAIN_NS).append("\">");
        for (String value : shared)
        {
            strings.append("<si><t>").append(escape(value)).append("</t></si>");
        }
        strings.append("</sst>");

        Map<String, String> parts = standardParts();
        parts.put("xl/worksheets/sheet1.xml", sheet.toString());
        parts.put("xl/sharedStrings.xml", strings.toString());
        return zip(parts);
    }

    /**
     * @return the workbook, relations and content types of a one-sheet workbook whose sheet is
     *         {@code xl/worksheets/sheet1.xml}
     */
    public static Map<String, String> standardParts()
    {
        Map<String, String> parts = new LinkedHashMap<>();
        parts.put("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"/>");
        parts.put("xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<workbook xmlns=\"" + MAIN_NS + "\" xmlns:r=\"" + REL_NS + "\"><sheets>"
                + "<sheet name=\"Feuille1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
        parts.put("xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"" + REL_NS + "/worksheet\""
                + " Target=\"worksheets/sheet1.xml\"/></Relationships>");
        return parts;
    }

    /**
     * @param parts zip entry names and their text
     * @return the zip bytes
     */
    public static byte[] zip(Map<String, String> parts)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out))
        {
            for (Map.Entry<String, String> part : parts.entrySet())
            {
                zip.putNextEntry(new ZipEntry(part.getKey()));
                zip.write(part.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
        return out.toByteArray();
    }

    private static String escape(String value)
    {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
