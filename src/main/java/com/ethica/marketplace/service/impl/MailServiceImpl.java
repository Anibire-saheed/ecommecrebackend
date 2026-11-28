package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.service.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

// Real SMTP sending — active in every profile except dev, where
// LoggingMailServiceImpl takes over instead (see that class for why).
@Service
@Profile("!dev")
@RequiredArgsConstructor
@Slf4j
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    @Override
    public void sendOtpEmail(String toEmail, String otpCode, String purposeLabel) {
        String subject = "Your verification code";
        String body = "Your " + purposeLabel + " verification code is: " + otpCode
                + "\n\nThis code expires shortly. If you didn't request this, ignore this email.";
        sendPlainEmail(toEmail, subject, body);
    }

    @Override
    public void sendPlainEmail(String toEmail, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            // Don't let a mail failure break the calling flow (e.g. signup);
            // log it so it can be retried/alerted on instead.
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }
}
