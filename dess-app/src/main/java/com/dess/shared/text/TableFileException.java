package com.dess.shared.text;

/**
 * Thrown when an uploaded table file cannot be read at all, such as a damaged XLSX file or
 * malformed XML. The message is already translated and can be shown to the user as it is.
 */
public class TableFileException extends RuntimeException
{
    /**
     * @param message translated reason shown to the user
     */
    public TableFileException(String message)
    {
        super(message);
    }

    /**
     * @param message translated reason shown to the user
     * @param cause   parser error, kept for the server log
     */
    public TableFileException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
