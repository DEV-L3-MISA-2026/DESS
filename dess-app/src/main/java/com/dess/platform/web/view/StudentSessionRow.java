package com.dess.platform.web.view;

import java.util.Objects;

/** One teaching session shown in the student timetable. */
public final class StudentSessionRow
{
    private final String startsAt;
    private final String endsAt;
    private final String course;
    private final String room;
    private final Badge status;

    /**
     * @param startsAt formatted UTC start
     * @param endsAt formatted UTC end
     * @param course course code and title
     * @param room room label
     * @param status active or cancelled badge
     */
    public StudentSessionRow(String startsAt, String endsAt, String course, String room,
                             Badge status)
    {
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public String getStartsAt()
    {
        return startsAt;
    }

    public String getEndsAt()
    {
        return endsAt;
    }

    public String getCourse()
    {
        return course;
    }

    public String getRoom()
    {
        return room;
    }

    public Badge getStatus()
    {
        return status;
    }
}
