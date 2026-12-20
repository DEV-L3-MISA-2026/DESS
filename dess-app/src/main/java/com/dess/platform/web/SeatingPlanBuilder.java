package com.dess.platform.web;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.dess.academic.application.GroupEnrollmentService;
import com.dess.academic.application.StudentGroupService;
import com.dess.assessment.application.SeatAutoAssigner;
import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.ExamSession;
import com.dess.assessment.domain.SeatAssignment;
import com.dess.people.application.PeopleService;
import com.dess.people.domain.StudentProfile;
import com.dess.platform.web.view.Option;
import com.dess.platform.web.view.SeatingLegendItem;
import com.dess.platform.web.view.SeatingRow;
import com.dess.platform.web.view.SeatingSeatCell;
import com.dess.platform.web.view.SeatingView;
import com.dess.scheduling.domain.Room;
import com.dess.scheduling.domain.RoomLayout;
import com.dess.shared.i18n.Messages;

/**
 * Builds the shared room seating plan view model.
 *
 * <p>One builder serves the administrator seating page, where seats can be
 * changed, and the professor session detail, which is read only. Both show
 * the same plan: board, door, aisles, desk icons, legend and counters.
 * Overlapping sessions sharing the room appear in one common plan; a single
 * session or a single level keeps the simple view with no invented label.</p>
 */
final class SeatingPlanBuilder
{
    private final PeopleService peopleService;
    private Map<Long, String> registrations;
    private final GroupEnrollmentService groupEnrollmentService;
    private final StudentGroupService studentGroupService;

    SeatingPlanBuilder(PeopleService peopleService,
                       GroupEnrollmentService groupEnrollmentService,
                       StudentGroupService studentGroupService)
    {
        this.peopleService = peopleService;
        this.groupEnrollmentService = groupEnrollmentService;
        this.studentGroupService = studentGroupService;
    }

    /** One candidate of one session sharing the room. */
    record CandidateInfo(UUID sessionId, long personId, String name,
                         String groupKey, String groupLabel, String sessionLabel)
    {
        String key()
        {
            return sessionId + ":" + personId;
        }
    }

    /** The built plan plus the printable seat list and the candidate options. */
    record Built(SeatingView.Plan plan, List<SeatingRow> seats,
                 List<Option> candidates, List<CandidateInfo> candidateInfos)
    {
    }

    List<CandidateInfo> candidateInfos(List<ExamSession> shared,
                                       Map<UUID, Assessment> assessments,
                                       Map<UUID, String> assessmentLabels)
    {
        List<CandidateInfo> candidates = new ArrayList<>();
        for (ExamSession sharedSession : shared)
        {
            String label = AssessmentPresentation.label(sharedSession.assessmentId(),
                    assessmentLabels);
            for (Long personId : sharedSession.candidatePersonIds())
            {
                candidates.add(candidateInfo(sharedSession, personId, label, assessments));
            }
        }
        candidates.sort(Comparator.comparing(CandidateInfo::groupLabel)
                .thenComparing(CandidateInfo::name));
        return candidates;
    }

    List<SeatAutoAssigner.Candidate> autoCandidates(List<ExamSession> shared,
                                                    List<CandidateInfo> infos)
    {
        boolean multiSession = shared.size() > 1;
        return infos.stream()
                .map(info -> new SeatAutoAssigner.Candidate(info.sessionId(), info.personId(),
                        !info.groupKey().isBlank() ? info.groupKey()
                                : (multiSession ? "session:" + info.sessionId() : ""),
                        info.name()))
                .toList();
    }

    /**
     * @param shared sessions sharing the room, this one included
     * @param room the room, or {@code null} when it no longer exists
     * @param roomLabel display label of the room
     * @param sharedSeats every seat assignment of the shared plan
     * @param proposed preview assignments, empty outside an automatic preview
     * @param previewMode automatic mode being previewed, blank when none
     * @param previewRedo whether the preview redoes automatic seats
     * @param selectedCandidateKey candidate kept selected after an error, may be null
     * @return the plan, the printable list and the candidate options
     */
    Built build(List<ExamSession> shared, Map<UUID, Assessment> assessments,
                Map<UUID, String> assessmentLabels, Room room, String roomLabel,
                List<SeatAssignment> sharedSeats, List<SeatAssignment> proposed,
                String previewMode, boolean previewRedo, String selectedCandidateKey)
    {
        List<CandidateInfo> candidates = candidateInfos(shared, assessments, assessmentLabels);
        Map<String, CandidateInfo> candidateByKey = new LinkedHashMap<>();
        candidates.forEach(info -> candidateByKey.put(info.key(), info));

        Map<Integer, SeatAssignment> seatByNumber = new LinkedHashMap<>();
        Map<String, SeatAssignment> seatByCandidate = new HashMap<>();
        for (SeatAssignment seat : sharedSeats)
        {
            seatByNumber.put(seat.seatNumber(), seat);
            seatByCandidate.put(seat.sessionId() + ":" + seat.personId(), seat);
        }
        Map<Integer, SeatAssignment> proposedByNumber = new LinkedHashMap<>();
        proposed.forEach(seat -> proposedByNumber.put(seat.seatNumber(), seat));

        RoomLayout layout = room == null
                ? RoomLayout.defaultForCapacity(Math.max(1, candidates.size()))
                : room.effectiveLayout();
        boolean multiSession = shared.size() > 1;
        Map<String, Integer> colorByLegend = new LinkedHashMap<>();
        Map<String, int[]> legendCounts = new LinkedHashMap<>();
        Map<String, String[]> legendText = new LinkedHashMap<>();
        for (CandidateInfo info : candidates)
        {
            String key = legendKey(info, multiSession);
            colorByLegend.putIfAbsent(key, colorByLegend.size() % 6);
            int[] counts = legendCounts.computeIfAbsent(key, ignored -> new int[2]);
            counts[0]++;
            if (seatByCandidate.containsKey(info.key())
                    || proposedByNumber.values().stream().anyMatch(s ->
                    (s.sessionId() + ":" + s.personId()).equals(info.key())))
            {
                counts[1]++;
            }
            legendText.putIfAbsent(key, new String[] {
                    info.groupLabel().isBlank() ? info.sessionLabel() : info.groupLabel(),
                    info.sessionLabel()});
        }
        boolean multiGroup = colorByLegend.size() > 1;
        List<SeatingLegendItem> legend = new ArrayList<>();
        if (multiSession || multiGroup)
        {
            legendCounts.forEach((key, counts) -> legend.add(new SeatingLegendItem(
                    legendText.get(key)[0], legendText.get(key)[1], counts[0], counts[1],
                    colorByLegend.get(key))));
        }

        List<List<SeatingSeatCell>> rows = new ArrayList<>();
        int occupied = 0;
        int free = 0;
        int blocked = 0;
        for (RoomLayout.SeatPosition position : layout.positions())
        {
            while (rows.size() < position.row())
            {
                rows.add(new ArrayList<>());
            }
            int seatNumber = position.seatNumber();
            SeatAssignment proposedSeat = proposedByNumber.get(seatNumber);
            SeatAssignment seat = proposedSeat == null
                    ? seatByNumber.get(seatNumber) : proposedSeat;
            boolean isBlocked = layout.isBlocked(seatNumber);
            String state;
            CandidateInfo info = null;
            if (isBlocked)
            {
                state = "blocked";
                blocked++;
            }
            else if (seat != null)
            {
                state = proposedSeat == null ? "occupied" : "proposed";
                occupied++;
                info = candidateByKey.get(seat.sessionId() + ":" + seat.personId());
            }
            else
            {
                state = "free";
                free++;
            }
            String name = info == null ? "" : info.name();
            String group = info == null ? "" : info.groupLabel();
            String aria = switch (state)
            {
                case "blocked" -> Messages.get("seating.seatAriaBlocked", seatNumber,
                        position.row());
                case "free" -> Messages.get("seating.seatAriaFree", seatNumber, position.row());
                default -> Messages.get("seating.seatAriaOccupied", seatNumber, position.row(),
                        name, group.isBlank() ? (info == null ? "" : info.sessionLabel()) : group);
            };
            int gridColumn = position.column();
            for (Integer aisle : layout.aisleAfterColumns())
            {
                if (position.column() > aisle)
                {
                    gridColumn++;
                }
            }
            rows.get(position.row() - 1).add(new SeatingSeatCell(seatNumber, position.row(),
                    position.column(), gridColumn, state, name, initials(name), group,
                    info == null ? "" : info.sessionLabel(),
                    seat == null ? "" : seat.sessionId().toString(),
                    seat == null ? 0 : seat.personId(),
                    seat == null ? "" : seat.source().name(),
                    info == null ? 0 : colorByLegend.getOrDefault(
                            legendKey(info, multiSession), 0),
                    aria, (name + " " + group + " " + (info == null ? "" : info.sessionLabel()))
                            .toLowerCase(Locale.ROOT)));
        }
        int gridColumns = layout.columns() + layout.aisleAfterColumns().size();

        List<Option> candidateOptions = candidates.stream()
                .map(info -> Option.of(info.key(), candidateOptionLabel(info, seatByCandidate),
                        info.key().equals(selectedCandidateKey)))
                .toList();
        List<Option> unseated = candidates.stream()
                .filter(info -> !seatByCandidate.containsKey(info.key()))
                .map(info -> Option.of(info.key(), candidateOptionLabel(info, seatByCandidate)))
                .toList();
        List<SeatingRow> seatRows = sharedSeats.stream()
                .map(seat -> {
                    CandidateInfo info = candidateByKey.get(
                            seat.sessionId() + ":" + seat.personId());
                    return new SeatingRow(seat.seatNumber(), seat.personId(),
                            info == null ? personName(seat.personId()) : info.name(),
                            info == null ? "" : info.groupLabel(),
                            info == null ? "" : info.sessionLabel(), seat.source().name());
                })
                .toList();
        int seatedCandidates = (int) candidates.stream()
                .filter(info -> seatByCandidate.containsKey(info.key())).count();

        SeatingView.Plan plan = new SeatingView.Plan(rows, legend, unseated, gridColumns,
                layout.usableSeats(), occupied, free, blocked, candidates.size(),
                seatedCandidates, multiSession, shared.size(), multiGroup,
                room != null && room.hasConfiguredLayout(), roomLabel,
                previewMode == null ? "" : previewMode,
                previewRedo, proposedByNumber.size());
        return new Built(plan, seatRows, candidateOptions, candidates);
    }

    String personName(long personId)
    {
        // The registration number tells two students with the same name apart;
        // the internal person number is never shown.
        String registration = registrations().get(personId);
        String fallback = Messages.get("seating.candidate",
                registration == null ? "" : registration).trim();
        if (peopleService == null)
        {
            return fallback;
        }
        String suffix = registration == null ? "" : " (" + registration + ")";
        return peopleService.findById(personId)
                .map(person -> (person.firstName() + " " + person.lastName()).trim() + suffix)
                .filter(name -> !name.isBlank())
                .orElse(fallback);
    }

    private Map<Long, String> registrations()
    {
        if (registrations == null)
        {
            java.util.List<StudentProfile> students = peopleService == null ? null
                    : peopleService.listStudents();
            registrations = students == null ? Map.of()
                    : students.stream()
                            .filter(student -> student.registrationNumber() != null)
                            .collect(java.util.stream.Collectors.toMap(
                                    StudentProfile::personId,
                                    StudentProfile::registrationNumber,
                                    (first, second) -> first));
        }
        return registrations;
    }

    private CandidateInfo candidateInfo(ExamSession session, long personId, String sessionLabel,
                                        Map<UUID, Assessment> assessments)
    {
        String groupKey = "";
        String groupLabel = "";
        Assessment assessment = assessments.get(session.assessmentId());
        UUID preferredGroup = assessment == null ? null : assessment.studentGroupId();
        if (groupEnrollmentService != null && studentGroupService != null)
        {
            List<UUID> groupIds = groupEnrollmentService.listByStudent(personId).stream()
                    .map(enrollment -> enrollment.groupId()).toList();
            UUID chosen = preferredGroup != null && groupIds.contains(preferredGroup)
                    ? preferredGroup : (groupIds.isEmpty() ? null : groupIds.get(0));
            if (chosen != null)
            {
                var group = studentGroupService.findById(chosen).orElse(null);
                if (group != null)
                {
                    groupKey = group.id().toString();
                    groupLabel = group.code() == null || group.code().isBlank()
                            ? group.name() : group.code() + " - " + group.name();
                }
            }
        }
        if (groupLabel.isBlank() && preferredGroup != null && studentGroupService != null)
        {
            var group = studentGroupService.findById(preferredGroup).orElse(null);
            if (group != null)
            {
                groupKey = group.id().toString();
                groupLabel = group.code() == null || group.code().isBlank()
                        ? group.name() : group.code() + " - " + group.name();
            }
        }
        return new CandidateInfo(session.id(), personId, personName(personId), groupKey,
                groupLabel, sessionLabel);
    }

    private String legendKey(CandidateInfo info, boolean multiSession)
    {
        if (!info.groupKey().isBlank())
        {
            return "group:" + info.groupKey() + "|" + info.sessionId();
        }
        return multiSession ? "session:" + info.sessionId() : "single";
    }

    private String candidateOptionLabel(CandidateInfo info,
                                        Map<String, SeatAssignment> seatByCandidate)
    {
        StringBuilder label = new StringBuilder(info.name());
        if (!info.groupLabel().isBlank())
        {
            label.append(" - ").append(info.groupLabel());
        }
        SeatAssignment seat = seatByCandidate.get(info.key());
        if (seat != null)
        {
            label.append(" - ").append(Messages.get("seating.seat")).append(" ")
                    .append(seat.seatNumber());
        }
        return label.toString();
    }

    private String initials(String name)
    {
        if (name == null || name.isBlank())
        {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (String part : name.trim().split("\\s+"))
        {
            if (!part.isEmpty() && result.length() < 2)
            {
                result.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return result.toString();
    }
}
