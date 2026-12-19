package com.dess.people.exception;

/**
 * Raised when a checked student file still fails while its students are saved, for example
 * because someone created the same student at the same moment. The whole import is rolled back.
 */
public class StudentImportFailedException extends PeopleException
{
    private final int lineNumber;

    /**
     * @param lineNumber file line that could not be saved
     * @param cause      original failure
     */
    public StudentImportFailedException(int lineNumber, Throwable cause)
    {
        super("Student import failed at line " + lineNumber, cause);
        this.lineNumber = lineNumber;
    }

    /**
     * @return the file line that could not be saved
     */
    public int getLineNumber()
    {
        return lineNumber;
    }
}
