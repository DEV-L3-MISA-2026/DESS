package com.dess.shared.text;

import com.dess.shared.i18n.Messages;

import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reads the first sheet of an XLSX (Excel Open XML) workbook into records, with the JDK only.
 *
 * <p>An XLSX file is a zip archive of XML parts. The reader follows the workbook to its first
 * sheet, reads the shared strings, and returns one record per non-blank row. The record line
 * is the row number the spreadsheet shows. Cell values are read as stored: numbers lose
 * trailing zeros ("12.50" becomes "12.5"), and dates stay serial numbers, which the imports
 * do not need. Formulas give their last saved value.</p>
 */
final class XlsxSheet
{
    /** Stops zip bombs: a small upload must not expand to a large amount of memory. */
    static final long MAX_UNZIPPED_BYTES = 20L * 1024 * 1024;

    /** Wider rows are refused; the imports use a handful of columns. */
    static final int MAX_COLUMNS = 256;

    private static final String WORKBOOK = "xl/workbook.xml";
    private static final String WORKBOOK_RELATIONS = "xl/_rels/workbook.xml.rels";
    private static final String SHARED_STRINGS = "xl/sharedStrings.xml";

    /** Excel keeps 15 significant digits; more would show binary rounding noise. */
    private static final MathContext EXCEL_DIGITS = new MathContext(15);

    private XlsxSheet()
    {
    }

    /**
     * @param content XLSX file bytes
     * @return the non-blank rows of the first sheet, in order
     * @throws TableFileException when the file is not a readable workbook
     */
    static List<CsvRecord> read(byte[] content)
    {
        Map<String, byte[]> parts = unzip(content);
        try
        {
            String sheetPath = firstSheetPath(parts);
            byte[] sheet = parts.get(sheetPath);
            if (sheet == null)
            {
                throw unreadable(null);
            }
            byte[] strings = parts.get(SHARED_STRINGS);
            List<String> shared = strings == null ? List.of() : sharedStrings(strings);
            return rows(sheet, shared);
        }
        catch (XMLStreamException | RuntimeException exception)
        {
            if (exception instanceof TableFileException tableFileException)
            {
                throw tableFileException;
            }
            throw unreadable(exception);
        }
    }

    /**
     * Keeps only the XML parts, within the size limit.
     */
    private static Map<String, byte[]> unzip(byte[] content)
    {
        Map<String, byte[]> parts = new HashMap<>();
        long total = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content)))
        {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null)
            {
                String name = entry.getName();
                if (entry.isDirectory() || !(name.endsWith(".xml") || name.endsWith(".rels")))
                {
                    continue;
                }
                byte[] bytes = readLimited(zip, MAX_UNZIPPED_BYTES - total);
                total += bytes.length;
                parts.put(name, bytes);
            }
        }
        catch (IOException | IllegalArgumentException exception)
        {
            throw unreadable(exception);
        }
        if (!parts.containsKey(WORKBOOK))
        {
            throw unreadable(null);
        }
        return parts;
    }

    private static byte[] readLimited(InputStream in, long remaining) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) > 0)
        {
            read += n;
            if (read > remaining)
            {
                throw new TableFileException(Messages.get("tableFile.xlsxTooLarge"));
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    /**
     * The first sheet element of the workbook names a relation; the relation gives the path.
     */
    private static String firstSheetPath(Map<String, byte[]> parts) throws XMLStreamException
    {
        String relationId = null;
        XMLStreamReader workbook = SafeXml.open(parts.get(WORKBOOK));
        while (workbook.hasNext() && relationId == null)
        {
            if (workbook.next() == XMLStreamConstants.START_ELEMENT
                    && "sheet".equals(workbook.getLocalName()))
            {
                relationId = attribute(workbook, "id");
            }
        }
        byte[] relations = parts.get(WORKBOOK_RELATIONS);
        if (relationId == null || relations == null)
        {
            throw unreadable(null);
        }

        XMLStreamReader reader = SafeXml.open(relations);
        while (reader.hasNext())
        {
            if (reader.next() == XMLStreamConstants.START_ELEMENT
                    && "Relationship".equals(reader.getLocalName())
                    && relationId.equals(attribute(reader, "Id")))
            {
                String target = attribute(reader, "Target");
                if (target == null)
                {
                    break;
                }
                return target.startsWith("/") ? target.substring(1) : "xl/" + target;
            }
        }
        throw unreadable(null);
    }

    /**
     * Each {@code si} item is one string. Rich text splits it into runs; phonetic hints
     * ({@code rPh}) are not part of the value.
     */
    private static List<String> sharedStrings(byte[] part) throws XMLStreamException
    {
        List<String> strings = new ArrayList<>();
        XMLStreamReader reader = SafeXml.open(part);
        StringBuilder current = null;
        boolean inText = false;
        int phonetic = 0;
        while (reader.hasNext())
        {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT)
            {
                switch (reader.getLocalName())
                {
                    case "si" -> current = new StringBuilder();
                    case "rPh" -> phonetic++;
                    case "t" -> inText = phonetic == 0 && current != null;
                    default ->
                    {
                    }
                }
            }
            else if (event == XMLStreamConstants.END_ELEMENT)
            {
                switch (reader.getLocalName())
                {
                    case "si" ->
                    {
                        strings.add(current == null ? "" : current.toString());
                        current = null;
                    }
                    case "rPh" -> phonetic--;
                    case "t" -> inText = false;
                    default ->
                    {
                    }
                }
            }
            else if (inText && (event == XMLStreamConstants.CHARACTERS
                    || event == XMLStreamConstants.CDATA))
            {
                current.append(reader.getText());
            }
        }
        return strings;
    }

    private static List<CsvRecord> rows(byte[] sheet, List<String> shared) throws XMLStreamException
    {
        List<CsvRecord> records = new ArrayList<>();
        XMLStreamReader reader = SafeXml.open(sheet);

        List<String> fields = null;
        int rowNumber = 0;
        int nextColumn = 0;
        String cellType = null;
        int cellColumn = 0;
        StringBuilder value = null;
        boolean inValue = false;

        while (reader.hasNext())
        {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT)
            {
                switch (reader.getLocalName())
                {
                    case "row" ->
                    {
                        String r = attribute(reader, "r");
                        rowNumber = r == null ? rowNumber + 1 : Integer.parseInt(r);
                        fields = new ArrayList<>();
                        nextColumn = 0;
                    }
                    case "c" ->
                    {
                        String reference = attribute(reader, "r");
                        cellColumn = reference == null ? nextColumn : column(reference);
                        cellType = attribute(reader, "t");
                        value = new StringBuilder();
                    }
                    // "v" holds the stored value; "t" holds inline string text.
                    case "v", "t" -> inValue = value != null;
                    default ->
                    {
                    }
                }
            }
            else if (event == XMLStreamConstants.END_ELEMENT)
            {
                switch (reader.getLocalName())
                {
                    case "v", "t" -> inValue = false;
                    case "c" ->
                    {
                        String text = cellText(cellType, value.toString(), shared);
                        if (!text.isEmpty())
                        {
                            if (cellColumn >= MAX_COLUMNS)
                            {
                                throw new TableFileException(
                                        Messages.get("tableFile.tooManyColumns", MAX_COLUMNS));
                            }
                            while (fields.size() <= cellColumn)
                            {
                                fields.add("");
                            }
                            fields.set(cellColumn, text);
                        }
                        nextColumn = cellColumn + 1;
                        value = null;
                    }
                    case "row" ->
                    {
                        CsvRecord record = new CsvRecord(rowNumber, fields);
                        if (!record.blank())
                        {
                            records.add(record);
                        }
                        fields = null;
                    }
                    default ->
                    {
                    }
                }
            }
            else if (inValue && (event == XMLStreamConstants.CHARACTERS
                    || event == XMLStreamConstants.CDATA))
            {
                value.append(reader.getText());
            }
        }
        return records;
    }

    /**
     * @param type  cell type attribute: s shared string, inlineStr, str formula text, b
     *              boolean, e error, d date, or absent for a number
     * @param raw   stored value
     * @param shared shared strings of the workbook
     * @return the text the import reads
     */
    static String cellText(String type, String raw, List<String> shared)
    {
        if (raw.isEmpty())
        {
            return "";
        }
        if (type == null || "n".equals(type))
        {
            return number(raw);
        }
        return switch (type)
        {
            case "s" -> shared.get(Integer.parseInt(raw.trim()));
            case "b" -> "1".equals(raw.trim()) ? "TRUE" : "FALSE";
            default -> raw;
        };
    }

    /**
     * "1001" stays "1001", "12.300000000000001" becomes "12.3", "1E3" becomes "1000".
     */
    private static String number(String raw)
    {
        try
        {
            return new BigDecimal(raw.trim()).round(EXCEL_DIGITS).stripTrailingZeros()
                    .toPlainString();
        }
        catch (NumberFormatException exception)
        {
            return raw;
        }
    }

    /**
     * @param reference cell reference such as "B7"
     * @return the zero-based column, 1 for "B"
     */
    static int column(String reference)
    {
        int column = 0;
        int i = 0;
        while (i < reference.length() && Character.isLetter(reference.charAt(i)))
        {
            column = column * 26 + (Character.toUpperCase(reference.charAt(i)) - 'A' + 1);
            i++;
            if (column > MAX_COLUMNS * 100)
            {
                break;
            }
        }
        return column - 1;
    }

    private static String attribute(XMLStreamReader reader, String localName)
    {
        for (int i = 0; i < reader.getAttributeCount(); i++)
        {
            if (localName.equals(reader.getAttributeLocalName(i)))
            {
                return reader.getAttributeValue(i);
            }
        }
        return null;
    }

    private static TableFileException unreadable(Exception cause)
    {
        return new TableFileException(Messages.get("tableFile.xlsxUnreadable"), cause);
    }
}
