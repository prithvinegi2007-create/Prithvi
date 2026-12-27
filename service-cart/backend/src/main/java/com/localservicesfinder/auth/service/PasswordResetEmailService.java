package com.localservicesfinder.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class PasswordResetEmailService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final MessageSource messageSource;
    private final String fromAddress;

    public PasswordResetEmailService(
        ObjectProvider<JavaMailSender> mailSenderProvider,
        MessageSource messageSource,
        @Value("${app.mail.from:no-reply@localservicesfinder.local}") String fromAddress
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.messageSource = messageSource;
        this.fromAddress = fromAddress;
    }

    @Async
    public void sendResetEmail(String toEmail, String resetUrl, Locale locale) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("JavaMailSender is not configured; skipping password reset email dispatch.");
            return;
        }
        Locale effectiveLocale = locale != null ? locale : Locale.ENGLISH;
        String subject = messageSource.getMessage("auth.reset.email.subject", null, effectiveLocale);
        String body = messageSource.getMessage("auth.reset.email.body", new Object[]{resetUrl}, effectiveLocale);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Failed to send password reset email ({})", ex.getClass().getSimpleName());
        }
    }
}
