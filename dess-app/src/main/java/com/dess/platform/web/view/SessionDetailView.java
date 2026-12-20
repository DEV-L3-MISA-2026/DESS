package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/** Editable exam session detail: candidates, invigilators, reschedule. */
public final class SessionDetailView implements PageView
{
    private final PageChrome chrome;
    private final String sessionId;
    private final String assessmentId;
    private final String assessmentTitle;
    private final String courseLabel;
    private final String roomLabel;
    private final String startsAtLabel;
    private final String endsAtLabel;
    private final String startsAtInput;
    private final String endsAtInput;
    private final String roomId;
    private final boolean cancelled;
    private final String cancelledLabel;
    private final List<Option> candidateOptions;
    private final List<InvigilatorChoice> invigilatorOptions;
    private final List<Option> roomOptions;
    private final Map<String, String> errors;
    private final RoomAvailabilityPanel roomAvailability;
    private String section = "hub";
    private java.util.List<String> presenceRows = java.util.List.of();
    private String presenceCounters = "";
    private boolean presenceFinal;
    public String getSection() { return section; }
    public java.util.List<String> getPresenceRows() { return presenceRows; }
    public String getPresenceCounters() { return presenceCounters; }
    public boolean isPresenceFinal() { return presenceFinal; }
    public SessionDetailView withSection(String section,
            java.util.List<String> rows, String counters, boolean finalReport)
    {
        this.section = section == null ? "hub" : section;
        this.presenceRows = rows == null ? java.util.List.of()
                : java.util.List.copyOf(rows);
        this.presenceCounters = counters == null ? "" : counters;
        this.presenceFinal = finalReport;
        return this;
    }

    public SessionDetailView(String sessionId, String assessmentId, String assessmentTitle,
                             String courseLabel, String roomLabel, String startsAtLabel,
                             String endsAtLabel, String startsAtInput, String endsAtInput,
                             String roomId, boolean cancelled, String cancelledLabel,
                             List<Option> candidateOptions, List<InvigilatorChoice> invigilatorOptions,
                             List<Option> roomOptions, boolean canWrite,
                             Map<String, String> errors)
    {
        this(sessionId, assessmentId, assessmentTitle, courseLabel, roomLabel,
                startsAtLabel, endsAtLabel, startsAtInput, endsAtInput, roomId,
                cancelled, cancelledLabel, candidateOptions, invigilatorOptions,
                roomOptions, canWrite, errors, null);
    }

    public SessionDetailView(String sessionId, String assessmentId, String assessmentTitle,
                             String courseLabel, String roomLabel, String startsAtLabel,
                             String endsAtLabel, String startsAtInput, String endsAtInput,
                             String roomId, boolean cancelled, String cancelledLabel,
                             List<Option> candidateOptions, List<InvigilatorChoice> invigilatorOptions,
                             List<Option> roomOptions, boolean canWrite,
                             Map<String, String> errors,
                             RoomAvailabilityPanel roomAvailability)
    {
        this.chrome = PageChrome.builder(Messages.get("examSessions.sessionDetail"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/session-detail.jsp")
                .description(assessmentTitle)
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("examSessions.title"), "/app/exam-sessions")
                .writable(canWrite && !cancelled)
                .build();
        this.sessionId = sessionId;
        this.assessmentId = assessmentId;
        this.assessmentTitle = assessmentTitle;
        this.courseLabel = courseLabel == null ? "" : courseLabel;
        this.roomLabel = roomLabel;
        this.startsAtLabel = startsAtLabel;
        this.endsAtLabel = endsAtLabel;
        this.startsAtInput = startsAtInput;
        this.endsAtInput = endsAtInput;
        this.roomId = roomId;
        this.cancelled = cancelled;
        this.cancelledLabel = cancelledLabel == null ? "" : cancelledLabel;
        this.candidateOptions = List.copyOf(candidateOptions);
        this.invigilatorOptions = List.copyOf(invigilatorOptions);
        this.roomOptions = List.copyOf(roomOptions);
        this.errors = Map.copyOf(errors);
        this.roomAvailability = roomAvailability == null
                ? RoomAvailabilityPanel.waiting(true, getCandidateCount())
                : roomAvailability;
    }

    @Override public PageChrome getChrome() { return chrome; }
    public String getSessionId() { return sessionId; }
    public String getAssessmentId() { return assessmentId; }
    public String getAssessmentTitle() { return assessmentTitle; }
    public String getCourseLabel() { return courseLabel; }
    public String getRoomLabel() { return roomLabel; }
    public String getStartsAtLabel() { return startsAtLabel; }
    public String getEndsAtLabel() { return endsAtLabel; }
    public String getStartsAtInput() { return startsAtInput; }
    public String getEndsAtInput() { return endsAtInput; }
    public String getRoomId() { return roomId; }
    public boolean isCancelled() { return cancelled; }
    public String getCancelledLabel() { return cancelledLabel; }
    public List<Option> getCandidateOptions() { return candidateOptions; }
    public List<InvigilatorChoice> getInvigilatorOptions() { return invigilatorOptions; }
    public List<Option> getRoomOptions() { return roomOptions; }
    public Map<String, String> getErrors() { return errors; }
    public RoomAvailabilityPanel getRoomAvailability() { return roomAvailability; }
    public int getCandidateCount()
    {
        return (int) candidateOptions.stream().filter(Option::isSelected).count();
    }
    public int getInvigilatorCount()
    {
        return (int) invigilatorOptions.stream()
                .filter(InvigilatorChoice::isSelected).count();
    }
}
