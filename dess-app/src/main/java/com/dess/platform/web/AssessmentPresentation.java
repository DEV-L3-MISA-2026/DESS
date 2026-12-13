package com.dess.platform.web;

import com.dess.assessment.domain.Assessment;
import com.dess.assessment.domain.AssessmentType;
import com.dess.shared.i18n.Messages;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Read-only projections of assessment definitions for the server-rendered pages.
 *
 * <p>Exam sessions store an assessment id. The page resolves it to the
 * assessment title when the definition still exists, and says so explicitly
 * when it does not.</p>
 */
public final class AssessmentPresentation
{
    /**
     * English label shown when the stored assessment id has no matching definition.
     *
     * <p>Kept as a constant for callers that need a stable value. The page uses the
     * translated {@link Messages#get(String, Object...)} lookup instead.</p>
     */
    public static final String UNKNOWN_LABEL = "Unknown assessment";

    private AssessmentPresentation()
    {
    }

    /**
     * Builds an id-to-title map in list order.
     *
     * @param assessments assessment definitions
     * @return a map from assessment id to title
     * @throws NullPointerException when the list or an entry is null
     */
    public static Map<UUID, String> labels(List<Assessment> assessments)
    {
        Objects.requireNonNull(assessments, "assessments is required");

        Map<UUID, String> labels = new LinkedHashMap<>();

        for (Assessment assessment : assessments)
        {
            Objects.requireNonNull(assessment, "an assessment is required");
            labels.put(assessment.id(), assessment.title());
        }

        return labels;
    }

    /**
     * @param assessmentId id stored on an exam session
     * @param labels map from assessment id to title
     * @return the title, or {@link #UNKNOWN_LABEL} when the id is not known
     * @throws NullPointerException when an argument is null
     */
    public static String label(UUID assessmentId, Map<UUID, String> labels)
    {
        Objects.requireNonNull(assessmentId, "assessmentId is required");
        Objects.requireNonNull(labels, "labels is required");

        return labels.getOrDefault(assessmentId, Messages.get("assessments.unknown"));
    }

    /**
     * @param type assessment type
     * @return the label shown in the interface
     * @throws NullPointerException when the type is null
     */
    public static String typeLabel(AssessmentType type)
    {
        Objects.requireNonNull(type, "type is required");

        return switch (type)
        {
            case EXAM -> Messages.get("assessment.type.exam");
            case TEST -> Messages.get("assessment.type.test");
            case PRACTICAL -> Messages.get("assessment.type.practical");
        };
    }
}
