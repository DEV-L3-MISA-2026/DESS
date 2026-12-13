package com.dess.platform.export;

import java.time.format.DateTimeFormatter;

import com.dess.platform.export.TimetableConstraints.GroupConstraint;
import com.dess.platform.export.TimetableConstraints.Interval;
import com.dess.platform.export.TimetableConstraints.RoomConstraint;
import com.dess.platform.export.TimetableConstraints.TeacherConstraint;

/**
 * @brief Serializes a constraints snapshot as UTF-8 JSON.
 *
 * <p>The writer is intentionally small: the application has no JSON library
 * and the document is flat enough that a dependency is not justified. The
 * format is documented in {@code docs/timetable-constraints.md}; the
 * {@code format} field is versioned so a solver can reject a different
 * schema.</p>
 */
public final class TimetableConstraintsJson
{
    private static final DateTimeFormatter INSTANT =
            DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private TimetableConstraintsJson()
    {
    }

    /**
     * @param constraints snapshot to serialize
     * @return a JSON object, with two-space indentation and a final newline
     */
    public static String serialize(TimetableConstraints constraints)
    {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"format\": ").append(quote(constraints.format())).append(",\n");
        json.append("  \"generatedAt\": ")
                .append(quote(INSTANT.format(constraints.generatedAt()))).append(",\n");
        json.append("  \"from\": ").append(quote(constraints.from().toString())).append(",\n");
        json.append("  \"to\": ").append(quote(constraints.to().toString())).append(",\n");
        json.append("  \"timeZone\": \"UTC\",\n");
        json.append("  \"intervalSemantics\": \"half-open [startsAt, endsAt)\",\n");

        json.append("  \"rooms\": [");
        for (int i = 0; i < constraints.rooms().size(); i++)
        {
            RoomConstraint room = constraints.rooms().get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\n");
            json.append("      \"id\": ").append(quote(room.id().toString())).append(",\n");
            json.append("      \"code\": ").append(quote(room.code())).append(",\n");
            json.append("      \"name\": ").append(quote(room.name())).append(",\n");
            json.append("      \"capacity\": ").append(room.capacity()).append(",\n");
            json.append("      \"busy\": ");
            appendIntervals(json, room.busy(), "      ");
            json.append("\n    }");
        }
        json.append(constraints.rooms().isEmpty() ? "],\n" : "\n  ],\n");

        json.append("  \"teachers\": [");
        for (int i = 0; i < constraints.teachers().size(); i++)
        {
            TeacherConstraint teacher = constraints.teachers().get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\n");
            json.append("      \"personId\": ").append(teacher.personId()).append(",\n");
            json.append("      \"resourceId\": ")
                    .append(quote(teacher.resourceId().toString())).append(",\n");
            json.append("      \"firstName\": ").append(quote(teacher.firstName())).append(",\n");
            json.append("      \"lastName\": ").append(quote(teacher.lastName())).append(",\n");
            json.append("      \"email\": ").append(quote(teacher.email())).append(",\n");
            json.append("      \"academicRank\": ")
                    .append(quote(teacher.academicRank())).append(",\n");
            json.append("      \"busy\": ");
            appendIntervals(json, teacher.busy(), "      ");
            json.append("\n    }");
        }
        json.append(constraints.teachers().isEmpty() ? "],\n" : "\n  ],\n");

        json.append("  \"groups\": [");
        for (int i = 0; i < constraints.groups().size(); i++)
        {
            GroupConstraint group = constraints.groups().get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\n");
            json.append("      \"id\": ").append(quote(group.id().toString())).append(",\n");
            json.append("      \"code\": ").append(quote(group.code())).append(",\n");
            json.append("      \"name\": ").append(quote(group.name())).append(",\n");
            json.append("      \"academicPeriodId\": ").append(group.academicPeriodId())
                    .append(",\n");
            json.append("      \"size\": ").append(group.size()).append(",\n");
            json.append("      \"busy\": ");
            appendIntervals(json, group.busy(), "      ");
            json.append("\n    }");
        }
        json.append(constraints.groups().isEmpty() ? "]\n" : "\n  ]\n");

        json.append("}\n");
        return json.toString();
    }

    private static void appendIntervals(StringBuilder json, java.util.List<Interval> intervals,
                                        String indent)
    {
        if (intervals.isEmpty())
        {
            json.append("[]");
            return;
        }
        json.append("[\n");
        for (int i = 0; i < intervals.size(); i++)
        {
            Interval interval = intervals.get(i);
            json.append(indent).append("  {\"startsAt\": ")
                    .append(quote(INSTANT.format(interval.startsAt())))
                    .append(", \"endsAt\": ")
                    .append(quote(INSTANT.format(interval.endsAt()))).append('}');
            json.append(i + 1 < intervals.size() ? ",\n" : "\n");
        }
        json.append(indent).append(']');
    }

    private static String quote(String value)
    {
        StringBuilder quoted = new StringBuilder(value.length() + 2);
        quoted.append('"');
        for (int i = 0; i < value.length(); i++)
        {
            char character = value.charAt(i);
            switch (character)
            {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\b' -> quoted.append("\\b");
                case '\f' -> quoted.append("\\f");
                case '\n' -> quoted.append("\\n");
                case '\r' -> quoted.append("\\r");
                case '\t' -> quoted.append("\\t");
                default ->
                {
                    if (character < 0x20)
                    {
                        quoted.append(String.format("\\u%04x", (int) character));
                    }
                    else
                    {
                        quoted.append(character);
                    }
                }
            }
        }
        return quoted.append('"').toString();
    }
}
