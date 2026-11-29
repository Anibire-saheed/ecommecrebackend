package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.service.MailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

// Real email sending — active in every profile except dev, where
// LoggingMailServiceImpl takes over instead (see that class for why).
// Uses Brevo's HTTPS API when app.mail.brevo-api-key is configured (avoids
// cloud hosts blocking outbound SMTP ports), and falls back to SMTP otherwise.
@Service
@Profile("!dev")
@Slf4j
public class MailServiceImpl implements MailService {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String brevoApiKey;
    private final RestClient restClient;

    public MailServiceImpl(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${app.mail.brevo-api-key:}") String brevoApiKey) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.brevoApiKey = brevoApiKey;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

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
            if (brevoApiKey != null && !brevoApiKey.isBlank()) {
                sendViaBrevoApi(toEmail, subject, body);
                log.info("Email sent via Brevo API to {}", toEmail);
                return;
            }
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent via SMTP to {}", toEmail);
        } catch (Exception e) {
            // Don't let a mail failure break the calling flow (e.g. signup);
            // log it so it can be retried/alerted on instead.
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }

    private void sendViaBrevoApi(String toEmail, String subject, String body) {
        Map<String, Object> payload = Map.of(
                "sender", Map.of("email", fromAddress),
                "to", List.of(Map.of("email", toEmail)),
                "subject", subject,
                "textContent", body
        );

        restClient.post()
                .uri(BREVO_API_URL)
                .header("api-key", brevoApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
