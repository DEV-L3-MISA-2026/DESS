package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/**
 * Detail of one session requested by a professor.
 *
 * <p>This is the only place where an administrator approves or
 * disapproves the request. It lives in the session detail route, reached
 * from the assessment detail sessions list, not in a separate requests
 * page.</p>
 */
public final class RequestedSessionDetailView implements PageView
{
    private final PageChrome chrome;
    private final SessionRequestRow request;
    private final String assessmentId;
    private final String startsAtInput;
    private final String endsAtInput;
    private final List<PersonChoice> invigilators;
    private final RoomAvailabilityPanel roomAvailability;
    private final String error;
    private final boolean canWrite;
    private List<PersonChoice> placementCandidates = List.of();
    private String placementMode = "ASSIGNED";
    private String placementBlocked = "";
    private java.util.Map<Long, Integer> placementSeats = java.util.Map.of();

    public RequestedSessionDetailView(SessionRequestRow request,
                                      String assessmentId,
                                      String startsAtInput,
                                      String endsAtInput,
                                      List<PersonChoice> invigilators,
                                      RoomAvailabilityPanel roomAvailability,
                                      String error, boolean canWrite)
    {
        this.chrome = PageChrome.builder(
                        Messages.get("sessionRequests.requestedDetailTitle"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/exam-sessions/requested-session-detail.jsp")
                .description(Messages.get(
                        "sessionRequests.requestedDetailDescription"))
                .breadcrumb(Messages.get("nav.examinations"),
                        "/app/exam-sessions")
                .section(Messages.get("examSessions.examDetail"),
                        "/app/exam-sessions/exam?assessmentId=" + assessmentId)
                .writable(canWrite && request.isPending())
                .build();
        this.request = request;
        this.assessmentId = assessmentId;
        this.startsAtInput = startsAtInput == null ? "" : startsAtInput;
        this.endsAtInput = endsAtInput == null ? "" : endsAtInput;
        this.invigilators = List.copyOf(invigilators);
        this.roomAvailability = roomAvailability;
        this.error = error == null ? "" : error;
        this.canWrite = canWrite;
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public SessionRequestRow getRequest() { return request; }
    public String getAssessmentId() { return assessmentId; }
    public String getStartsAtInput() { return startsAtInput; }
    public String getEndsAtInput() { return endsAtInput; }
    public List<PersonChoice> getInvigilators() { return invigilators; }
    public RoomAvailabilityPanel getRoomAvailability()
    {
        return roomAvailability;
    }
    public String getError() { return error; }
    public boolean isCanWrite() { return canWrite; }
    public List<PersonChoice> getPlacementCandidates() { return placementCandidates; }
    public String getPlacementMode() { return placementMode; }
    public String getPlacementBlocked() { return placementBlocked; }
    public java.util.Map<Long, Integer> getPlacementSeats() { return placementSeats; }
    public RequestedSessionDetailView withPlacement(
            List<PersonChoice> candidates, String mode, String blocked,
            java.util.Map<Long, Integer> seats)
    {
        this.placementCandidates = candidates == null ? List.of()
                : List.copyOf(candidates);
        this.placementMode = mode == null ? "ASSIGNED" : mode;
        this.placementBlocked = blocked == null ? "" : blocked;
        this.placementSeats = seats == null ? java.util.Map.of()
                : java.util.Map.copyOf(seats);
        return this;
    }
}
