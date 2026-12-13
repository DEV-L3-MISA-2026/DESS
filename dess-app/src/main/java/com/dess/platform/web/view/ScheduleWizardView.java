package com.dess.platform.web.view;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Step-by-step exam session scheduling wizard. */
public final class ScheduleWizardView implements PageView
{
    private final PageChrome chrome;
    private final int step;
    private final String stepTitle;
    private final List<Option> options;
    private final Map<String, String> form;
    private final Map<String, String> errors;
    private final List<String> recap;
    private final List<String> review;
    private final String countLabel;

    /**
     * @param step current step, 1 to 5
     * @param stepTitle title of the current step
     * @param options choices of the current step, empty on steps without a list
     * @param form submitted values
     * @param errors field errors
     * @param recap choices kept from the previous steps
     * @param review summary shown on the last step
     */
    public ScheduleWizardView(int step, String stepTitle, List<Option> options,
                              Map<String, String> form, Map<String, String> errors,
                              List<String> recap, List<String> review)
    {
        if (step < 1 || step > 5)
        {
            throw new IllegalArgumentException("step is required between 1 and 5");
        }

        this.chrome = PageChrome.builder("Schedule an exam session", "Examinations",
                        "examinations", "/WEB-INF/views/schedule/index.jsp")
                .description("Schedule an exam session step by step: assessment, "
                        + "room and time, candidates, invigilators, then review.")
                .breadcrumb("Overview", "/app")
                .section("Manage exam sessions", "/app/exam-sessions")
                .headerAction("Manage sessions", "/app/exam-sessions")
                .writable(true)
                .build();
        this.step = step;
        this.stepTitle = Objects.requireNonNull(stepTitle, "stepTitle is required");
        this.options = List.copyOf(options);
        this.form = Map.copyOf(form);
        this.errors = Map.copyOf(errors);
        this.recap = List.copyOf(recap);
        this.review = List.copyOf(review);
        this.countLabel = "Step " + step + " of 5.";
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

    public List<String> getRecap()
    {
        return recap;
    }

    public List<String> getReview()
    {
        return review;
    }

    public String getCountLabel()
    {
        return countLabel;
    }
}
