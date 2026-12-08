package com.dess.platform.web;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @brief Session-scoped draft of the step-by-step exam scheduling wizard.
 *
 * <p>The draft only holds raw values. Every step validates its own input
 * against reference lists supplied by the servlet, so the draft stays
 * unit-testable without services.</p>
 */
public final class ScheduleDraft
{
    private String assessmentId;
    private String roomId;
    private String startsAt;
    private String endsAt;
    private final Set<Long> candidateIds = new LinkedHashSet<>();
    private final Set<Long> invigilatorIds = new LinkedHashSet<>();

    public String getAssessmentId()
    {
        return assessmentId;
    }

    public String getRoomId()
    {
        return roomId;
    }

    public String getStartsAt()
    {
        return startsAt;
    }

    public String getEndsAt()
    {
        return endsAt;
    }

    public List<Long> getCandidateIds()
    {
        return List.copyOf(candidateIds);
    }

    public List<Long> getInvigilatorIds()
    {
        return List.copyOf(invigilatorIds);
    }

    public boolean hasAssessment()
    {
        return assessmentId != null && !assessmentId.isBlank();
    }

    public boolean hasSlot()
    {
        return roomId != null && !roomId.isBlank()
                && startsAt != null && !startsAt.isBlank()
                && endsAt != null && !endsAt.isBlank();
    }

    /**
     * Stores the chosen assessment when it exists.
     *
     * @param value submitted assessment id
     * @param knownIds ids the select offered
     * @param errors field errors to fill
     * @return true when stored
     */
    public boolean setAssessment(String value, Set<String> knownIds,
                                 Map<String, String> errors)
    {
        if (value == null || value.isBlank() || !knownIds.contains(value))
        {
            errors.put("assessmentId", "Choose an assessment from the list.");
            return false;
        }

        assessmentId = value;
        return true;
    }

    /**
     * Stores the chosen room and time range.
     *
     * @param room submitted room id
     * @param start submitted start, {@code yyyy-MM-ddTHH:mm}
     * @param end submitted end, {@code yyyy-MM-ddTHH:mm}
     * @param knownRoomIds ids the select offered
     * @param errors field errors to fill
     * @return true when stored
     */
    public boolean setSlot(String room, String start, String end,
                           Set<String> knownRoomIds, Map<String, String> errors)
    {
        if (room == null || room.isBlank() || !knownRoomIds.contains(room))
        {
            errors.put("roomId", "Choose a room from the list.");
        }

        LocalDateTime startTime = parseMoment(start, "startsAt",
                "Enter the start date and time.", errors);
        LocalDateTime endTime = parseMoment(end, "endsAt",
                "Enter the end date and time.", errors);

        if (startTime != null && endTime != null && !startTime.isBefore(endTime))
        {
            errors.put("endsAt", "The end must be after the start.");
        }

        if (!errors.isEmpty())
        {
            return false;
        }

        roomId = room;
        startsAt = start;
        endsAt = end;
        return true;
    }

    private static LocalDateTime parseMoment(String value, String field, String emptyMessage,
                                             Map<String, String> errors)
    {
        if (value == null || value.isBlank())
        {
            errors.put(field, emptyMessage);
            return null;
        }

        try
        {
            return LocalDateTime.parse(value.trim());
        }
        catch (DateTimeParseException exception)
        {
            errors.put(field, "Use the format yyyy-MM-ddTHH:mm.");
            return null;
        }
    }

    /**
     * Stores the chosen candidates when every id is eligible.
     *
     * @param rawIds submitted person ids, may be null or empty
     * @param eligibleIds ids the eligibility check accepts for the assessment
     * @param errors field errors to fill
     * @return true when stored
     */
    public boolean setCandidates(List<String> rawIds, Set<Long> eligibleIds,
                                 Map<String, String> errors)
    {
        List<Long> parsed = parseIds(rawIds, "candidates", errors);

        if (parsed == null)
        {
            return false;
        }

        for (long personId : parsed)
        {
            if (!eligibleIds.contains(personId))
            {
                errors.put("candidates",
                        "Person " + personId + " is not eligible for this assessment.");
                return false;
            }
        }

        candidateIds.clear();
        candidateIds.addAll(parsed);
        return true;
    }

    /**
     * Stores the chosen invigilators when every id is a teacher.
     *
     * @param rawIds submitted person ids, may be null or empty
     * @param teacherIds ids the teacher list offers
     * @param errors field errors to fill
     * @return true when stored
     */
    public boolean setInvigilators(List<String> rawIds, Set<Long> teacherIds,
                                   Map<String, String> errors)
    {
        List<Long> parsed = parseIds(rawIds, "invigilators", errors);

        if (parsed == null)
        {
            return false;
        }

        for (long personId : parsed)
        {
            if (!teacherIds.contains(personId))
            {
                errors.put("invigilators",
                        "Person " + personId + " is not a teacher.");
                return false;
            }
        }

        invigilatorIds.clear();
        invigilatorIds.addAll(parsed);
        return true;
    }

    private static List<Long> parseIds(List<String> rawIds, String field,
                                       Map<String, String> errors)
    {
        List<Long> parsed = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();

        if (rawIds == null)
        {
            return parsed;
        }

        for (String raw : rawIds)
        {
            if (raw == null || raw.isBlank())
            {
                continue;
            }

            long personId;

            try
            {
                personId = Long.parseLong(raw.trim());

                if (personId <= 0)
                {
                    throw new NumberFormatException("person id must be positive");
                }
            }
            catch (NumberFormatException exception)
            {
                errors.put(field, "Choose people from the list.");
                return null;
            }

            if (!seen.add(personId))
            {
                errors.put(field, "A person cannot appear twice.");
                return null;
            }

            parsed.add(personId);
        }

        return parsed;
    }
}
