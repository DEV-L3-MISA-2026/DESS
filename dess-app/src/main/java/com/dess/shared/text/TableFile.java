package com.dess.shared.text;

import com.dess.shared.i18n.Messages;

import java.util.List;
import java.util.Set;

/**
 * Reads an uploaded table file (CSV, XLSX or XML) into records, whatever its format.
 *
 * <p>The format comes from the first bytes, not from the file name: browsers and spreadsheets
 * do not always keep the extension. Each import says which formats it accepts. The first
 * record is the header line in every format.</p>
 */
public final class TableFile
{
    /** File formats an import may accept. */
    public enum Format
    {
        CSV,
        XLSX,
        XML,
        /** The old binary Excel format (.xls), which is never read. */
        XLS
    }

    private TableFile()
    {
    }

    /**
     * @param content raw file bytes
     * @return the format the bytes look like; CSV when nothing else matches
     */
    public static Format detect(byte[] content)
    {
        if (content == null || content.length < 4)
        {
            return Format.CSV;
        }
        if (content[0] == 'P' && content[1] == 'K' && content[2] == 3 && content[3] == 4)
        {
            return Format.XLSX;
        }
        if ((content[0] & 0xFF) == 0xD0 && (content[1] & 0xFF) == 0xCF
                && (content[2] & 0xFF) == 0x11 && (content[3] & 0xFF) == 0xE0)
        {
            return Format.XLS;
        }
        return startsWithTag(content) ? Format.XML : Format.CSV;
    }

    /**
     * @brief Reads a file in one of the accepted formats.
     * @param content raw file bytes
     * @param accepted formats this import accepts; CSV should always be one of them
     * @return the non-blank records, header first; empty when the file is empty
     * @throws TableFileException when the format is not accepted or the file is damaged
     */
    public static List<CsvRecord> read(byte[] content, Set<Format> accepted)
    {
        Format format = detect(content);
        if (format == Format.XLS)
        {
            throw new TableFileException(Messages.get("tableFile.oldExcel"));
        }
        if (!accepted.contains(format))
        {
            throw new TableFileException(Messages.get("tableFile.notAccepted", format.name(),
                    String.join(", ", accepted.stream().map(Enum::name).sorted().toList())));
        }
        return switch (format)
        {
            case XLSX -> XlsxSheet.read(content);
            case XML -> XmlTable.read(content);
            default -> CsvText.read(content);
        };
    }

    /**
     * XML starts with "<" once a byte order mark and white space are skipped. A CSV header
     * never does.
     */
    private static boolean startsWithTag(byte[] content)
    {
        int i = 0;
        if (content.length >= 3 && (content[0] & 0xFF) == 0xEF && (content[1] & 0xFF) == 0xBB
                && (content[2] & 0xFF) == 0xBF)
        {
            i = 3;
        }
        while (i < content.length && Character.isWhitespace(content[i]))
        {
            i++;
        }
        return i < content.length && content[i] == '<';
    }
}
