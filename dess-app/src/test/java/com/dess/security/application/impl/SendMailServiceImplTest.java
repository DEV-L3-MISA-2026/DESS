package com.dess.security.application.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.dess.security.domain.EmailMessage;

class SendMailServiceImplTest
{
    @Test
    void sendEmail_returnsSenderResult()
    {
        SendMailServiceImpl service = new SendMailServiceImpl(
                message -> !message.destinataire().startsWith("invalid"));

        EmailMessage valid = new EmailMessage("alice@example.org", "Hello", "<p>Hello</p>");
        EmailMessage invalid = new EmailMessage("invalid@example.org", "Hello", "<p>Hello</p>");

        assertTrue(service.sendEmail(valid));
        assertFalse(service.sendEmail(invalid));
    }
}