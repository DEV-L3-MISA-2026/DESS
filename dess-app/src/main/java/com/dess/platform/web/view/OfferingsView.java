package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * View model for the course offerings list page.
 */
public final class OfferingsView implements PageView
{
    private final PageChrome chrome;
    private final List<CourseOfferingRow> offerings;
    private final boolean canWrite;
    private final Map<String, String> offeringForm;
    private final Map<String, String> offeringErrors;
    private final String offeringCountLabel;
    private final EmptyState offeringsEmpty;

    public OfferingsView(List<CourseOfferingRow> offerings, boolean canWrite,
                         Map<String, String> offeringForm, Map<String, String> offeringErrors)
    {
        this.chrome = PageChrome.builder("Course offerings", "Academic", "academic",
                        "/WEB-INF/views/academic/offerings/index.jsp")
                .description("Deliveries of courses to student groups in an academic "
                        + "period, with their teaching sessions.")
                .breadcrumb("Overview", "/app")
                .section("Offerings", "/app/academic/offerings")
                .writable(canWrite)
                .build();
        this.offerings = List.copyOf(offerings);
        this.canWrite = canWrite;
        this.offeringForm = Map.copyOf(offeringForm);
        this.offeringErrors = Map.copyOf(offeringErrors);
        this.offeringCountLabel = Messages.count(offerings.size(),
                "academic.offeringCount.one", "academic.offeringCount.many");
        this.offeringsEmpty = EmptyState.of("No course offering yet.",
                "Create the first offering to schedule teaching sessions.");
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

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public Map<String, String> getOfferingForm()
    {
        return offeringForm;
    }

    public Map<String, String> getOfferingErrors()
    {
        return offeringErrors;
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
