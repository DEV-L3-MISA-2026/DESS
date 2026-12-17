package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.Objects;

/** Student space message page for a missing profile or a load failure. */
public final class StudentMessageView implements PageView
{
    private final PageChrome chrome;
    private final EmptyState state;

    /**
     * @param title short state title
     * @param message explanation shown to the student
     */
    public StudentMessageView(String title, String message)
    {
        this.chrome = PageChrome.builder(Messages.get("student.dashboard.title"),
                        Messages.get("student.context"), "student-overview",
                        "/WEB-INF/views/student/message.jsp")
                .description(Messages.get("student.dashboard.description"))
                .build();
        this.state = EmptyState.of(Objects.requireNonNull(title, "title is required"),
                Objects.requireNonNull(message, "message is required"));
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public EmptyState getState()
    {
        return state;
    }
}
