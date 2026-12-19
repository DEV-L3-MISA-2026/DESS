package com.dess.platform.web.view;

import com.dess.shared.i18n.Messages;

import java.util.Objects;

/** Professor space message page for a missing profile or a load failure. */
public final class ProfessorMessageView implements PageView
{
    private final PageChrome chrome;
    private final EmptyState state;

    public ProfessorMessageView(String title, String message)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.title"),
                        Messages.get("professor.context"), "professor-exams",
                        "/WEB-INF/views/professor/message.jsp")
                .description(Messages.get("professor.description"))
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
