package com.ethica.marketplace.service;

public interface MailService {

    void sendOtpEmail(String toEmail, String otpCode, String purposeLabel);

    void sendPlainEmail(String toEmail, String subject, String body);
}
