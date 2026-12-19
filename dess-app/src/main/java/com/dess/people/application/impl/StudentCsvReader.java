package com.dess.people.application.impl;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads CSV (comma-separated values) text into records.
 *
 * <p>Spreadsheets in French locales save CSV with semicolons and Windows-1252, so the reader
 * accepts commas, semicolons or tabs and falls back to Windows-1252 when the bytes are not
 * valid UTF-8. Quoted fields may hold separators, doubled quotes and line breaks.</p>
 */
final class StudentCsvReader
{
    /**
     * One record of the file.
     *
     * @param lineNumber physical line where the record starts, counted from 1
     * @param fields     field values, not trimmed
     */
    record CsvRecord(int lineNumber, List<String> fields)
    {
        CsvRecord
        {
            fields = List.copyOf(fields);
        }

        boolean blank()
        {
            return fields.stream().allMatch(String::isBlank);
        }
    }

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private StudentCsvReader()
    {
    }

    /**
     * @param content raw bytes
     * @return the decoded text without a byte order mark
     */
    static String decode(byte[] content)
    {
        if (content == null || content.length == 0)
        {
            return "";
        }
        String text;
        try
        {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
        }
        catch (CharacterCodingException exception)
        {
            text = new String(content, WINDOWS_1252);
        }
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    /**
     * @param text decoded file text
     * @return the separator used by the first line: semicolon, tab or comma
     */
    static char separator(String text)
    {
        int end = text.indexOf('\n');
        String first = end < 0 ? text : text.substring(0, end);
        int semicolons = count(first, ';');
        int tabs = count(first, '\t');
        int commas = count(first, ',');
        if (semicolons >= commas && semicolons >= tabs && semicolons > 0)
        {
            return ';';
        }
        if (tabs > commas)
        {
            return '\t';
        }
        return ',';
    }

    /**
     * @param text      decoded file text
     * @param separator field separator
     * @return every record, blank ones included, with its starting line number
     */
    static List<CsvRecord> parse(String text, char separator)
    {
        List<CsvRecord> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        int line = 1;
        int recordLine = 1;
        int length = text.length();

        for (int i = 0; i < length; i++)
        {
            char c = text.charAt(i);
            if (quoted)
            {
                if (c == '"')
                {
                    if (i + 1 < length && text.charAt(i + 1) == '"')
                    {
                        field.append('"');
                        i++;
                    }
                    else
                    {
                        quoted = false;
                    }
                }
                else
                {
                    if (c == '\n')
                    {
                        line++;
                    }
                    field.append(c);
                }
            }
            else if (c == '"' && field.toString().isBlank())
            {
                field.setLength(0);
                quoted = true;
            }
            else if (c == separator)
            {
                fields.add(field.toString());
                field.setLength(0);
            }
            else if (c == '\r')
            {
                // Windows line ends: the following \n closes the record.
            }
            else if (c == '\n')
            {
                fields.add(field.toString());
                records.add(new CsvRecord(recordLine, fields));
                fields = new ArrayList<>();
                field.setLength(0);
                line++;
                recordLine = line;
            }
            else
            {
                field.append(c);
            }
        }

        if (!fields.isEmpty() || field.length() > 0)
        {
            fields.add(field.toString());
            records.add(new CsvRecord(recordLine, fields));
        }
        return records;
    }

    private static int count(String text, char wanted)
    {
        int count = 0;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++)
        {
            char c = text.charAt(i);
            if (c == '"')
            {
                quoted = !quoted;
            }
            else if (c == wanted && !quoted)
            {
                count++;
            }
        }
        return count;
    }
}
