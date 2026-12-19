package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * View model for the course offerings listing page, optionally filtered by
 * academic period.
 */
public final class CourseOfferingsView implements PageView
{
    private final PageChrome chrome;
    private final List<CourseOfferingRow> offerings;
    private final Map<Long, String> periodLabels;
    private final List<Option> periodOptions;
    private final long selectedPeriodId;
    private final boolean canWrite;
    private final String offeringCountLabel;
    private final EmptyState offeringsEmpty;

    /**
     * @param offerings course offerings matching the current filter
     * @param periodLabels human-readable label for each academic period id
     * @param periodOptions filter dropdown options, including the all-periods entry
     * @param selectedPeriodId selected period id, or 0 for all periods
     * @param canWrite whether the current user may edit academic data
     */
    public CourseOfferingsView(List<CourseOfferingRow> offerings,
                               Map<Long, String> periodLabels,
                               List<Option> periodOptions,
                               long selectedPeriodId,
                               boolean canWrite)
    {
        this.chrome = PageChrome.builder(Messages.get("academic.offeringsPage"),
                        Messages.get("academic.context"), "academic",
                        "/WEB-INF/views/academic/offerings/index.jsp")
                .description(Messages.get("academic.offeringsPageNote"))
                .breadcrumb(Messages.get("academic.title"), "/app/academic")
                .writable(canWrite)
                .build();
        this.offerings = List.copyOf(offerings);
        this.periodLabels = Map.copyOf(periodLabels);
        this.periodOptions = List.copyOf(periodOptions);
        this.selectedPeriodId = selectedPeriodId;
        this.canWrite = canWrite;
        this.offeringCountLabel = Messages.count(offerings.size(),
                "academic.offeringCount.one", "academic.offeringCount.many");
        this.offeringsEmpty = EmptyState.of(Messages.get("empty.offerings.title"),
                Messages.get("empty.offerings.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<CourseOfferingRow> getOfferings()
    {
        return offerings;
    }

    public Map<Long, String> getPeriodLabels()
    {
        return periodLabels;
    }

    public List<Option> getPeriodOptions()
    {
        return periodOptions;
    }

    public long getSelectedPeriodId()
    {
        return selectedPeriodId;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public String getOfferingCountLabel()
    {
        return offeringCountLabel;
    }

    public EmptyState getOfferingsEmpty()
    {
        return offeringsEmpty;
    }
}
