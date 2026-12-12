package com.dess.security.application;

import com.dess.security.domain.EmailMessage;

public interface SendMailService {

    /**
     * Sends an email to a single recipient.
     */
    boolean sendEmail(EmailMessage message);
}