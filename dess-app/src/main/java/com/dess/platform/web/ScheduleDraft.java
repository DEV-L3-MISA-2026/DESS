package com.dess.platform.web;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.dess.shared.i18n.Messages;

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
    private boolean candidatesChosen;
    private boolean invigilatorsChosen;
    private boolean slotChosen;
    private Clock clock = Clock.system(ZoneId.of("Indian/Antananarivo"));
    private UUID clientRequestId = UUID.randomUUID();

    /** Test seam that pins "today" for the past-date rule. */
    ScheduleDraft withClock(Clock clock)
    {
        this.clock = Objects.requireNonNull(clock, "clock is required");
        return this;
    }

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

    public UUID getClientRequestId()
    {
        return clientRequestId;
    }

    public List<Long> getInvigilatorIds()
    {
        return List.copyOf(invigilatorIds);
    }

    public boolean hasAssessment()
    {
        return assessmentId != null && !assessmentId.isBlank();
    }

    /** True only when room and times passed step 3 validation. */
    public boolean hasSlot()
    {
        return slotChosen && hasSlotCriteria();
    }

    /** True when date, times and room criteria are remembered, valid or not. */
    public boolean hasSlotCriteria()
    {
        return roomId != null && !roomId.isBlank()
                && startsAt != null && !startsAt.isBlank()
                && endsAt != null && !endsAt.isBlank();
    }

    /**
     * Remembers step 3 criteria exactly as typed, without validating them,
     * so going back, reloading or re-ranking rooms never loses the hours.
     * A blank room keeps the previously remembered room: a room that just
     * became blocked is rendered disabled and is not submitted by browsers,
     * and the user must still see which room no longer fits.
     */
    public void rememberSlotCriteria(String room, String start, String end)
    {
        String rememberedRoom = room == null || room.isBlank() ? roomId : room;
        boolean same = java.util.Objects.equals(rememberedRoom, roomId)
                && java.util.Objects.equals(start, startsAt)
                && java.util.Objects.equals(end, endsAt);
        roomId = rememberedRoom;
        startsAt = start;
        endsAt = end;
        if (!same)
        {
            slotChosen = false;
            // Kept invigilators must be ranked and checked again for the
            // new room and time at step 4, never dropped silently.
            invigilatorsChosen = false;
        }
    }

    /** Criteria stay remembered, but step 3 must validate them again. */
    public void markSlotUnconfirmed()
    {
        slotChosen = false;
    }

    /** True once step 2 was submitted, even with zero candidates. */
    public boolean hasCandidatesChoice()
    {
        return candidatesChosen;
    }

    /** True once step 4 was submitted, even with zero invigilators. */
    public boolean hasInvigilatorsChoice()
    {
        return invigilatorsChosen;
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
            errors.put("assessmentId", Messages.get("examSessions.chooseAssessmentList"));
            return false;
        }

        if (!value.equals(assessmentId))
        {
            roomId = null;
            startsAt = null;
            endsAt = null;
            candidateIds.clear();
            invigilatorIds.clear();
            candidatesChosen = false;
            invigilatorsChosen = false;
            slotChosen = false;
            clientRequestId = UUID.randomUUID();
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
            errors.put("roomId", Messages.get("examSessions.chooseRoomList"));
        }

        LocalDateTime startTime = parseMoment(start, "startsAt",
                Messages.get("examSessions.startRequired"), errors);
        LocalDateTime endTime = parseMoment(end, "endsAt",
                Messages.get("examSessions.endRequired"), errors);

        if (startTime != null && endTime != null && !startTime.isBefore(endTime))
        {
            errors.put("endsAt", Messages.get("examSessions.endAfterStart"));
        }

        if (startTime != null && endTime != null && errors.isEmpty())
        {
            requireWeekday(startTime.toLocalDate(), "startsAt", errors);
            requireWeekday(endTime.toLocalDate(), "endsAt", errors);
            requireNotPast(startTime.toLocalDate(), "startsAt", errors);
            requireNotPast(endTime.toLocalDate(), "endsAt", errors);
        }

        if (!errors.isEmpty())
        {
            return false;
        }

        boolean sameSlot = java.util.Objects.equals(room, roomId)
                && java.util.Objects.equals(start, startsAt)
                && java.util.Objects.equals(end, endsAt);
        roomId = room;
        startsAt = start;
        endsAt = end;
        slotChosen = true;
        if (!sameSlot)
        {
            invigilatorsChosen = false;
        }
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
            errors.put(field, Messages.get("examSessions.dateFormat"));
            return null;
        }
    }

    private void requireWeekday(LocalDate day, String field, Map<String, String> errors)
    {
        if (day.getDayOfWeek() == DayOfWeek.SATURDAY
                || day.getDayOfWeek() == DayOfWeek.SUNDAY)
        {
            errors.put(field, Messages.get("examSessions.weekendDate"));
        }
    }

    private void requireNotPast(LocalDate day, String field, Map<String, String> errors)
    {
        if (day.isBefore(LocalDate.now(clock.withZone(ZoneId.of("Indian/Antananarivo")))))
        {
            errors.put(field, Messages.get("examSessions.pastDate"));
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
                errors.put("candidates", Messages.get("examSessions.personNotEligible",
                        personId));
                return false;
            }
        }

        if (!candidateIds.equals(new LinkedHashSet<>(parsed)))
        {
            slotChosen = false;
            invigilatorsChosen = false;
        }
        candidateIds.clear();
        candidateIds.addAll(parsed);
        candidatesChosen = true;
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
                errors.put("invigilators", Messages.get("examSessions.personNotTeacher",
                        personId));
                return false;
            }
        }

        invigilatorIds.clear();
        invigilatorIds.addAll(parsed);
        invigilatorsChosen = true;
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
                errors.put(field, Messages.get("examSessions.choosePeopleList"));
                return null;
            }

            if (!seen.add(personId))
            {
                errors.put(field, Messages.get("examSessions.personDuplicate"));
                return null;
            }

            parsed.add(personId);
        }

        return parsed;
    }
}
