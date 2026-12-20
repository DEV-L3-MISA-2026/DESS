package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

import com.dess.shared.i18n.Messages;

/**
 * Professor attendance page for one invigilated session: scan, manual
 * roll call, live counters, placement mode, real seat plan, closure
 * and history. Presence and seat are shown as separate informations.
 */
public final class AttendanceView implements PageView
{
    public record CandidateRow(long personId, String name, String groupLabel,
                               String statusLabel, String statusKind, String markedAt,
                               String proposedSeat, String actualSeat,
                               String searchText)
    {
        public long getPersonId() { return personId; }
        public String getName() { return name; }
        public String getGroupLabel() { return groupLabel; }
        public String getStatusLabel() { return statusLabel; }
        public String getStatusKind() { return statusKind; }
        public String getMarkedAt() { return markedAt; }
        public String getProposedSeat() { return proposedSeat; }
        public String getActualSeat() { return actualSeat; }
        public String getSearchText() { return searchText; }
    }

    public record SeatCell(int number, String state, String label,
                           String sessionLabel, long personId)
    {
        public int getNumber() { return number; }
        public String getState() { return state; }
        public String getLabel() { return label; }
        public String getSessionLabel() { return sessionLabel; }
        public long getPersonId() { return personId; }
    }

    private final PageChrome chrome;
    private final String sessionId;
    private final String assessment;
    private final String course;
    private final String room;
    private final String startsAt;
    private final String endsAt;
    private final String placementMode;
    private final boolean closed;
    private final String closedLabel;
    private final int expected;
    private final int present;
    private final int late;
    private final int absent;
    private final int notCalled;
    private final int copies;
    private final List<CandidateRow> candidates;
    private final List<SeatCell> seats;
    private final List<String> history;
    private final String sharedLabel;
    private boolean admin;
    private boolean started = true;
    private String notStartedLabel = "";

    public AttendanceView(String sessionId, String assessment, String course,
                          String room, String startsAt, String endsAt,
                          String placementMode, boolean closed, String closedLabel,
                          int expected, int present, int late, int absent,
                          int notCalled, int copies,
                          List<CandidateRow> candidates, List<SeatCell> seats,
                          List<String> history, String sharedLabel)
    {
        this.chrome = PageChrome.builder(Messages.get("attendance.title"),
                        Messages.get("professor.context"), "professor-exams",
                        "/WEB-INF/views/professor/attendance.jsp")
                .description(Messages.get("attendance.description"))
                .breadcrumb(Messages.get("nav.professorExams"), "/app/professor")
                .build();
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.assessment = assessment;
        this.course = course;
        this.room = room;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.placementMode = placementMode;
        this.closed = closed;
        this.closedLabel = closedLabel == null ? "" : closedLabel;
        this.expected = expected;
        this.present = present;
        this.late = late;
        this.absent = absent;
        this.notCalled = notCalled;
        this.copies = copies;
        this.candidates = List.copyOf(candidates);
        this.seats = List.copyOf(seats);
        this.history = List.copyOf(history);
        this.sharedLabel = sharedLabel == null ? "" : sharedLabel;
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getSessionId() { return sessionId; }
    public String getAssessment() { return assessment; }
    public String getCourse() { return course; }
    public String getRoom() { return room; }
    public String getStartsAt() { return startsAt; }
    public String getEndsAt() { return endsAt; }
    public String getPlacementMode() { return placementMode; }
    public boolean isFreePlacement() { return "FREE".equals(placementMode); }
    public boolean isClosed() { return closed; }
    public String getClosedLabel() { return closedLabel; }
    public int getExpected() { return expected; }
    public int getPresent() { return present; }
    public int getLate() { return late; }
    public int getAbsent() { return absent; }
    public int getNotCalled() { return notCalled; }
    public int getCopies() { return copies; }
    public List<CandidateRow> getCandidates() { return candidates; }
    public List<SeatCell> getSeats() { return seats; }
    public List<String> getHistory() { return history; }
    public String getSharedLabel() { return sharedLabel; }
    public boolean isAdmin() { return admin; }
    public boolean isStarted() { return started; }
    public String getNotStartedLabel() { return notStartedLabel; }
    public String getFormAction()
    {
        return (admin ? "/app/exam-sessions/attendance?sessionId="
                : "/app/professor/attendance?sessionId=") + sessionId;
    }
    public String getBackUrl()
    {
        return admin ? "/app/exam-sessions/detail?sessionId=" + sessionId
                : "/app/professor/session?sessionId=" + sessionId;
    }
    public AttendanceView withAccess(boolean admin, boolean started,
                                     String notStartedLabel)
    {
        this.admin = admin;
        this.started = started;
        this.notStartedLabel = notStartedLabel == null ? "" : notStartedLabel;
        return this;
    }
}
