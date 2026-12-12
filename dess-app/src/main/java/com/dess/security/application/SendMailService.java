package com.dess.security.application;

import com.dess.security.domain.EmailMessage;

import java.util.List;

public interface SendMailService {

    /**
     * Sends emails to a list of recipients.
     *
     * @param emails the list of email addresses
     * @return a list of booleans indicating the success or failure of each email sending operation
     */
    List<Boolean> sendManyMailList(List<EmailMessage> messages);
}