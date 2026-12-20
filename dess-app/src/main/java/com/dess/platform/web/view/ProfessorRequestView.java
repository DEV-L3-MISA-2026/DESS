package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/** Professor form: request one session of an existing assessment. */
public final class ProfessorRequestView implements PageView
{
    private final PageChrome chrome;
    private final String offeringId;
    private final String assessmentId;
    private final String assessment;
    private final String course;
    private final String hierarchy;
    private final int durationMinutes;
    private final String startsAtInput;
    private final String endsAtInput;
    private final List<PersonChoice> candidates;
    private final List<PersonChoice> invigilators;
    private final RoomAvailabilityPanel roomAvailability;
    private final String error;
    private final String sessionKind;
    private String retakeBlockedReason = "";
    private String retakeCandidateIds = "";
    private List<Option> courseOptions = List.of();
    private List<Option> examOptions = List.of();
    private boolean selectionOnly;
    private String selectedCourseLabel = "";

    public ProfessorRequestView(String offeringId, String assessmentId, String assessment,
                                String course, String hierarchy, int durationMinutes,
                                String startsAtInput, String endsAtInput,
                                List<PersonChoice> candidates,
                                List<PersonChoice> invigilators,
                                RoomAvailabilityPanel roomAvailability, String error) {
        this(offeringId, assessmentId, assessment, course, hierarchy, durationMinutes,
                startsAtInput, endsAtInput, candidates, invigilators,
                roomAvailability, error, "NORMAL");
    }

    public ProfessorRequestView(String offeringId, String assessmentId, String assessment,
                                String course, String hierarchy, int durationMinutes,
                                String startsAtInput, String endsAtInput,
                                List<PersonChoice> candidates,
                                List<PersonChoice> invigilators,
                                RoomAvailabilityPanel roomAvailability, String error,
                                String sessionKind)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.request.title"),
                        Messages.get("professor.context"), "professor-request-session",
                        "/WEB-INF/views/professor/request.jsp")
                .description(Messages.get("professor.request.description"))
                .breadcrumb(Messages.get("professor.courses.title"), "/app/professor/courses")
                .build();
        this.offeringId = offeringId;
        this.assessmentId = assessmentId;
        this.assessment = assessment;
        this.course = course;
        this.hierarchy = hierarchy;
        this.durationMinutes = durationMinutes;
        this.startsAtInput = startsAtInput;
        this.endsAtInput = endsAtInput;
        this.candidates = List.copyOf(candidates);
        this.invigilators = List.copyOf(invigilators);
        this.roomAvailability = roomAvailability;
        this.error = error == null ? "" : error;
        this.sessionKind = "RETAKE".equals(sessionKind) ? "RETAKE" : "NORMAL";
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getOfferingId() { return offeringId; }
    public String getAssessmentId() { return assessmentId; }
    public String getAssessment() { return assessment; }
    public String getCourse() { return course; }
    public String getHierarchy() { return hierarchy; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getStartsAtInput() { return startsAtInput; }
    public String getEndsAtInput() { return endsAtInput; }
    public List<PersonChoice> getCandidates() { return candidates; }
    public List<PersonChoice> getInvigilators() { return invigilators; }
    public RoomAvailabilityPanel getRoomAvailability() { return roomAvailability; }
    public String getError() { return error; }
    public String getSessionKind() { return sessionKind; }
    public boolean isRetake() { return "RETAKE".equals(sessionKind); }
    public ProfessorRequestView withRetakeGate(String blockedReason,
                                              String candidateIds)
    {
        this.retakeBlockedReason = blockedReason == null ? "" : blockedReason;
        this.retakeCandidateIds = candidateIds == null ? "" : candidateIds;
        return this;
    }
    public String getRetakeBlockedReason() { return retakeBlockedReason; }
    public String getRetakeCandidateIds() { return retakeCandidateIds; }
    public List<Option> getCourseOptions() { return courseOptions; }
    public List<Option> getExamOptions() { return examOptions; }
    public boolean isSelectionOnly() { return selectionOnly; }
    public ProfessorRequestView withSelection(List<Option> courses,
                                              List<Option> exams)
    {
        this.courseOptions = courses == null ? List.of() : List.copyOf(courses);
        this.examOptions = exams == null ? List.of() : List.copyOf(exams);
        this.selectionOnly = true;
        this.selectedCourseLabel = this.courseOptions.stream()
                .filter(Option::isSelected).map(Option::getLabel)
                .findFirst().orElse("");
        return this;
    }
    public String getSelectedCourseLabel() { return selectedCourseLabel; }
}
