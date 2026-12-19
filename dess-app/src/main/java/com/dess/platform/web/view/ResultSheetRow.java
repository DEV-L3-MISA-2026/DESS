package com.dess.platform.web.view;

import com.dess.assessment.application.ResultSheetLine;
import com.dess.shared.i18n.Messages;

import java.util.List;

/**
 * One line of an imported result sheet, with getters for the JSP.
 */
public final class ResultSheetRow
{
    private final ResultSheetLine line;
    private final String statusLabel;
    private final String tone;

    /**
     * @param line     checked sheet line
     * @param imported true when the sheet was saved
     * @param saved    true when this line's result was recorded or corrected
     */
    public ResultSheetRow(ResultSheetLine line, boolean imported, boolean saved)
    {
        this.line = line;
        if (!line.accepted())
        {
            statusLabel = Messages.get("resultSheet.status.refused");
            tone = "danger";
        }
        else if (line.empty())
        {
            statusLabel = Messages.get("resultSheet.status.empty");
            tone = "off";
        }
        else if (imported)
        {
            statusLabel = Messages.get(saved ? "resultSheet.status.saved"
                    : "resultSheet.status.unchanged");
            tone = saved ? "ok" : "off";
        }
        else
        {
            statusLabel = Messages.get("resultSheet.status.ready");
            tone = "info";
        }
    }

    public int getLineNumber()
    {
        return line.lineNumber();
    }

    public String getRegistrationNumber()
    {
        return line.registrationNumber();
    }

    public String getStudentName()
    {
        return line.studentName();
    }

    public String getNote()
    {
        return line.note();
    }

    public String getStatusLabel()
    {
        return statusLabel;
    }

    public String getTone()
    {
        return tone;
    }

    public List<String> getProblems()
    {
        return line.problems();
    }
}
