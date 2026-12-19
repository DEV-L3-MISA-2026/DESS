package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Objects;

/** One stored result with its correction trail. */
public final class ResultDetailView implements PageView
{
    private final PageChrome chrome;
    private final String resultId;
    private final String assessmentTitle;
    private final String studentName;
    private String registrationNumber = "";
    private final long studentPersonId;
    private final Badge status;
    private final String scoreLabel;
    private final String enteredBy;
    private final String enteredAt;
    private final String updatedAt;
    private final List<ResultCorrectionRow> corrections;

    /**
     * @param resultId result id
     * @param assessmentTitle assessment title
     * @param studentName candidate name, or a fallback with the id
     * @param studentPersonId candidate person id
     * @param status stored status badge
     * @param scoreLabel score and maximum, or a no-score label
     * @param enteredBy who entered the result
     * @param enteredAt entry time, formatted for display
     * @param updatedAt last correction time, formatted for display
     * @param corrections correction trail, oldest first
     */
    public ResultDetailView(String resultId, String assessmentTitle, String studentName,
                            long studentPersonId, Badge status, String scoreLabel,
                            String enteredBy, String enteredAt, String updatedAt,
                            List<ResultCorrectionRow> corrections)
    {
        this.chrome = PageChrome.builder(Messages.get("results.detail.title"),
                        Messages.get("results.context"), "results",
                        "/WEB-INF/views/results/detail.jsp")
                .description(Messages.get("results.detail.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.results"), "/app/results")
                .headerAction(Messages.get("results.entry.back"), "/app/results")
                .build();
        this.resultId = Objects.requireNonNull(resultId, "resultId is required");
        this.assessmentTitle = Objects.requireNonNull(assessmentTitle,
                "assessmentTitle is required");
        this.studentName = Objects.requireNonNull(studentName, "studentName is required");
        this.studentPersonId = studentPersonId;
        this.status = Objects.requireNonNull(status, "status is required");
        this.scoreLabel = Objects.requireNonNull(scoreLabel, "scoreLabel is required");
        this.enteredBy = Objects.requireNonNull(enteredBy, "enteredBy is required");
        this.enteredAt = Objects.requireNonNull(enteredAt, "enteredAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.corrections = List.copyOf(corrections);
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public String getResultId()
    {
        return resultId;
    }

    public String getAssessmentTitle()
    {
        return assessmentTitle;
    }

    /**
     * @brief Registration number shown under the candidate name.
     * @return the number, or an empty string when unknown
     */
    public String getRegistrationNumber()
    {
        return registrationNumber;
    }

    /**
     * @brief Sets the registration number shown under the candidate name.
     * @param registrationNumber the number, or null when unknown
     * @return this view
     */
    public ResultDetailView withRegistrationNumber(String registrationNumber)
    {
        this.registrationNumber = registrationNumber == null ? "" : registrationNumber;
        return this;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public long getStudentPersonId()
    {
        return studentPersonId;
    }

    public Badge getStatus()
    {
        return status;
    }

    public String getScoreLabel()
    {
        return scoreLabel;
    }

    public String getEnteredBy()
    {
        return enteredBy;
    }

    public String getEnteredAt()
    {
        return enteredAt;
    }

    public String getUpdatedAt()
    {
        return updatedAt;
    }

    public List<ResultCorrectionRow> getCorrections()
    {
        return corrections;
    }
}
