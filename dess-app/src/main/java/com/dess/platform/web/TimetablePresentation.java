package com.dess.platform.web;

import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.TeachingSession;
import com.dess.platform.web.view.TimetableBlock;
import com.dess.scheduling.domain.Room;
import com.dess.shared.i18n.Messages;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Read-only timetable rows enriched with academic and room labels. */
final class TimetablePresentation
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private TimetablePresentation()
    {
    }

    static List<TimetableBlock> sessionsForGroups(List<TeachingSession> sessions,
            Set<UUID> groupIds, Map<UUID, CourseOffering> offerings,
            Map<UUID, Course> courses, Map<UUID, Room> rooms)
    {
        Objects.requireNonNull(sessions, "sessions are required");
        Objects.requireNonNull(groupIds, "groupIds are required");
        Objects.requireNonNull(offerings, "offerings are required");
        Objects.requireNonNull(courses, "courses are required");
        Objects.requireNonNull(rooms, "rooms are required");

        return sessions.stream()
                .filter(session -> {
                    CourseOffering offering = offerings.get(session.courseOfferingId());
                    return offering != null && offering.groupIds().stream().anyMatch(groupIds::contains);
                })
                .sorted(Comparator.comparing(TeachingSession::startsAt))
                .map(session -> {
                    CourseOffering offering = offerings.get(session.courseOfferingId());
                    Course course = courses.get(offering.courseId());
                    Room room = rooms.get(session.roomId());
                    String courseLabel = course == null
                            ? Messages.get("assessments.unknownCourse")
                            : course.title();
                    String roomLabel = room == null ? Messages.get("results.unknownRoom") : room.code();
                    return new TimetableBlock(
                            session.startsAt().toLocalDate(),
                            session.startsAt().format(TIME) + " - " + session.endsAt().format(TIME),
                            courseLabel, roomLabel, !session.isCancelled());
                })
                .toList();
    }
}