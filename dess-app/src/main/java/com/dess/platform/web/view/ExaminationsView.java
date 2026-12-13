package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Read-only exam timetable for one day, grouped by room. */
public final class ExaminationsView implements PageView
{
    private static final String DAY_PATTERN = "EEEE, d MMMM yyyy";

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
        this.chrome = PageChrome.builder(Messages.get("examinations.title"),
                        Messages.get("examinations.context"), "examinations",
                        "/WEB-INF/views/examinations/index.jsp")
                .description(Messages.get("examinations.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .headerAction(Messages.get("examinations.manageSessions"), "/app/exam-sessions")
                .build();
        this.day = day;
        this.dayLabel = day.format(DateTimeFormatter.ofPattern(DAY_PATTERN,
                Messages.current()));
        this.dayValue = day.toString();
        this.previousDayValue = day.minusDays(1).toString();
        this.nextDayValue = day.plusDays(1).toString();
        this.groups = List.copyOf(groups);
        int sessions = groups.stream().mapToInt(group -> group.getSessions().size()).sum();
        String sessionCount = Messages.count(sessions,
                "examinations.sessionCount.one", "examinations.sessionCount.many");
        String roomCount = Messages.count(groups.size(),
                "examinations.roomCount.one", "examinations.roomCount.many");
        this.countLabel = Messages.get("examinations.count", sessionCount, roomCount,
                dayLabel);
        this.sessionsEmpty = EmptyState.withAction(
                Messages.get("empty.examinations.title", dayLabel),
                Messages.get("empty.examinations.message"),
                Messages.get("examinations.manageSessions"), "/app/exam-sessions");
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
