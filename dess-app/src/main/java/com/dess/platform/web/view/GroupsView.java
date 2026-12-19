package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;

/**
 * View model for the student groups page: group list plus creation and
 * enrollment forms.
 */
public final class GroupsView implements PageView
{
    private final PageChrome chrome;
    private final List<GroupRow> groups;
    private final List<Option> owningUnits;
    private final List<Option> periods;
    private final boolean canWrite;
    private final Map<String, String> groupForm;
    private final Map<String, String> groupErrors;
    private final Map<String, String> enrollForm;
    private final Map<String, String> enrollErrors;
    private final Map<String, String> leaveForm;
    private final Map<String, String> leaveErrors;
    private final String groupCountLabel;
    private final EmptyState groupsEmpty;
    private final List<Option> parentGroups;

    public GroupsView(List<GroupRow> groups,
                      List<Option> owningUnits,
                      List<Option> periods,
                      boolean canWrite,
                      Map<String, String> groupForm, Map<String, String> groupErrors,
                      Map<String, String> enrollForm, Map<String, String> enrollErrors,
                      Map<String, String> leaveForm, Map<String, String> leaveErrors)
    {
        this(groups, owningUnits, periods, List.of(), canWrite, groupForm, groupErrors,
                enrollForm, enrollErrors, leaveForm, leaveErrors);
    }

    /**
     * @param parentGroups choices for the optional parent group of a new group
     */
    public GroupsView(List<GroupRow> groups,
                      List<Option> owningUnits,
                      List<Option> periods,
                      List<Option> parentGroups,
                      boolean canWrite,
                      Map<String, String> groupForm, Map<String, String> groupErrors,
                      Map<String, String> enrollForm, Map<String, String> enrollErrors,
                      Map<String, String> leaveForm, Map<String, String> leaveErrors)
    {
        this.chrome = PageChrome.builder(Messages.get("academic.groupsPage"),
                        Messages.get("nav.academic"), "academic",
                        "/WEB-INF/views/academic/groups/index.jsp")
                .description(Messages.get("academic.groupsDescription"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("academic.groupsLabel"), "/app/academic/groups")
                .writable(canWrite)
                .build();
        this.groups = List.copyOf(groups);
        this.owningUnits = List.copyOf(owningUnits);
        this.periods = List.copyOf(periods);
        this.parentGroups = List.copyOf(parentGroups);
        this.canWrite = canWrite;
        this.groupForm = Map.copyOf(groupForm);
        this.groupErrors = Map.copyOf(groupErrors);
        this.enrollForm = Map.copyOf(enrollForm);
        this.enrollErrors = Map.copyOf(enrollErrors);
        this.leaveForm = Map.copyOf(leaveForm);
        this.leaveErrors = Map.copyOf(leaveErrors);
        this.groupCountLabel = Messages.count(groups.size(),
                "academic.groupCount.one", "academic.groupCount.many");
        this.groupsEmpty = EmptyState.of(Messages.get("empty.groups.title"),
                Messages.get("empty.groups.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<GroupRow> getGroups()
    {
        return groups;
    }

    public List<Option> getOwningUnits()
    {
        return owningUnits;
    }

    public List<Option> getParentGroups()
    {
        return parentGroups;
    }

    public List<Option> getPeriods()
    {
        return periods;
    }

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public Map<String, String> getGroupForm()
    {
        return groupForm;
    }

    public Map<String, String> getGroupErrors()
    {
        return groupErrors;
    }

    public Map<String, String> getEnrollForm()
    {
        return enrollForm;
    }

    public Map<String, String> getEnrollErrors()
    {
        return enrollErrors;
    }

    public Map<String, String> getLeaveForm()
    {
        return leaveForm;
    }

    public Map<String, String> getLeaveErrors()
    {
        return leaveErrors;
    }

    public String getGroupCountLabel()
    {
        return groupCountLabel;
    }

    public EmptyState getGroupsEmpty()
    {
        return groupsEmpty;
    }
}
