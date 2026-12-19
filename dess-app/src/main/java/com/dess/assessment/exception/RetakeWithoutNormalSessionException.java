package com.dess.assessment.exception;

/**
 * @brief A retake was asked for an assessment that has no normal exam session yet (DEC-2).
 */
public class RetakeWithoutNormalSessionException extends InvalidAssessmentException
{
    public RetakeWithoutNormalSessionException(String message)
    {
        super(message);
    }
}
