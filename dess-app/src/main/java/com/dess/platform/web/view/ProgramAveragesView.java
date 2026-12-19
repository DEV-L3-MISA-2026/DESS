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
    private final boolean canWrite;
    private final List<Option> retakeOptions;
    private final Long chosenVersionId;

    /**
     * @param versionOptions program versions to pick from, the chosen one selected
     * @param versionChosen  true when a version is chosen
     * @param rows           one row per student of the chosen version
     */
    public ProgramAveragesView(List<Option> versionOptions, boolean versionChosen,
                               List<ProgramAverageRow> rows)
    {
        this(versionOptions, versionChosen, rows, false, List.of(), null);
    }

    /**
     * @param versionOptions  program versions to pick from, the chosen one selected
     * @param versionChosen   true when a version is chosen
     * @param rows            one row per student of the chosen version
     * @param canWrite        true when the account may choose the program retake rule
     * @param retakeOptions   the three retake rules, the program's current one selected
     * @param chosenVersionId id of the chosen program version, or null
     */
    public ProgramAveragesView(List<Option> versionOptions, boolean versionChosen,
                               List<ProgramAverageRow> rows, boolean canWrite,
                               List<Option> retakeOptions, Long chosenVersionId)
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
        this.canWrite = canWrite;
        this.retakeOptions = List.copyOf(retakeOptions);
        this.chosenVersionId = chosenVersionId;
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

    public boolean isCanWrite()
    {
        return canWrite;
    }

    public List<Option> getRetakeOptions()
    {
        return retakeOptions;
    }

    public Long getChosenVersionId()
    {
        return chosenVersionId;
    }
}
