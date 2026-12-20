package com.dess.platform.web.view;

import java.util.List;
import java.util.Objects;

/** One assessment's publication and delivery history on the results page. */
public final class PublicationRow
{
    private final String assessmentId;
    private final String assessment;
    private final boolean published;
    private final Badge publishedBadge;
    private final List<DeliveryRow> deliveries;
    private final String deliverySummary;
    private final int resultCount;
    private final int candidateCount;

    /**
     * @param assessmentId assessment id
     * @param assessment assessment title or unknown label
     * @param published whether the result set is published
     * @param publishedBadge publication state badge, with who and when when published
     * @param deliveries that assessment's deliveries, lowest student id first
     * @param deliverySummary counts of sent, failed and pending deliveries
     */
    public PublicationRow(String assessmentId, String assessment, boolean published,
                          Badge publishedBadge, List<DeliveryRow> deliveries,
                          String deliverySummary)
    {
        this(assessmentId, assessment, published, publishedBadge, deliveries,
                deliverySummary, 0, 0);
    }

    public PublicationRow(String assessmentId, String assessment, boolean published,
                          Badge publishedBadge, List<DeliveryRow> deliveries,
                          String deliverySummary, int resultCount, int candidateCount)
    {
        this.assessmentId = Objects.requireNonNull(assessmentId, "assessmentId is required");
        this.assessment = Objects.requireNonNull(assessment, "assessment is required");
        this.published = published;
        this.publishedBadge = Objects.requireNonNull(publishedBadge, "publishedBadge is required");
        this.deliveries = List.copyOf(deliveries);
        this.deliverySummary = Objects.requireNonNull(deliverySummary, "deliverySummary is required");
        this.resultCount = resultCount;
        this.candidateCount = candidateCount;
    }

    public String getAssessmentId()
    {
        return assessmentId;
    }

    public String getAssessment()
    {
        return assessment;
    }

    public boolean isPublished()
    {
        return published;
    }

    public Badge getPublishedBadge()
    {
        return publishedBadge;
    }

    public List<DeliveryRow> getDeliveries()
    {
        return deliveries;
    }

    public String getDeliverySummary()
    {
        return deliverySummary;
    }

    public int getResultCount() { return resultCount; }
    public int getCandidateCount() { return candidateCount; }
}
