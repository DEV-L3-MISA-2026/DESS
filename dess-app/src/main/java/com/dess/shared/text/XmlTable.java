package com.dess.shared.text;

import com.dess.shared.i18n.Messages;

import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a flat XML (Extensible Markup Language) list into records, like a table.
 *
 * <p>The root element holds one element per record, and each record holds one element per
 * field. Attributes of a record are fields too. Element names do not matter except as
 * column names, so French and English names both work:</p>
 *
 * <pre>{@code
 * <etudiants>
 *   <etudiant>
 *     <nom>Rakoto</nom>
 *     <prenom>Hery</prenom>
 *   </etudiant>
 * </etudiants>
 * }</pre>
 *
 * <p>The first returned record is a header made of every field name, in the order they first
 * appear. Each other record starts at the line of its element, so reports point to the
 * right place in the file.</p>
 */
final class XmlTable
{
    private XmlTable()
    {
    }

    /**
     * @param content XML bytes
     * @return the header record, then one record per record element; empty when the root
     *         has no record
     * @throws TableFileException when the XML is malformed or nested deeper than a table
     */
    static List<CsvRecord> read(byte[] content)
    {
        List<String> columns = new ArrayList<>();
        List<Map<String, String>> values = new ArrayList<>();
        List<Integer> lines = new ArrayList<>();
        int rootLine = 1;

        XMLStreamReader reader = null;
        try
        {
            reader = SafeXml.open(content);
            int depth = 0;
            Map<String, String> record = null;
            String field = null;
            StringBuilder text = null;

            while (reader.hasNext())
            {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT)
                {
                    depth++;
                    int line = reader.getLocation().getLineNumber();
                    if (depth == 1)
                    {
                        rootLine = line;
                    }
                    else if (depth == 2)
                    {
                        record = new LinkedHashMap<>();
                        for (int i = 0; i < reader.getAttributeCount(); i++)
                        {
                            put(record, columns, reader.getAttributeLocalName(i),
                                    reader.getAttributeValue(i), line);
                        }
                        values.add(record);
                        lines.add(line);
                    }
                    else if (depth == 3)
                    {
                        field = reader.getLocalName();
                        text = new StringBuilder();
                    }
                    else
                    {
                        throw new TableFileException(Messages.get("tableFile.xmlTooDeep", line));
                    }
                }
                else if (event == XMLStreamConstants.END_ELEMENT)
                {
                    if (depth == 3)
                    {
                        put(record, columns, field, text.toString(),
                                reader.getLocation().getLineNumber());
                        field = null;
                    }
                    depth--;
                }
                else if (depth == 3 && (event == XMLStreamConstants.CHARACTERS
                        || event == XMLStreamConstants.CDATA))
                {
                    text.append(reader.getText());
                }
            }
        }
        catch (XMLStreamException exception)
        {
            int line = exception.getLocation() == null ? 0
                    : exception.getLocation().getLineNumber();
            throw new TableFileException(Messages.get("tableFile.xmlUnreadable", line),
                    exception);
        }
        finally
        {
            close(reader);
        }

        if (values.isEmpty())
        {
            return List.of();
        }
        List<CsvRecord> records = new ArrayList<>();
        records.add(new CsvRecord(rootLine, columns));
        for (int i = 0; i < values.size(); i++)
        {
            Map<String, String> record = values.get(i);
            List<String> fields = columns.stream().map(column -> record.getOrDefault(column, ""))
                    .toList();
            CsvRecord row = new CsvRecord(lines.get(i), fields);
            if (!row.blank())
            {
                records.add(row);
            }
        }
        return records.size() == 1 ? List.of() : records;
    }

    private static void put(Map<String, String> record, List<String> columns, String name,
                            String value, int line)
    {
        if (record.putIfAbsent(name, value) != null)
        {
            throw new TableFileException(Messages.get("tableFile.xmlRepeatedField", name, line));
        }
        if (!columns.contains(name))
        {
            columns.add(name);
        }
    }

    private static void close(XMLStreamReader reader)
    {
        if (reader == null)
        {
            return;
        }
        try
        {
            reader.close();
        }
        catch (XMLStreamException exception)
        {
            // Nothing is left to read; the result does not depend on closing.
        }
    }
}
