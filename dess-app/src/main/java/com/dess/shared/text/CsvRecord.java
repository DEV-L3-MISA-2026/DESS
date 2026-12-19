package com.dess.shared.text;

import java.util.List;

/**
 * One record of a CSV (comma-separated values) file.
 *
 * @param lineNumber physical line where the record starts, counted from 1
 * @param fields     field values, not trimmed
 */
public record CsvRecord(int lineNumber, List<String> fields)
{
    public CsvRecord
    {
        fields = List.copyOf(fields);
    }

    /**
     * @return true when every field is blank, such as an empty line
     */
    public boolean blank()
    {
        return fields.stream().allMatch(String::isBlank);
    }

    /**
     * @param index field position
     * @return the trimmed field, or an empty string when the record is shorter
     */
    public String field(int index)
    {
        return index >= 0 && index < fields.size() ? fields.get(index).trim() : "";
    }
}
