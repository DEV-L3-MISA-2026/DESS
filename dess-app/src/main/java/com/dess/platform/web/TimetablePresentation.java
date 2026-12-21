package com.dess.platform.web;

import com.dess.academic.domain.Course;
import com.dess.academic.domain.CourseOffering;
import com.dess.academic.domain.TeachingPattern;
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
                .map(session -> toBlock(session, offerings, courses, rooms))
                .toList();
    }

    static List<TimetableBlock> sessionsForTeacher(List<TeachingSession> sessions,
            long teacherPersonId, Map<UUID, Set<Long>> teacherIdsByOffering,
            Map<UUID, CourseOffering> offerings, Map<UUID, Course> courses,
            Map<UUID, Room> rooms)
    {
        Objects.requireNonNull(sessions, "sessions are required");
        Objects.requireNonNull(teacherIdsByOffering, "teacherIdsByOffering is required");
        Objects.requireNonNull(offerings, "offerings are required");
        Objects.requireNonNull(courses, "courses are required");
        Objects.requireNonNull(rooms, "rooms are required");
        if (teacherPersonId <= 0)
        {
            throw new IllegalArgumentException("teacherPersonId must be positive");
        }

        return sessions.stream()
                .filter(session -> {
                    Set<Long> teacherIds = teacherIdsByOffering.get(session.courseOfferingId());
                    return offerings.get(session.courseOfferingId()) != null
                            && teacherIds != null && teacherIds.contains(teacherPersonId);
                })
                .sorted(Comparator.comparing(TeachingSession::startsAt))
                .map(session -> toBlock(session, offerings, courses, rooms))
                .toList();
    }

    static List<TimetableBlock> sessionsForRoom(List<TeachingSession> sessions,
            UUID roomId, Map<UUID, CourseOffering> offerings,
            Map<UUID, Course> courses, Map<UUID, Room> rooms)
    {
        Objects.requireNonNull(sessions, "sessions are required");
        Objects.requireNonNull(roomId, "roomId is required");
        Objects.requireNonNull(offerings, "offerings are required");
        Objects.requireNonNull(courses, "courses are required");
        Objects.requireNonNull(rooms, "rooms are required");

        return sessions.stream()
                .filter(session -> roomId.equals(session.roomId())
                        && offerings.get(session.courseOfferingId()) != null)
                .sorted(Comparator.comparing(TeachingSession::startsAt))
                .map(session -> toBlock(session, offerings, courses, rooms))
                .toList();
    }

    static List<TimetableBlock> patternsForGroups(List<TeachingPattern> patterns,
            Set<UUID> groupIds, Map<UUID, CourseOffering> offerings,
            Map<UUID, Course> courses, Map<UUID, Room> rooms,
            Map<UUID, String> detailByOffering)
    {
        return patterns.stream()
                .filter(pattern -> {
                    CourseOffering offering = offerings.get(pattern.courseOfferingId());
                    return offering != null && offering.groupIds().stream().anyMatch(groupIds::contains);
                })
                .sorted(Comparator.comparing(TeachingPattern::startTime))
                .map(pattern -> toBlock(pattern, offerings, courses, rooms, detailByOffering))
                .toList();
    }

    static List<TimetableBlock> patternsForTeacher(List<TeachingPattern> patterns,
            long teacherPersonId, Map<UUID, Set<Long>> teacherIdsByOffering,
            Map<UUID, CourseOffering> offerings, Map<UUID, Course> courses,
            Map<UUID, Room> rooms, Map<UUID, String> detailByOffering)
    {
        return patterns.stream()
                .filter(pattern -> {
                    Set<Long> teacherIds = teacherIdsByOffering.get(pattern.courseOfferingId());
                    return offerings.get(pattern.courseOfferingId()) != null
                            && teacherIds != null && teacherIds.contains(teacherPersonId);
                })
                .sorted(Comparator.comparing(TeachingPattern::startTime))
                .map(pattern -> toBlock(pattern, offerings, courses, rooms, detailByOffering))
                .toList();
    }

    static List<TimetableBlock> patternsForRoom(List<TeachingPattern> patterns,
            UUID roomId, Map<UUID, CourseOffering> offerings,
            Map<UUID, Course> courses, Map<UUID, Room> rooms,
            Map<UUID, String> detailByOffering)
    {
        return patterns.stream()
                .filter(pattern -> roomId.equals(pattern.roomId())
                        && offerings.get(pattern.courseOfferingId()) != null)
                .sorted(Comparator.comparing(TeachingPattern::startTime))
                .map(pattern -> toBlock(pattern, offerings, courses, rooms, detailByOffering))
                .toList();
    }

    static List<TimetableBlock> patternsAll(List<TeachingPattern> patterns,
            Map<UUID, CourseOffering> offerings, Map<UUID, Course> courses,
            Map<UUID, Room> rooms, Map<UUID, String> detailByOffering)
    {
        return patterns.stream()
                .filter(pattern -> offerings.get(pattern.courseOfferingId()) != null)
                .sorted(Comparator.comparing(TeachingPattern::startTime))
                .map(pattern -> toBlock(pattern, offerings, courses, rooms, detailByOffering))
                .toList();
    }

    private static TimetableBlock toBlock(TeachingPattern pattern,
            Map<UUID, CourseOffering> offerings, Map<UUID, Course> courses,
            Map<UUID, Room> rooms, Map<UUID, String> detailByOffering)
    {
        CourseOffering offering = offerings.get(pattern.courseOfferingId());
        Course course = courses.get(offering.courseId());
        Room room = rooms.get(pattern.roomId());
        String courseLabel = course == null
                ? Messages.get("assessments.unknownCourse")
                : course.title();
        String roomLabel = room == null ? Messages.get("results.unknownRoom") : room.code();
        int start = Math.max(pattern.startTime().getHour() * 60
                + pattern.startTime().getMinute(), 7 * 60);
        int end = Math.min(pattern.endTime().getHour() * 60
                + pattern.endTime().getMinute(), 19 * 60);
        String top = String.format(java.util.Locale.US, "%.2f",
                (start - 7 * 60) * 100.0 / 720);
        String height = String.format(java.util.Locale.US, "%.2f",
                Math.max(end - start, 30) * 100.0 / 720);
        String color = "course-color-"
                + Math.floorMod(courseLabel.hashCode(), 6);
        String detail = detailByOffering == null ? ""
                : detailByOffering.getOrDefault(offering.id(), "");
        return new TimetableBlock(
                pattern.startTime().format(TIME) + " - " + pattern.endTime().format(TIME),
                courseLabel, roomLabel, detail, top, height, color,
                pattern.id().toString());
    }

    private static TimetableBlock toBlock(TeachingSession session,
            Map<UUID, CourseOffering> offerings, Map<UUID, Course> courses,
            Map<UUID, Room> rooms)
    {
        CourseOffering offering = offerings.get(session.courseOfferingId());
        Course course = courses.get(offering.courseId());
        Room room = rooms.get(session.roomId());
        String courseLabel = course == null
                ? Messages.get("assessments.unknownCourse")
                : course.title();
        String roomLabel = room == null ? Messages.get("results.unknownRoom") : room.code();
        int start = Math.max(session.startsAt().getHour() * 60
                + session.startsAt().getMinute(), 7 * 60);
        int end = Math.min(session.endsAt().getHour() * 60
                + session.endsAt().getMinute(), 19 * 60);
        String top = String.format(java.util.Locale.US, "%.2f",
                (start - 7 * 60) * 100.0 / 720);
        String height = String.format(java.util.Locale.US, "%.2f",
                Math.max(end - start, 30) * 100.0 / 720);
        String color = "course-color-"
                + Math.floorMod(courseLabel.hashCode(), 6);
        return new TimetableBlock(
                session.startsAt().toLocalDate(),
                session.startsAt().format(TIME) + " - " + session.endsAt().format(TIME),
                courseLabel, roomLabel, !session.isCancelled(), top, height, color);
    }
}
