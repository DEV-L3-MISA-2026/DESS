package com.dess.security.infrastructure.mail;

import com.dess.security.domain.EmailMessage;
import com.dess.security.domain.EmailSender;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

@ApplicationScoped
public class SmtpEmailSender implements EmailSender
{
    private static final Logger LOGGER = Logger.getLogger(SmtpEmailSender.class.getName());

    private static final String HOST_ENV = "DESS_SMTP_HOST";
    private static final String PORT_ENV = "DESS_SMTP_PORT";
    private static final String USER_ENV = "DESS_SMTP_USERNAME";
    private static final String PASSWORD_ENV = "DESS_SMTP_PASSWORD";
    private static final String FROM_ENV = "DESS_SMTP_FROM";

    @Override
    public boolean sendEmail(EmailMessage email)
    {
        String host = setting(HOST_ENV);
        String username = setting(USER_ENV);
        String password = setting(PASSWORD_ENV);
        String from = setting(FROM_ENV);

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", settingOrDefault(PORT_ENV, "587"));
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        try
        {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipient(Message.RecipientType.TO,new InternetAddress(email.destinataire(), true));
            message.setSubject(email.sujet(), StandardCharsets.UTF_8.name());
            message.setContent(email.contenuHtml(), "text/html; charset=UTF-8");
            Transport.send(message);
            return true;
        }
        catch (MessagingException | RuntimeException exception)
        {
            LOGGER.log(Level.WARNING, "Could not send email.", exception);
            return false;
        }
    }

    private static String setting(String name)
    {
        return System.getenv(name) == null ? "" : System.getenv(name).trim();
    }

    private static String settingOrDefault(String name, String defaultValue)
    {
        String value = setting(name);
        return value.isBlank() ? defaultValue : value;
    }
}
