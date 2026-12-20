package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/** Professor session requests, on their own page: only this professor's. */
public final class ProfessorRequestsView implements PageView
{
    private final PageChrome chrome;
    private final String professorName;
    private final List<SessionRequestRow> requests;

    public ProfessorRequestsView(String professorName,
                                 List<SessionRequestRow> requests)
    {
        this.chrome = PageChrome.builder(Messages.get("professor.requests.title"),
                        Messages.get("professor.context"), "professor-requests",
                        "/WEB-INF/views/professor/requests.jsp")
                .description(Messages.get("professor.requests.description"))
                .build();
        this.professorName = professorName;
        this.requests = List.copyOf(requests);
    }

    @Override
    public PageChrome getChrome() { return chrome; }
    public String getProfessorName() { return professorName; }
    public List<SessionRequestRow> getRequests() { return requests; }
    public int getRequestCount() { return requests.size(); }
    public long getPendingRequestCount()
    {
        return requests.stream().filter(SessionRequestRow::isPending).count();
    }
}
