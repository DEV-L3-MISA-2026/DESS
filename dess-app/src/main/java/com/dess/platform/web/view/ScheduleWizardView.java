package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.dess.shared.i18n.Messages;

/** Step-by-step exam session scheduling wizard. */
public final class ScheduleWizardView implements PageView
{
    private final PageChrome chrome;
    private final int step;
    private final String stepTitle;
    private final List<Option> options;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final List<String> review;
    private final List<InvigilatorChoice> invigilatorChoices;
    private final String contextLine;
    private final String selectedAssessmentLabel;
    private final String selectedRoomLabel;
    private final String countLabel;
    private final List<String> stepLabels;
    private final int roomCapacity;
    private final int roomUsedCapacity;
    private final int durationMinutes;
    private final String durationWarning;
    private final RoomAvailabilityPanel roomAvailability;
    private List<Option> courseOptions = List.of();
    private List<Option> examOptions = List.of();
    private String selectedCourseLabel = "";
    private String selectedExamOptionLabel = "";
    private List<PersonChoice> placementCandidates = List.of();
    private List<String> placementOccupied = List.of();
    private String placementMode = "ASSIGNED";
    private String placementBlocked = "";
    private java.util.Map<Long, Integer> placementSeats = java.util.Map.of();
    private int placementRemaining;

    /**
     * @param step current step, 1 to 5
     * @param stepTitle title of the current step
     * @param options choices of the current step, empty on steps without a list
     * @param form submitted values
     * @param errors field errors
     * @param review full summary shown only on the last step
     * @param selectedAssessmentLabel display label of the chosen assessment, empty when none
     * @param selectedRoomLabel display label of the chosen room, empty when none
     */
    public ScheduleWizardView(int step, String stepTitle, List<Option> options,
                              Map<String, String> form, Map<String, String> errors,
                              List<String> review,
                              String selectedAssessmentLabel, String selectedRoomLabel)
    {
        this(step, stepTitle, options, form, errors, review,
                selectedAssessmentLabel, selectedRoomLabel, 0, 0, 0, "",
                RoomAvailabilityPanel.waiting(false, 0), List.of(), "");
    }

    public ScheduleWizardView(int step, String stepTitle, List<Option> options,
                              Map<String, String> form, Map<String, String> errors,
                              List<String> review,
                              String selectedAssessmentLabel, String selectedRoomLabel,
                              int roomCapacity, int roomUsedCapacity,
                              int durationMinutes, String durationWarning,
                              RoomAvailabilityPanel roomAvailability,
                              List<InvigilatorChoice> invigilatorChoices,
                              String contextLine)
    {
        if (step < 1 || step > 7)
        {
            throw new IllegalArgumentException("step is required between 1 and 7");
        }

        this.chrome = PageChrome.builder(Messages.get("examSessions.wizardTitle"),
                        Messages.get("examSessions.context"), "examinations",
                        "/WEB-INF/views/schedule/index.jsp")
                .description(Messages.get("examSessions.wizardDescription"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("examSessions.manageSessions"), "/app/exam-sessions")
                .headerAction(Messages.get("examSessions.manageSessions"), "/app/exam-sessions")
                .writable(true)
                .build();
        this.step = step;
        this.stepTitle = Objects.requireNonNull(stepTitle, "stepTitle is required");
        this.options = List.copyOf(options);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.review = List.copyOf(review);
        this.invigilatorChoices = invigilatorChoices == null
                ? List.of() : List.copyOf(invigilatorChoices);
        this.contextLine = contextLine == null ? "" : contextLine;
        this.selectedAssessmentLabel = selectedAssessmentLabel == null
                ? "" : selectedAssessmentLabel;
        this.selectedRoomLabel = selectedRoomLabel == null ? "" : selectedRoomLabel;
        this.countLabel = Messages.get("examSessions.stepOf", step);
        this.stepLabels = List.of(Messages.get("examSessions.step1"),
                Messages.get("examSessions.step2"), Messages.get("examSessions.step3"),
                Messages.get("examSessions.step4"), Messages.get("examSessions.step5"),
                Messages.get("examSessions.step6"),
                Messages.get("examSessions.step7"));
        this.roomCapacity = roomCapacity;
        this.roomUsedCapacity = roomUsedCapacity;
        this.durationMinutes = durationMinutes;
        this.durationWarning = durationWarning == null ? "" : durationWarning;
        this.roomAvailability = roomAvailability == null
                ? RoomAvailabilityPanel.waiting(false, 0) : roomAvailability;
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public int getStep()
    {
        return step;
    }

    public String getStepTitle()
    {
        return stepTitle;
    }

    public List<Option> getOptions()
    {
        return options;
    }

    public Map<String, String> getForm()
    {
        return form;
    }

    public Map<String, String> getErrors()
    {
        return errors;
    }

    public List<String> getReview()
    {
        return review;
    }

    public List<PersonChoice> getPlacementCandidates()
    {
        return placementCandidates;
    }

    public List<String> getPlacementOccupied() { return placementOccupied; }
    public String getPlacementMode() { return placementMode; }
    public String getPlacementBlocked() { return placementBlocked; }
    public java.util.Map<Long, Integer> getPlacementSeats() { return placementSeats; }
    public int getPlacementRemaining() { return placementRemaining; }
    public ScheduleWizardView withPlacement(List<String> occupied, String mode,
            String blocked, java.util.Map<Long, Integer> seats, int remaining)
    {
        this.placementOccupied = occupied == null ? List.of() : List.copyOf(occupied);
        this.placementMode = mode == null ? "ASSIGNED" : mode;
        this.placementBlocked = blocked == null ? "" : blocked;
        this.placementSeats = seats == null ? java.util.Map.of()
                : java.util.Map.copyOf(seats);
        this.placementRemaining = remaining;
        return this;
    }
    public ScheduleWizardView withPlacementCandidates(
            List<PersonChoice> candidates)
    {
        this.placementCandidates = candidates == null ? List.of()
                : List.copyOf(candidates);
        return this;
    }

    public ScheduleWizardView withCourseExamSelection(List<Option> courses,
            List<Option> exams, String courseLabel, String examOptionLabel)
    {
        this.courseOptions = courses == null ? List.of() : List.copyOf(courses);
        this.examOptions = exams == null ? List.of() : List.copyOf(exams);
        this.selectedCourseLabel = courseLabel == null ? "" : courseLabel;
        this.selectedExamOptionLabel = examOptionLabel == null
                ? "" : examOptionLabel;
        return this;
    }
    public List<Option> getCourseOptions() { return courseOptions; }
    public List<Option> getExamOptions() { return examOptions; }
    public String getSelectedCourseLabel() { return selectedCourseLabel; }
    public String getSelectedExamOptionLabel()
    {
        return selectedExamOptionLabel;
    }

    public String getSelectedAssessmentLabel()
    {
        return selectedAssessmentLabel;
    }

    public String getSelectedRoomLabel()
    {
        return selectedRoomLabel;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public List<String> getStepLabels() { return stepLabels; }
    public int getRoomCapacity() { return roomCapacity; }
    public int getRoomUsedCapacity() { return roomUsedCapacity; }
    public int getRoomFreeCapacity() { return Math.max(0, roomCapacity - roomUsedCapacity); }
    public int getDurationMinutes() { return durationMinutes; }
    public String getDurationWarning() { return durationWarning; }
    public RoomAvailabilityPanel getRoomAvailability() { return roomAvailability; }
    public List<InvigilatorChoice> getInvigilatorChoices() { return invigilatorChoices; }
    public String getContextLine() { return contextLine; }
}
