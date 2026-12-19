package com.dess.assessment.exception;

/**
 * Raised when one entry of a result batch is refused while saving. The whole batch is rolled
 * back, so no result of it is kept.
 */
public class ResultBatchFailedException extends AssessmentException
{
    private final long studentPersonId;

    /**
     * @param studentPersonId candidate whose entry was refused
     * @param cause           original refusal
     */
    public ResultBatchFailedException(long studentPersonId, RuntimeException cause)
    {
        super("Result batch refused for student " + studentPersonId, cause);
        this.studentPersonId = studentPersonId;
    }

    /**
     * @return the candidate whose entry was refused
     */
    public long getStudentPersonId()
    {
        return studentPersonId;
    }
}
