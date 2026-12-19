package com.dess.platform.web.view;

import java.util.List;

import com.dess.shared.i18n.Messages;

/**
 * @brief Program averages page (ASM-1): pick a program version, read each student's average.
 */
public final class ProgramAveragesView implements PageView
{
    private final PageChrome chrome;
    private final List<Option> versionOptions;
    private final boolean versionChosen;
    private final List<ProgramAverageRow> rows;
    private final String countLabel;
    private final EmptyState emptyState;

    /**
     * @param versionOptions program versions to pick from, the chosen one selected
     * @param versionChosen  true when a version is chosen
     * @param rows           one row per student of the chosen version
     */
    public ProgramAveragesView(List<Option> versionOptions, boolean versionChosen,
                               List<ProgramAverageRow> rows)
    {
        this.chrome = PageChrome.builder(Messages.get("averages.title"),
                        Messages.get("results.context"), "results",
                        "/WEB-INF/views/results/averages.jsp")
                .description(Messages.get("averages.description"))
                .breadcrumb(Messages.get("nav.overview"), "/app")
                .section(Messages.get("nav.results"), "/app/results")
                .headerAction(Messages.get("results.entry.back"), "/app/results")
                .build();
        this.versionOptions = List.copyOf(versionOptions);
        this.versionChosen = versionChosen;
        this.rows = List.copyOf(rows);
        this.countLabel = Messages.count(rows.size(), "averages.count.one", "averages.count.many");
        if (this.versionOptions.size() <= 1 && !versionChosen)
        {
            this.emptyState = EmptyState.of(Messages.get("averages.empty.noPrograms.title"),
                    Messages.get("averages.empty.noPrograms.message"));
        }
        else if (!versionChosen)
        {
            this.emptyState = EmptyState.of(Messages.get("averages.empty.noVersion.title"),
                    Messages.get("averages.empty.noVersion.message"));
        }
        else
        {
            this.emptyState = EmptyState.of(Messages.get("averages.empty.noStudents.title"),
                    Messages.get("averages.empty.noStudents.message"));
        }
    }

    @Override
    public PageChrome getChrome()
    {
        return chrome;
    }

    public List<Option> getVersionOptions()
    {
        return versionOptions;
    }

    public boolean isVersionChosen()
    {
        return versionChosen;
    }

    public List<ProgramAverageRow> getRows()
    {
        return rows;
    }

    public String getCountLabel()
    {
        return countLabel;
    }

    public EmptyState getEmptyState()
    {
        return emptyState;
    }
}
