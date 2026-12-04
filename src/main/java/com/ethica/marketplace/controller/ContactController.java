package com.ethica.marketplace.controller;

import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.dto.request.ContactRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.ContactResponse;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.service.MailService;
import com.ethica.marketplace.util.ClientIpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ContactController {

    private final MailService mailService;
    private final RateLimiterService rateLimiterService;

    @Value("${app.contact.support-email:support@markethub.ng}")
    private String supportEmail;

    @PostMapping("/api/contact")
    public ResponseEntity<ApiResponse<ContactResponse>> contact(
            @Valid @RequestBody ContactRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = ClientIpUtil.extractClientIp(httpRequest);
        if (!rateLimiterService.tryConsumeContactMessage(clientIp)) {
            throw new RateLimitExceededException("Too many contact messages — try again later");
        }

        String ticketId = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String body = "From: " + request.getName().trim() + " <" + request.getEmail().trim() + ">\n\n"
                + request.getMessage().trim() + "\n\nTicket: " + ticketId;
        mailService.sendPlainEmail(supportEmail, "Website contact message: " + request.getName().trim(), body);

        return ResponseEntity.ok(ApiResponse.success("Message received", ContactResponse.builder()
                .ticketId(ticketId)
                .build()));
    }
}
