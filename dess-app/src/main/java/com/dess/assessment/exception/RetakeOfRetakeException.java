package com.dess.assessment.exception;

/**
 * @brief A retake was asked for an assessment that is itself a retake.
 */
public class RetakeOfRetakeException extends InvalidAssessmentException
{
    public RetakeOfRetakeException(String message)
    {
        super(message);
    }
}
