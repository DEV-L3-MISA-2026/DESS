package com.dess.platform.web.view;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Read-only exam timetable for one day, grouped by room. */
public final class ExaminationsView implements PageView
{
    private static final DateTimeFormatter DAY_LABEL =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    private final PageChrome chrome;
    private final LocalDate day;
    private final String dayLabel;
    private final String dayValue;
    private final String previousDayValue;
    private final String nextDayValue;
    private final List<TimetableRoomGroup> groups;
    private final String countLabel;
    private final EmptyState sessionsEmpty;

    /**
     * @param day selected UTC day
     * @param groups that day's sessions, grouped by room
     */
    public ExaminationsView(LocalDate day, List<TimetableRoomGroup> groups)
    {
        this.chrome = PageChrome.builder("Examinations", "Exam sessions", "examinations",
                        "/WEB-INF/views/examinations/index.jsp")
                .description("Exam timetable for one day, grouped by room. Times are "
                        + "in UTC. Sessions are created on the management page.")
                .breadcrumb("Overview", "/app")
                .headerAction("Manage sessions", "/app/exam-sessions")
                .build();
        this.day = day;
        this.dayLabel = day.format(DAY_LABEL);
        this.dayValue = day.toString();
        this.previousDayValue = day.minusDays(1).toString();
        this.nextDayValue = day.plusDays(1).toString();
        this.groups = List.copyOf(groups);
        int sessions = groups.stream().mapToInt(group -> group.getSessions().size()).sum();
        this.countLabel = Views.count(sessions, "session", "sessions")
                + " in " + Views.count(groups.size(), "room", "rooms")
                + " on " + dayLabel + ". Times are in UTC.";
        this.sessionsEmpty = EmptyState.withAction("No exam session on " + dayLabel + ".",
                "No session starts on this day. Pick another day or schedule a session.",
                "Manage sessions", "/app/exam-sessions");
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public LocalDate getDay()
    {
        return day;
    }

    public String getDayLabel()
    {
        return dayLabel;
    }

    public String getDayValue()
    {
        return dayValue;
    }

    public String getPreviousDayValue()
    {
        return previousDayValue;
    }

    public String getNextDayValue()
    {
        return nextDayValue;
    }

    public List<TimetableRoomGroup> getGroups()
    {
        return groups;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }
}
