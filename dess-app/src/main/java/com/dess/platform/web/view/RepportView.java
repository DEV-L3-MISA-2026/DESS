package com.dess.platform.web.view;

import com.dess.repport.domain.Repport;
import com.dess.shared.i18n.Messages;
import java.util.List;

/**
 * @brief Données envoyées à la page JSP des signalements.
 */
public record RepportView(
        String contextPath,
        List<Repport> repports,
        boolean writable,
        String contentDraft,
        String error
) implements PageView
{
    @Override
    public PageChrome getChrome()
    {
        return PageChrome.builder(Messages.get("repport.title"),
                        Messages.get("repport.context"), "repport",
                        "/WEB-INF/views/repport/index.jsp")
                .description(Messages.get("repport.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .writable(writable)
                .build();
    }
}
