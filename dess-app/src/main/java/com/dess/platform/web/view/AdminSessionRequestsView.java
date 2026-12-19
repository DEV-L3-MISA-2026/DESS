package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/** Administrator list and decision form for professor session requests. */
public final class AdminSessionRequestsView implements PageView
{
    private final PageChrome chrome;
    private final List<SessionRequestRow> requests;
    private final SessionRequestRow selected;
    private final String startsAtInput;
    private final String endsAtInput;
    private final List<PersonChoice> invigilators;
    private final RoomAvailabilityPanel roomAvailability;
    private final String error;
    private final boolean canWrite;

    public AdminSessionRequestsView(List<SessionRequestRow> requests,
                                    SessionRequestRow selected, String startsAtInput,
                                    String endsAtInput, List<PersonChoice> invigilators,
                                    RoomAvailabilityPanel roomAvailability, String error,
                                    boolean canWrite)
    {
        this.chrome = PageChrome.builder(Messages.get("sessionRequests.title"),
                        Messages.get("examSessions.context"), "exam-sessions",
                        "/WEB-INF/views/exam-sessions/requests.jsp")
                .description(Messages.get("sessionRequests.description"))
                .breadcrumb(Messages.get("nav.examinations"), "/app/exam-sessions")
                .build();
        this.requests = List.copyOf(requests);
        this.selected = selected;
        this.startsAtInput = startsAtInput == null ? "" : startsAtInput;
        this.endsAtInput = endsAtInput == null ? "" : endsAtInput;
        this.invigilators = List.copyOf(invigilators);
        this.roomAvailability = roomAvailability;
        this.error = error == null ? "" : error;
        this.canWrite = canWrite;
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public List<SessionRequestRow> getRequests() { return requests; }
    public SessionRequestRow getSelected() { return selected; }
    public String getStartsAtInput() { return startsAtInput; }
    public String getEndsAtInput() { return endsAtInput; }
    public List<PersonChoice> getInvigilators() { return invigilators; }
    public RoomAvailabilityPanel getRoomAvailability() { return roomAvailability; }
    public String getError() { return error; }
    public boolean isCanWrite() { return canWrite; }
}
