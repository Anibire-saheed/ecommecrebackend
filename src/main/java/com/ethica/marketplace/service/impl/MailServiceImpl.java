package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.service.MailService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// Real email sending in normal profiles. Use the dev-logging profile only
// when you explicitly want email bodies logged instead of delivered.
@Service
@Profile("!dev-logging")
@Slf4j
public class MailServiceImpl implements MailService {

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final String fromAddress;
    private final String brevoApiKey;
    private final String frontendUrl;
    private final RestClient restClient;

    public MailServiceImpl(
            JavaMailSender mailSender,
            TemplateEngine templateEngine,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${app.mail.brevo-api-key:}") String brevoApiKey,
            @Value("${app.frontend-url:}") String frontendUrl) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = fromAddress;
        this.brevoApiKey = brevoApiKey;
        this.frontendUrl = frontendUrl;

        var requestFactory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    @Async
    public void sendOtpEmail(String toEmail, String otpCode, String purposeLabel) {
        String purpose = purposeLabel == null ? "verification" : purposeLabel.toLowerCase();
        boolean passwordReset = purpose.contains("password") && purpose.contains("reset");
        String template = passwordReset ? "email/password-reset" : "email/welcome";
        String subject = passwordReset ? "Reset your MarketHub password" : "Your MarketHub verification code";
        Map<String, Object> variables = Map.of(
                "name", "there",
                "otp", otpCode,
                "purposeLabel", purposeLabel == null ? "verification" : purposeLabel,
                "verificationUrl", frontendUrl == null ? "" : frontendUrl);
        deliverTemplate(toEmail, subject, template, variables);
    }

    @Override
    @Async
    public void sendTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        deliverTemplate(to, subject, templateName, variables);
    }

    @Override
    @Async
    public void sendPlainEmail(String toEmail, String subject, String body) {
        try {
            if (hasBrevoApiKey()) {
                sendViaBrevoApi(toEmail, subject, body, null);
            } else {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromAddress);
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
            }
            log.info("Email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send email to {}", toEmail, e);
        }
    }

    private void deliverTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        try {
            Context context = new Context();
            context.setVariables(variables);
            String html = templateEngine.process(templateName, context);
            if (hasBrevoApiKey()) {
                sendViaBrevoApi(to, subject, null, html);
            } else {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(fromAddress);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(html, true);
                mailSender.send(message);
            }
            log.info("Template email sent to {} using {}", to, templateName);
        } catch (Exception e) {
            log.error("Failed to send template email to {} using {}", to, templateName, e);
        }
    }

    private boolean hasBrevoApiKey() {
        return brevoApiKey != null && !brevoApiKey.isBlank();
    }

    private void sendViaBrevoApi(String toEmail, String subject, String body, String html) {
        Map<String, Object> payload;
        if (html != null) {
            payload = Map.of(
                    "sender", Map.of("email", fromAddress),
                    "to", List.of(Map.of("email", toEmail)),
                    "subject", subject,
                    "htmlContent", html);
        } else {
            payload = Map.of(
                    "sender", Map.of("email", fromAddress),
                    "to", List.of(Map.of("email", toEmail)),
                    "subject", subject,
                    "textContent", body);
        }
        restClient.post()
                .uri(BREVO_API_URL)
                .header("api-key", brevoApiKey)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .accept(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
