package com.dess.security.domain;

public interface EmailSender {
    /**
     * Sends an email message.
     *
     * @param message the email message to send
     * @return true if the email was sent successfully, false otherwise
     */
    boolean sendEmail(EmailMessage message);
}