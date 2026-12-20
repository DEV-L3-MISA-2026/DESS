package com.dess.assessment.exception;

/**
 * @brief A second active retake was asked for the same original assessment (TB-23).
 */
public class DuplicateRetakeException extends InvalidAssessmentException
{
    public DuplicateRetakeException(String message)
    {
        super(message);
    }
}
