package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One room and its sessions on one day of the exam timetable. */
public final class TimetableRoomGroup
{
    private final String room;
    private final List<SessionRow> sessions;

    /**
     * @param room room label
     * @param sessions that room's sessions, earliest first
     */
    public TimetableRoomGroup(String room, List<SessionRow> sessions)
    {
        this.room = Objects.requireNonNull(room, "room is required");
        this.sessions = List.copyOf(sessions);
    }

    public String getRoom()
    {
        return room;
    }

    public List<SessionRow> getSessions()
    {
        return sessions;
    }
}
