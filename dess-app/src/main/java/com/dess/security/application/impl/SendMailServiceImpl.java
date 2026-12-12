package com.dess.security.application.impl;

import com.dess.security.application.SendMailService;
import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.EmailSender;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Objects;

@ApplicationScoped
public class SendMailServiceImpl implements SendMailService
{
    private final EmailSender sender;

    @Inject
    public SendMailServiceImpl(EmailSender sender)
    {
        this.sender = Objects.requireNonNull(sender, "sender is required");
    }

    @Override
    public List<Boolean> sendManyMailList(List<EmailMessage> messages)
    {
        Objects.requireNonNull(messages, "messages are required");
        return messages.stream().map(sender::sendEmail).toList();
    }
}