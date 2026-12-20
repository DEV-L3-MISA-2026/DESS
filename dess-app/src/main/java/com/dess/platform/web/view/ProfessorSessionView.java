package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Objects;

/**
 * Read-only detail of one session this professor invigilates: candidates,
 * seats, the shared room plan in icons, the other invigilators and the
 * publication state of the linked assessment. Nothing here can be changed,
 * no score is shown and results cannot be published from this page.
 *
 * <p>The plan getters mirror {@link SeatingView} so the shared seating
 * fragments render the same plan as on the administrator page.</p>
 */
public final class ProfessorSessionView implements PageView
{
    private final PageChrome chrome;
    private String sessionId;
    private final String assessment;
    private final String course;
    private final String room;
    private final String startsAt;
    private final String endsAt;
    private final Badge status;
    private final Badge publication;
    private final String publicationNote;
    private final List<String> invigilators;
    private final List<ProfessorCandidateRow> candidates;
    private final EmptyState candidatesEmpty;
    private final List<SeatingRow> seats;
    private final EmptyState seatsEmpty;
    private final SeatingView.Plan plan;

    public ProfessorSessionView(String assessment, String course, String room,
                                String startsAt, String endsAt, Badge status,
                                Badge publication, String publicationNote,
                                List<String> invigilators,
                                List<ProfessorCandidateRow> candidates,
                                List<SeatingRow> seats, SeatingView.Plan plan)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.session.title"),
                        Messages.get("professor.context"), "professor-exams",
                        "/WEB-INF/views/professor/session.jsp")
                .description(Messages.get("professor.session.description"))
                .breadcrumb(Messages.get("nav.professorExams"), "/app/professor")
                .build();
        this.sessionId = "";
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.course = Objects.requireNonNull(course, "course is required");
        this.room = Objects.requireNonNull(room, "room is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.publication = Objects.requireNonNull(publication, "publication is required");
        this.publicationNote = publicationNote == null ? "" : publicationNote;
        this.invigilators = List.copyOf(invigilators);
        this.candidates = List.copyOf(candidates);
        this.candidatesEmpty = EmptyState.of(Messages.get("professor.candidates.empty.title"),
                Messages.get("professor.candidates.empty.message"));
        this.seats = List.copyOf(seats);
        this.seatsEmpty = EmptyState.of(Messages.get("empty.seating.title"),
                Messages.get("empty.seating.message"));
        this.plan = plan == null ? SeatingView.Plan.empty() : plan;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public ProfessorSessionView withSessionId(String sessionId)
    {
        this.sessionId = sessionId == null ? "" : sessionId;
        return this;
    }

    public String getSessionId()
    {
        return sessionId;
    }

    public String getAssessment()
    {
        return assessment;
    }

    public String getCourse()
    {
        return course;
    }

    public String getRoom()
    {
        return room;
    }

    public String getStartsAt()
    {
        return startsAt;
    }

    public String getEndsAt()
    {
        return endsAt;
    }

    public Badge getStatus()
    {
        return status;
    }

    public Badge getPublication()
    {
        return publication;
    }

    public String getPublicationNote()
    {
        return publicationNote;
    }

    public List<String> getInvigilators()
    {
        return invigilators;
    }

    public List<ProfessorCandidateRow> getCandidates()
    {
        return candidates;
    }

    public EmptyState getCandidatesEmpty()
    {
        return candidatesEmpty;
    }

    public List<SeatingRow> getSeats()
    {
        return seats;
    }

    public EmptyState getSeatsEmpty()
    {
        return seatsEmpty;
    }

    public SeatingView.Plan getPlan()
    {
        return plan;
    }

    public List<List<SeatingSeatCell>> getRows()
    {
        return plan.rows();
    }

    public List<SeatingLegendItem> getLegend()
    {
        return plan.legend();
    }

    public int getGridColumns()
    {
        return Math.max(1, plan.gridColumns());
    }

    public int getCapacity()
    {
        return plan.capacity();
    }

    public int getFreeCount()
    {
        return plan.freeCount();
    }

    public int getBlockedCount()
    {
        return plan.blockedCount();
    }

    public int getCandidateCount()
    {
        return plan.candidateCount();
    }

    public int getSeatedCandidateCount()
    {
        return plan.seatedCandidateCount();
    }

    public int getUnseatedCandidateCount()
    {
        return Math.max(0, plan.candidateCount() - plan.seatedCandidateCount());
    }

    public boolean isMultiSession()
    {
        return plan.multiSession();
    }

    public int getSharedSessionCount()
    {
        return plan.sharedSessionCount();
    }

    public boolean isLayoutConfigured()
    {
        return plan.layoutConfigured();
    }
}
