package com.dess.security.application.impl;

import com.dess.security.domain.EmailMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SendMailServiceImplTest
{
    @Test
    void sendManyMailList_returnsOneResultPerMessageInOrder()
    {
        SendMailServiceImpl service = new SendMailServiceImpl(
                message -> !message.destinataire().startsWith("invalid"));

        List<Boolean> results = service.sendManyMailList(List.of(
                new EmailMessage("alice@example.org", "Hello", "<p>Hello</p>"),
                new EmailMessage("invalid@example.org", "Hello", "<p>Hello</p>"),
                new EmailMessage("bob@example.org", "Hello", "<p>Hello</p>")));

        assertEquals(List.of(true, false, true), results);
    }
}