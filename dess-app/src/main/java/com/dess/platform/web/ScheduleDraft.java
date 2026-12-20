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
    private String courseId;
    private String assessmentId;
    private String sessionKind = "NORMAL";
    private String roomId;
    private String startsAt;
    private String endsAt;
    private final Set<Long> candidateIds = new LinkedHashSet<>();
    private final Set<Long> invigilatorIds = new LinkedHashSet<>();
    private boolean sessionKindChosen;
    private boolean candidatesChosen;
    private boolean invigilatorsChosen;
    private boolean placementChosen;
    private String placementMode = "ASSIGNED";
    private final java.util.Map<Long, Integer> placementSeats =
            new java.util.LinkedHashMap<>();
    private final java.util.List<Integer> blockedSeats = new java.util.ArrayList<>();
    private boolean slotChosen;
    private boolean endManuallyChanged;
    private Clock clock = Clock.system(ZoneId.of("Indian/Antananarivo"));
    private UUID clientRequestId = UUID.randomUUID();

    /** Test seam that pins "today" for the past-date rule. */
    ScheduleDraft withClock(Clock clock)
    {
        this.clock = Objects.requireNonNull(clock, "clock is required");
        return this;
    }

    public String getCourseId()
    {
        return courseId;
    }

    public String getAssessmentId()
    {
        return assessmentId;
    }

    public String getSessionKind() { return sessionKind; }
    public void setSessionKind(String value) {
        sessionKind = "RETAKE".equals(value) ? "RETAKE" : "NORMAL";
    }
    /** Step 2 submitted: the session type was explicitly chosen. */
    public void chooseSessionKind(String value) {
        setSessionKind(value);
        sessionKindChosen = true;
        candidatesChosen = false;
        candidateIds.clear();
    }
    public boolean hasSessionKindChoice() { return sessionKindChosen; }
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
    /**
     * True once the user changed the end time themselves, or applied a
     * proposed slot. While false, the end is only the initial setting:
     * start plus the official exam duration, recalculated whenever the
     * exam or the start changes. Once true, the chosen end is respected
     * exactly, even when it differs from the official duration.
     */
    public boolean isEndManuallyChanged()
    {
        return endManuallyChanged;
    }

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
        rememberSlotCriteria(room, start, end, true);
    }

    /**
     * Same as {@link #rememberSlotCriteria(String, String, String)}, and
     * records whether the end was chosen by the user (typed end, applied
     * proposal) or is still the automatic initial setting.
     */
    public void rememberSlotCriteria(String room, String start, String end,
                                     boolean endManual)
    {
        String rememberedRoom = room == null || room.isBlank() ? roomId : room;
        boolean roomChanged = !java.util.Objects.equals(rememberedRoom, roomId);
        boolean same = java.util.Objects.equals(rememberedRoom, roomId)
                && java.util.Objects.equals(start, startsAt)
                && java.util.Objects.equals(end, endsAt);
        roomId = rememberedRoom;
        startsAt = start;
        endsAt = end;
        endManuallyChanged = endManual;
        if (!same)
        {
            slotChosen = false;
            placementChosen = false;
            if (roomChanged)
            {
                placementSeats.clear();
            }
            // Kept invigilators must be ranked and checked again for the
            // new room and time at step 4, never dropped silently.
            invigilatorsChosen = false;
        }
    }

    /**
     * Sets the initial end to start plus the official exam duration,
     * while the user has not changed the end themselves. This is only
     * the starting setting, never a lock: a manual end is kept exactly.
     * It also repairs a draft remembered before this rule existed, for
     * example 09:00 to 11:00 kept for a 60 minute exam, as long as that
     * end was never changed by the user in the draft.
     *
     * @param durationMinutes official duration of the chosen exam
     * @return true when the end was recalculated
     */
    public boolean applyInitialDuration(int durationMinutes)
    {
        if (endManuallyChanged || durationMinutes <= 0 || startsAt == null
                || startsAt.isBlank())
        {
            return false;
        }
        LocalDateTime start;
        try
        {
            start = LocalDateTime.parse(startsAt.trim());
        }
        catch (DateTimeParseException exception)
        {
            return false;
        }
        LocalDateTime end = start.plusMinutes(durationMinutes);
        if (!end.toLocalDate().equals(start.toLocalDate()))
        {
            return false;
        }
        String initialEnd = end.toString();
        if (initialEnd.equals(endsAt))
        {
            return false;
        }
        endsAt = initialEnd;
        slotChosen = false;
        invigilatorsChosen = false;
        return true;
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

    public boolean hasPlacementChoice()
    {
        return placementChosen;
    }

    public String getPlacementMode()
    {
        return placementMode;
    }

    public java.util.Map<Long, Integer> getPlacementSeats()
    {
        return java.util.Map.copyOf(placementSeats);
    }

    public java.util.List<Integer> getBlockedSeats()
    {
        return java.util.List.copyOf(blockedSeats);
    }

    /**
     * Step 4 places: free explicit, or every candidate seated, never on a
     * blocked or already occupied shared-room seat.
     */
    public boolean setPlacement(PlacementForm.Proposal proposal,
                                java.util.Set<Integer> occupiedSeats,
                                Map<String, String> errors)
    {
        placementMode = proposal.mode().name();
        placementSeats.clear();
        placementSeats.putAll(proposal.seats());
        blockedSeats.clear();
        blockedSeats.addAll(proposal.blockedSeats());
        if (proposal.mode() == com.dess.assessment.domain.PlacementMode.FREE)
        {
            placementChosen = true;
            return true;
        }
        if (!placementSeats.keySet().containsAll(candidateIds))
        {
            errors.put("form", Messages.get("placement.allCandidates"));
            placementChosen = false;
            return false;
        }
        if (placementSeats.values().stream().anyMatch(seat ->
                blockedSeats.contains(seat)
                        || (occupiedSeats != null && occupiedSeats.contains(seat))))
        {
            errors.put("form", Messages.get("placement.seatTaken"));
            placementChosen = false;
            return false;
        }
        if (new java.util.HashSet<>(placementSeats.values()).size()
                != placementSeats.size())
        {
            errors.put("form", Messages.get("placement.seatTaken"));
            placementChosen = false;
            return false;
        }
        placementChosen = true;
        return true;
    }

    /** True once step 5 was submitted, even with zero invigilators. */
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
    /**
     * Step 1, course first: the exam must belong to the chosen course.
     * Changing the course clears the exam and everything after it.
     */
    public boolean setCourseAssessment(String course, String value,
                                       Set<String> knownCourseIds,
                                       Map<String, String> assessmentCourseIds,
                                       Map<String, String> errors)
    {
        if (course == null || course.isBlank()
                || !knownCourseIds.contains(course))
        {
            errors.put("courseId", "Choisissez d’abord un cours dans la liste.");
            return false;
        }
        if (value == null || value.isBlank()
                || !course.equals(assessmentCourseIds.get(value)))
        {
            errors.put("assessmentId",
                    "Choisissez un examen rattaché au cours sélectionné.");
            return false;
        }
        if (!course.equals(courseId))
        {
            assessmentId = null;
        }
        courseId = course;
        return setAssessment(value, assessmentCourseIds.keySet(), errors);
    }

    /** Direct entry from an exam detail: course is derived from the exam. */
    public boolean setAssessmentWithCourse(String course, String value,
                                           Set<String> knownIds,
                                           Map<String, String> errors)
    {
        courseId = course;
        return setAssessment(value, knownIds, errors);
    }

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
            sessionKindChosen = false;
            sessionKind = "NORMAL";
            invigilatorsChosen = false;
            slotChosen = false;
            endManuallyChanged = false;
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
        return setSlot(room, start, end, knownRoomIds, errors,
                endManuallyChanged);
    }

    /**
     * Same as {@link #setSlot(String, String, String, Set, Map)}, and
     * records whether the end was changed by the user. A different
     * session duration stays accepted either way, with a warning only.
     */
    public boolean setSlot(String room, String start, String end,
                           Set<String> knownRoomIds, Map<String, String> errors,
                           boolean endManual)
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
        endManuallyChanged = endManual;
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
