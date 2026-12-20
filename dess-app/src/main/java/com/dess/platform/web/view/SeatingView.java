package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Room seating plan, shared by overlapping exam sessions when needed. */
public final class SeatingView implements PageView
{
    /** Extra plan data; empty in the simple compatibility constructor. */
    public record Plan(
            List<List<SeatingSeatCell>> rows,
            List<SeatingLegendItem> legend,
            List<Option> unseatedCandidates,
            int gridColumns,
            int capacity,
            int occupiedCount,
            int freeCount,
            int blockedCount,
            int candidateCount,
            int seatedCandidateCount,
            boolean multiSession,
            int sharedSessionCount,
            boolean multiGroup,
            boolean layoutConfigured,
            String roomLabel,
            String previewMode,
            boolean previewRedo,
            int previewCount)
    {
        public Plan
        {
            rows = rows == null ? List.of() : List.copyOf(rows);
            legend = legend == null ? List.of() : List.copyOf(legend);
            unseatedCandidates = unseatedCandidates == null
                    ? List.of() : List.copyOf(unseatedCandidates);
            roomLabel = roomLabel == null ? "" : roomLabel;
            previewMode = previewMode == null ? "" : previewMode;
        }

        public static Plan empty()
        {
            return new Plan(List.of(), List.of(), List.of(), 1, 0, 0, 0, 0,
                    0, 0, false, 1, false, false, "", "", false, 0);
        }
    }

    private final PageChrome chrome;
    private final String sessionId;
    private final String sessionLabel;
    private final List<Option> candidates;
    private final List<SeatingRow> seats;
    private final String countLabel;
    private final EmptyState seatsEmpty;
    private final Map<String, String> seatForm;
    private final Map<String, String> seatErrors;
    private final Plan plan;

    public SeatingView(String sessionId, String sessionLabel, List<Option> candidates,
                       List<SeatingRow> seats, boolean canWrite,
                       Map<String, String> seatForm,
                       Map<String, String> seatErrors)
    {
        this(sessionId, sessionLabel, candidates, seats, canWrite, seatForm, seatErrors,
                Plan.empty());
    }

    public SeatingView(String sessionId, String sessionLabel, List<Option> candidates,
                       List<SeatingRow> seats, boolean canWrite,
                       Map<String, String> seatForm,
                       Map<String, String> seatErrors, Plan plan)
    {
        this.chrome = PageChrome.builder(Messages.get("seating.title"),
                        Messages.get("seating.context"), "examinations",
                        "/WEB-INF/views/seating/index.jsp")
                .description(Messages.get("seating.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("examSessions.title"), "/app/exam-sessions")
                .headerAction(Messages.get("examinations.manageSessions"), "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.sessionLabel = Objects.requireNonNull(sessionLabel, "sessionLabel is required");
        this.candidates = List.copyOf(candidates);
        this.seats = List.copyOf(seats);
        this.seatForm = Map.copyOf(seatForm);
        this.seatErrors = Map.copyOf(seatErrors);
        this.plan = plan == null ? Plan.empty() : plan;
        this.countLabel = Messages.get("seating.count",
                Messages.count(seats.size(), "seating.seatCount.one",
                        "seating.seatCount.many"));
        this.seatsEmpty = EmptyState.of(Messages.get("empty.seating.title"),
                Messages.get("empty.seating.message"));
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getSessionId() { return sessionId; }
    public String getSessionLabel() { return sessionLabel; }
    public List<Option> getCandidates() { return candidates; }
    public List<SeatingRow> getSeats() { return seats; }
    public String getCountLabel() { return countLabel; }
    public EmptyState getSeatsEmpty() { return seatsEmpty; }
    public Map<String, String> getSeatForm() { return seatForm; }
    public Map<String, String> getSeatErrors() { return seatErrors; }
    public Plan getPlan() { return plan; }
    public List<List<SeatingSeatCell>> getRows() { return plan.rows(); }
    public List<SeatingLegendItem> getLegend() { return plan.legend(); }
    public List<Option> getUnseatedCandidates() { return plan.unseatedCandidates(); }
    public int getGridColumns() { return Math.max(1, plan.gridColumns()); }
    public int getCapacity() { return plan.capacity(); }
    public int getOccupiedCount() { return plan.occupiedCount(); }
    public int getFreeCount() { return plan.freeCount(); }
    public int getBlockedCount() { return plan.blockedCount(); }
    public int getCandidateCount() { return plan.candidateCount(); }
    public int getSeatedCandidateCount() { return plan.seatedCandidateCount(); }
    public int getUnseatedCandidateCount()
    {
        return Math.max(0, plan.candidateCount() - plan.seatedCandidateCount());
    }
    public boolean isMultiSession() { return plan.multiSession(); }
    public int getSharedSessionCount() { return plan.sharedSessionCount(); }
    public boolean isMultiGroup() { return plan.multiGroup(); }
    public boolean isLayoutConfigured() { return plan.layoutConfigured(); }
    public String getRoomLabel() { return plan.roomLabel(); }
    public String getPreviewMode() { return plan.previewMode(); }
    public boolean isPreviewRedo() { return plan.previewRedo(); }
    public int getPreviewCount() { return plan.previewCount(); }
    public boolean isPreview() { return !plan.previewMode().isBlank(); }
}
