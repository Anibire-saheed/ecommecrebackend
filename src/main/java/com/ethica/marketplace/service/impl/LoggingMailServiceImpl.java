package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.service.MailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Map;

// Activate with "dev-logging" when email delivery should be disabled locally.
// OTP codes are central to this app — signup, address verification, and
// password reset all gate on one — so without this, testing those flows
// locally would require a real SMTP account before you could do anything.
// This just logs the email instead of sending it, so you can copy the OTP
// straight out of the console.
@Service
@Profile("dev-logging")
@Slf4j
public class LoggingMailServiceImpl implements MailService {

    @Override
    public void sendOtpEmail(String toEmail, String otpCode, String purposeLabel) {
        log.info("\n========== DEV MODE: EMAIL NOT ACTUALLY SENT ==========\n"
                + "To:      {}\n"
                + "Purpose: {}\n"
                + "OTP:     {}\n"
                + "========================================================",
                toEmail, purposeLabel, otpCode);
    }

    @Override
    public void sendPlainEmail(String toEmail, String subject, String body) {
        log.info("\n========== DEV MODE: EMAIL NOT ACTUALLY SENT ==========\n"
                + "To:      {}\n"
                + "Subject: {}\n"
                + "Body:    {}\n"
                + "========================================================",
                toEmail, subject, body);
    }

    @Override
    public void sendTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        log.info("DEV MODE: template email to {} | subject={} | template={} | variables={}",
                to, subject, templateName, variables);
    }
}
