package com.dess.security.application.impl;

import java.util.Objects;

import com.dess.security.application.SendMailService;
import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.EmailSender;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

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
    public boolean sendEmail(EmailMessage message)
    {
        Objects.requireNonNull(message, "message is required");
        return sender.sendEmail(message);
    }
}