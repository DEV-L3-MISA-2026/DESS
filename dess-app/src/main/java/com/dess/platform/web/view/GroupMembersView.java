package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * View model for the group members page: current members and enrollment form.
 */
public final class GroupMembersView implements PageView
{
    private final PageChrome chrome;
    private final UUID groupId;
    private final long periodId;
    private final List<GroupMemberRow> members;
    private final String selectedStudentLabel;
    private final boolean canWrite;
    private final Map<String, String> enrollForm;
    private final Map<String, String> enrollErrors;
    private final Map<String, String> leaveForm;
    private final Map<String, String> leaveErrors;
    private final String memberCountLabel;
    private final EmptyState membersEmpty;
    private String enrollmentBlockedNote = "";

    /**
     * @param selectedStudentLabel label of the student chosen before a validation error, shown
     *                             again in the search field; empty otherwise
     */
    public GroupMembersView(UUID groupId, long periodId, List<GroupMemberRow> members,
                            String selectedStudentLabel,
                            boolean canWrite,
                            Map<String, String> enrollForm, Map<String, String> enrollErrors,
                            Map<String, String> leaveForm, Map<String, String> leaveErrors)
    {
        this.chrome = PageChrome.builder(Messages.get("academic.groupMembers"),
                        Messages.get("nav.academic"), "academic",
                        "/WEB-INF/views/academic/groups/members.jsp")
                .description(Messages.get("academic.groupMembersDescription"))
                .breadcrumb(Messages.get("academic.groupsLabel"), "/app/academic/groups")
                .section(Messages.get("academic.members"), "/app/academic/groups?action=members")
                .writable(canWrite)
                .build();
        this.groupId = groupId;
        this.periodId = periodId;
        this.members = List.copyOf(members);
        this.selectedStudentLabel = selectedStudentLabel == null ? "" : selectedStudentLabel;
        this.canWrite = canWrite;
        this.enrollForm = Map.copyOf(enrollForm);
        this.enrollErrors = Map.copyOf(enrollErrors);
        this.leaveForm = Map.copyOf(leaveForm);
        this.leaveErrors = Map.copyOf(leaveErrors);
        this.memberCountLabel = Messages.count(members.size(),
                "academic.memberCount.one", "academic.memberCount.many");
        this.membersEmpty = EmptyState.of(Messages.get("empty.groupMembers.title"),
                Messages.get("empty.groupMembers.message"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    /**
     * @brief Hides the enrollment form with a reason, for a group that has child groups.
     * @param note sentence shown instead of the form
     * @return this view
     */
    public GroupMembersView blockEnrollment(String note)
    {
        this.enrollmentBlockedNote = note == null ? "" : note;
        return this;
    }

    public String getEnrollmentBlockedNote()
    {
        return enrollmentBlockedNote;
    }

    public UUID getGroupId()
    {
        return groupId;
    }

    public long getPeriodId()
    {
        return periodId;
    }

    public List<GroupMemberRow> getMembers()
    {
        return members;
    }

    public String getSelectedStudentLabel()
    {
        return selectedStudentLabel;
    }

    public boolean isCanWrite()
    {
        return canWrite;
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

    public String getMemberCountLabel()
    {
        return memberCountLabel;
    }

    public EmptyState getMembersEmpty()
    {
        return membersEmpty;
    }
}
