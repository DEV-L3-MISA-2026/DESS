package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Seating list of one exam session, with the assign form. */
public final class SeatingView implements PageView
{
    private final PageChrome chrome;
    private final String sessionId;
    private final String sessionLabel;
    private final List<Option> candidates;
    private final List<SeatingRow> seats;
    private final String countLabel;
    private final EmptyState seatsEmpty;
    private final Map<String, String> seatForm;
    private final Map<String, String> seatErrors;

    /**
     * @param sessionId session id
     * @param sessionLabel session description: assessment, room and time
     * @param candidates that session's candidates, as select options
     * @param seats assigned seats, lowest number first
     * @param canWrite whether the account may assign seats
     * @param seatForm submitted assign values
     * @param seatErrors assign field errors
     */
    public SeatingView(String sessionId, String sessionLabel, List<Option> candidates,
                       List<SeatingRow> seats, boolean canWrite,
                       Map<String, String> seatForm,
                       Map<String, String> seatErrors)
    {
        this.chrome = PageChrome.builder("Seating", "Exam sessions", "examinations",
                        "/WEB-INF/views/seating/index.jsp")
                .description("Seating list of one exam session. Print it for the room.")
                .breadcrumb("Overview", "/app")
                .section("Manage exam sessions", "/app/exam-sessions")
                .headerAction("Manage sessions", "/app/exam-sessions")
                .writable(canWrite)
                .build();
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId is required");
        this.sessionLabel = Objects.requireNonNull(sessionLabel, "sessionLabel is required");
        this.candidates = List.copyOf(candidates);
        this.seats = List.copyOf(seats);
        this.seatForm = Map.copyOf(seatForm);
        this.seatErrors = Map.copyOf(seatErrors);
        this.countLabel = Views.count(seats.size(), "seat", "seats")
                + " assigned. Times are in UTC.";
        this.seatsEmpty = EmptyState.of("No seat assigned yet.",
                "Assign a seat to a candidate below.");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getSessionId()
    {
        return sessionId;
    }

    public String getSessionLabel()
    {
        return sessionLabel;
    }

    public List<Option> getCandidates()
    {
        return candidates;
    }

    public List<SeatingRow> getSeats()
    {
        return seats;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSeatsEmpty()
    {
        return seatsEmpty;
    }

    public Map<String, String> getSeatForm()
    {
        return seatForm;
    }

    public Map<String, String> getSeatErrors()
    {
        return seatErrors;
    }
}
