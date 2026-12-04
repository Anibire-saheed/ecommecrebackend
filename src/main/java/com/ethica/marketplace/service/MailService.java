package com.ethica.marketplace.service;

import java.util.Map;

public interface MailService {

    void sendOtpEmail(String toEmail, String otpCode, String purposeLabel);

    void sendPlainEmail(String toEmail, String subject, String body);

    void sendTemplate(String to, String subject, String templateName, Map<String, Object> variables);
}
