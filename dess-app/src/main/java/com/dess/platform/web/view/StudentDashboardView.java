package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Student dashboard: identity, own counts, next teaching sessions and exams. */
public final class StudentDashboardView implements PageView
{
    private final PageChrome chrome;
    private final String studentName;
    private final String registrationNumber;
    private final String email;
    private final List<StatCard> stats;
    private final List<StudentSessionRow> upcomingSessions;
    private final List<StudentExamRow> upcomingExams;
    private final EmptyState sessionsEmpty;
    private final EmptyState examsEmpty;

    /**
     * @param studentName signed-in student's display name
     * @param registrationNumber student registration number, may be empty
     * @param email student email address
     * @param groupCount current class group count
     * @param sessionCount teaching session count for those groups
     * @param examCount exam session count where the student is a candidate
     * @param resultCount recorded result count
     * @param upcomingSessions next teaching sessions
     * @param upcomingExams next exam sessions
     */
    public StudentDashboardView(String studentName, String registrationNumber, String email,
                                int groupCount, int sessionCount, int examCount,
                                int resultCount, List<StudentSessionRow> upcomingSessions,
                                List<StudentExamRow> upcomingExams)
    {
        this.chrome = PageChrome.builder(Messages.get("student.dashboard.title"),
                        Messages.get("student.context"), "student-overview",
                        "/WEB-INF/views/student/index.jsp")
                .description(Messages.get("student.dashboard.description"))
                .build();
        this.studentName = Objects.requireNonNull(studentName, "studentName is required");
        this.registrationNumber = registrationNumber == null ? "" : registrationNumber;
        this.email = Objects.requireNonNull(email, "email is required");

        List<StatCard> cards = new ArrayList<>();
        cards.add(new StatCard(Messages.get("student.dashboard.groups"), groupCount,
                Messages.get("student.dashboard.groupsNote"),
                "/app/student/academic", "students"));
        cards.add(new StatCard(Messages.get("student.dashboard.sessions"), sessionCount,
                Messages.get("student.dashboard.sessionsNote"),
                "/app/student/schedule", "periods"));
        cards.add(new StatCard(Messages.get("student.dashboard.exams"), examCount,
                Messages.get("student.dashboard.examsNote"),
                "/app/student/exams", "bookings"));
        cards.add(new StatCard(Messages.get("student.dashboard.results"), resultCount,
                Messages.get("student.dashboard.resultsNote"),
                "/app/student/results", "programs"));
        this.stats = List.copyOf(cards);

        this.upcomingSessions = List.copyOf(upcomingSessions);
        this.upcomingExams = List.copyOf(upcomingExams);
        this.sessionsEmpty = EmptyState.of(Messages.get("student.sessions.empty.title"),
                Messages.get("student.sessions.empty.message"));
        this.examsEmpty = EmptyState.of(Messages.get("student.exams.empty.title"),
                Messages.get("student.exams.empty.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    public String getEmail()
    {
        return email;
    }

    public List<StatCard> getStats()
    {
        return stats;
    }

    public List<StudentSessionRow> getUpcomingSessions()
    {
        return upcomingSessions;
    }

    public List<StudentExamRow> getUpcomingExams()
    {
        return upcomingExams;
    }

    public EmptyState getSessionsEmpty()
    {
        return sessionsEmpty;
    }

    public EmptyState getExamsEmpty()
    {
        return examsEmpty;
    }
}
