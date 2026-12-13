package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * View model for the academic page of one student group: its course offerings
 * and the teachers assigned to each offering.
 */
public final class GroupOffersView implements PageView
{
    private final PageChrome chrome;
    private final UUID groupId;
    private final String groupCode;
    private final String groupName;
    private final long periodId;
    private final String periodLabel;
    private final boolean groupSelected;
    private final List<GroupOfferingRow> offerings;
    private final List<Option> periodOptions;
    private final List<Option> groupOptions;
    private final List<Option> courseOptions;
    private final List<Option> offeringOptions;
    private final List<Option> teacherOptions;
    private final boolean canWrite;
    private final Map<String, String> offeringForm;
    private final Map<String, String> offeringErrors;
    private final Map<String, String> assignmentForm;
    private final Map<String, String> assignmentErrors;
    private final String offeringCountLabel;
    private final EmptyState offeringsEmpty;

    public GroupOffersView(UUID groupId, String groupCode, String groupName, long periodId,
                           String periodLabel, List<GroupOfferingRow> offerings,
                           List<Option> periodOptions, List<Option> groupOptions,
                           List<Option> courseOptions, List<Option> offeringOptions,
                           List<Option> teacherOptions, boolean canWrite,
                           Map<String, String> offeringForm,
                           Map<String, String> offeringErrors,
                           Map<String, String> assignmentForm,
                           Map<String, String> assignmentErrors)
    {
        this.chrome = PageChrome.builder(Messages.get("academic.groupOffersTitle"),
                        Messages.get("academic.context"), "academic",
                        "/WEB-INF/views/academic/groups/offers.jsp")
                .description(Messages.get("academic.groupOffersDescription"))
                .breadcrumb(Messages.get("academic.groupsPage"), "/app/academic/groups")
                .writable(canWrite)
                .build();
        this.groupId = groupId;
        this.groupCode = groupCode == null ? "" : groupCode;
        this.groupName = groupName == null ? "" : groupName;
        this.periodId = periodId;
        this.periodLabel = periodLabel == null ? "" : periodLabel;
        this.groupSelected = groupId != null;
        this.offerings = List.copyOf(offerings);
        this.periodOptions = List.copyOf(periodOptions);
        this.groupOptions = List.copyOf(groupOptions);
        this.courseOptions = List.copyOf(courseOptions);
        this.offeringOptions = List.copyOf(offeringOptions);
        this.teacherOptions = List.copyOf(teacherOptions);
        this.canWrite = canWrite;
        this.offeringForm = Map.copyOf(offeringForm);
        this.offeringErrors = Map.copyOf(offeringErrors);
        this.assignmentForm = Map.copyOf(assignmentForm);
        this.assignmentErrors = Map.copyOf(assignmentErrors);
        this.offeringCountLabel = Messages.count(offerings.size(),
                "academic.offeringCount.one", "academic.offeringCount.many");
        this.offeringsEmpty = EmptyState.of(Messages.get("empty.groupOfferings.title"),
                Messages.get("empty.groupOfferings.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public UUID getGroupId()
    {
        return groupId;
    }

    public String getGroupCode()
    {
        return groupCode;
    }

    public String getGroupName()
    {
        return groupName;
    }

    public long getPeriodId()
    {
        return periodId;
    }

    public String getPeriodLabel()
    {
        return periodLabel;
    }

    public boolean isGroupSelected()
    {
        return groupSelected;
    }

    public List<GroupOfferingRow> getOfferings()
    {
        return offerings;
    }

    public List<Option> getPeriodOptions()
    {
        return periodOptions;
    }

    public List<Option> getGroupOptions()
    {
        return groupOptions;
    }

    public List<Option> getCourseOptions()
    {
        return courseOptions;
    }

    public List<Option> getOfferingOptions()
    {
        return offeringOptions;
    }

    public List<Option> getTeacherOptions()
    {
        return teacherOptions;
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

    public Map<String, String> getAssignmentForm()
    {
        return assignmentForm;
    }

    public Map<String, String> getAssignmentErrors()
    {
        return assignmentErrors;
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
