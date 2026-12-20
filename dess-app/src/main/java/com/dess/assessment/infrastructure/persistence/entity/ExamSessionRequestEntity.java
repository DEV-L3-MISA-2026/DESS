package com.dess.assessment.infrastructure.persistence.entity;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.dess.assessment.domain.ExamSessionKind;
import com.dess.assessment.domain.ExamSessionRequestStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** JPA mapping of one professor exam session request. Tables come from Flyway. */
@Entity
@Table(name = "exam_session_request")
public class ExamSessionRequestEntity
{
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "professor_person_id", nullable = false, updatable = false)
    private long professorPersonId;

    @Column(name = "course_offering_id", nullable = false, updatable = false)
    private UUID courseOfferingId;

    @Column(name = "assessment_id", nullable = false, updatable = false)
    private UUID assessmentId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "exam_session_request_candidate",
            joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "person_id", nullable = false)
    private List<Long> candidatePersonIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "exam_session_request_invigilator",
            joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "person_id", nullable = false)
    private List<Long> invigilatorPersonIds = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExamSessionRequestStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;

    @Column(name = "decided_by", length = 200)
    private String decidedBy;

    @Column(name = "decision_reason", length = 1000)
    private String decisionReason;

    @Column(name = "created_session_id")
    private UUID createdSessionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_kind", nullable = false, length = 20)
    private ExamSessionKind kind = ExamSessionKind.NORMAL;

    @Column(name = "placement_mode", length = 20)
    private String placementMode;

    @Column(name = "proposed_seats", length = 4000)
    private String proposedSeats;

    @Column(name = "blocked_seats", length = 1000)
    private String blockedSeats;

    protected ExamSessionRequestEntity()
    {
    }

    public ExamSessionRequestEntity(UUID id, long professorPersonId, UUID courseOfferingId,
                                    UUID assessmentId, UUID roomId,
                                    OffsetDateTime startsAt, OffsetDateTime endsAt,
                                    List<Long> candidatePersonIds,
                                    List<Long> invigilatorPersonIds,
                                    ExamSessionRequestStatus status,
                                    OffsetDateTime createdAt, OffsetDateTime decidedAt,
                                    String decidedBy, String decisionReason,
                                    UUID createdSessionId)
    {
        this.id = id;
        this.professorPersonId = professorPersonId;
        this.courseOfferingId = courseOfferingId;
        this.assessmentId = assessmentId;
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.candidatePersonIds = new ArrayList<>(candidatePersonIds);
        this.invigilatorPersonIds = new ArrayList<>(invigilatorPersonIds);
        this.status = status;
        this.createdAt = createdAt;
        this.decidedAt = decidedAt;
        this.decidedBy = decidedBy;
        this.decisionReason = decisionReason;
        this.createdSessionId = createdSessionId;
    }

    public void update(UUID roomId, OffsetDateTime startsAt, OffsetDateTime endsAt,
                       List<Long> candidatePersonIds, List<Long> invigilatorPersonIds,
                       ExamSessionRequestStatus status, OffsetDateTime decidedAt,
                       String decidedBy, String decisionReason, UUID createdSessionId)
    {
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.candidatePersonIds.clear();
        this.candidatePersonIds.addAll(candidatePersonIds);
        this.invigilatorPersonIds.clear();
        this.invigilatorPersonIds.addAll(invigilatorPersonIds);
        this.status = status;
        this.decidedAt = decidedAt;
        this.decidedBy = decidedBy;
        this.decisionReason = decisionReason;
        this.createdSessionId = createdSessionId;
    }

    public UUID getId() { return id; }
    public long getProfessorPersonId() { return professorPersonId; }
    public UUID getCourseOfferingId() { return courseOfferingId; }
    public UUID getAssessmentId() { return assessmentId; }
    public UUID getRoomId() { return roomId; }
    public OffsetDateTime getStartsAt() { return startsAt; }
    public OffsetDateTime getEndsAt() { return endsAt; }
    public List<Long> getCandidatePersonIds() { return candidatePersonIds; }
    public List<Long> getInvigilatorPersonIds() { return invigilatorPersonIds; }
    public ExamSessionRequestStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
    public String getDecidedBy() { return decidedBy; }
    public String getDecisionReason() { return decisionReason; }
    public UUID getCreatedSessionId() { return createdSessionId; }
    public ExamSessionKind getKind() { return kind == null ? ExamSessionKind.NORMAL : kind; }
    public void setKind(ExamSessionKind kind) { this.kind = kind == null ? ExamSessionKind.NORMAL : kind; }
    public String getPlacementMode() { return placementMode; }
    public void setPlacementMode(String placementMode) { this.placementMode = placementMode; }
    public String getProposedSeats() { return proposedSeats; }
    public void setProposedSeats(String proposedSeats) { this.proposedSeats = proposedSeats; }
    public String getBlockedSeats() { return blockedSeats; }
    public void setBlockedSeats(String blockedSeats) { this.blockedSeats = blockedSeats; }
}
